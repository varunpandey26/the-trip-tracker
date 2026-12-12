/*
 * Admin actions (docs/trip-lifecycle.md, docs/settlements.md, docs/budget-and-alerts.md). Each one
 * checks the admin role and the trip state on the server, does its work in one transaction, and
 * writes an audit entry. They all need a connection (the app says so).
 */
import { FieldValue, Timestamp } from 'firebase-admin/firestore';
import { HttpsError, onCall } from 'firebase-functions/v2/https';
import { args, audit, caller, db, loadTrip, note, requireAdmin, requireState } from './common.js';
import { balances, canClose, linesFor, whoPaysWhom, type Member, type RemovalMode } from './money.js';
import { MAX_BUDGET_MINOR } from './rules.js';

const LOCK_DAYS = 7;

/**
 * Removes a member (active trips only). The admin picks what happens to their money:
 *  - owes money: split_between_others (their share is re-split) or settled_outside;
 *  - is owed money: pay_back_through_settlements or settled_outside;
 *  - square: nothing to choose (their shares simply stay).
 * settled_outside records their who-pays-whom lines as force-settled.
 */
export const removeMember = onCall(async (request) => {
  const who = caller(request);
  const { tripId, uid } = args(request, 'tripId', 'uid');
  const mode = (request.data as { mode?: unknown }).mode;
  const tripRef = db.doc(`trips/${tripId}`);

  return db.runTransaction(async (tx) => {
    const t = await loadTrip(tx, tripRef);
    requireAdmin(t.trip, who.uid);
    requireState(t.trip, 'active');
    const target = t.members.find((m) => m.uid === uid);
    if (target === undefined || target.removal != null) throw new HttpsError('not-found', "That person isn't in this trip.");
    if (uid === who.uid) throw new HttpsError('failed-precondition', 'Make someone else admin before leaving.');

    const before = balances(t.members, t.expenses, t.settlements);
    const net = before.get(uid)!.net;
    const allowed: RemovalMode[] =
      net < 0 ? ['split_between_others', 'settled_outside'] : net > 0 ? ['pay_back_through_settlements', 'settled_outside'] : [];
    let chosen: RemovalMode;
    if (allowed.length === 0) {
      chosen = 'pay_back_through_settlements'; // Square: their shares stay and nobody owes anything.
    } else if (typeof mode === 'string' && (allowed as string[]).includes(mode)) {
      chosen = mode as RemovalMode;
    } else {
      throw new HttpsError('invalid-argument', 'Choose what happens to their money.');
    }

    const now = Date.now();
    const removed: Member[] = t.members.map((m) => (m.uid === uid ? { ...m, removal: { at: now, mode: chosen } } : m));
    const lines = chosen === 'settled_outside' ? linesFor(uid, t.members, before) : [];
    for (const line of lines) {
      tx.create(tripRef.collection('settlements').doc(), {
        fromUid: line.from,
        toUid: line.to,
        amountMinor: line.amount,
        status: 'force_settled',
        reason: 'settled_outside',
        createdAt: FieldValue.serverTimestamp(),
        createdAtDevice: now,
        decidedAt: FieldValue.serverTimestamp(),
        decidedBy: who.uid,
        onBehalfOf: null,
      });
    }

    // For the closed-trip note: how much of their share moved, and to whom.
    let splitMinor = 0;
    const splitAmong: string[] = [];
    if (chosen === 'split_between_others') {
      const after = balances(removed, t.expenses, t.settlements);
      splitMinor = before.get(uid)!.fairShare - after.get(uid)!.fairShare;
      for (const [other, b] of after) if (other !== uid && b.fairShare > before.get(other)!.fairShare) splitAmong.push(other);
    }

    tx.update(tripRef.collection('members').doc(uid), {
      removedAt: FieldValue.serverTimestamp(),
      removalMode: chosen,
      rejoinApproved: false,
    });
    tx.update(tripRef, { memberUids: FieldValue.arrayRemove(uid), memberCount: FieldValue.increment(-1) });
    const details = { uid, mode: chosen, netMinor: net, splitMinor, splitAmong, lines };
    audit(tx, tripRef, who.uid, 'member_removed', details);
    note(tx, tripRef, 'member_removed', details);
    return { mode: chosen, lines };
  });
});

/** Lets a removed member join again with the code; they come back as before (decided Dec 2026). */
export const reapproveMember = onCall(async (request) => {
  const who = caller(request);
  const { tripId, uid } = args(request, 'tripId', 'uid');
  const tripRef = db.doc(`trips/${tripId}`);
  await db.runTransaction(async (tx) => {
    const [trip, member] = await Promise.all([tx.get(tripRef), tx.get(tripRef.collection('members').doc(uid))]);
    if (!trip.exists) throw new HttpsError('not-found', "That trip doesn't exist.");
    requireAdmin(trip, who.uid);
    requireState(trip, 'active');
    if (!member.exists || member.get('removedAt') == null) throw new HttpsError('failed-precondition', "That person wasn't removed.");
    if (member.get('rejoinApproved') === true) return;
    tx.update(member.ref, { rejoinApproved: true });
    audit(tx, tripRef, who.uid, 'member_reapproved', { uid });
  });
  return {};
});

/** Hands admin to another current member; the old admin becomes a normal member. */
export const transferAdmin = onCall(async (request) => {
  const who = caller(request);
  const { tripId, uid } = args(request, 'tripId', 'uid');
  const tripRef = db.doc(`trips/${tripId}`);
  await db.runTransaction(async (tx) => {
    const trip = await tx.get(tripRef);
    if (!trip.exists) throw new HttpsError('not-found', "That trip doesn't exist.");
    requireAdmin(trip, who.uid);
    requireState(trip, 'active', 'closing');
    const current = (trip.get('memberUids') as string[] | undefined) ?? [];
    if (uid === who.uid || !current.includes(uid)) throw new HttpsError('failed-precondition', 'Pick another member of this trip.');
    tx.update(tripRef, { adminUid: uid });
    tx.update(tripRef.collection('members').doc(who.uid), { role: 'member' });
    tx.update(tripRef.collection('members').doc(uid), { role: 'admin' });
    audit(tx, tripRef, who.uid, 'admin_transferred', { fromUid: who.uid, toUid: uid });
  });
  return {};
});

/**
 * Ends the trip (active → closing). From now on the server rejects expense writes, so entries
 * that were still waiting on a phone are refused ("Couldn't add. The trip has ended").
 */
export const endTrip = onCall(async (request) => {
  const who = caller(request);
  const { tripId } = args(request, 'tripId');
  const tripRef = db.doc(`trips/${tripId}`);
  await db.runTransaction(async (tx) => {
    const trip = await tx.get(tripRef);
    if (!trip.exists) throw new HttpsError('not-found', "That trip doesn't exist.");
    requireAdmin(trip, who.uid);
    requireState(trip, 'active');
    tx.update(tripRef, { state: 'closing', endedAt: FieldValue.serverTimestamp() });
    audit(tx, tripRef, who.uid, 'trip_ended');
  });
  return {};
});

/** Closes the trip (closing → closed) once every balance is zero and no claim is waiting. Starts the 7-day lock. */
export const closeTrip = onCall(async (request) => {
  const who = caller(request);
  const { tripId } = args(request, 'tripId');
  const tripRef = db.doc(`trips/${tripId}`);
  await db.runTransaction(async (tx) => {
    const t = await loadTrip(tx, tripRef);
    requireAdmin(t.trip, who.uid);
    requireState(t.trip, 'closing');
    if (!canClose(balances(t.members, t.expenses, t.settlements), t.settlements)) {
      throw new HttpsError('failed-precondition', 'Some money is still owed or waiting to be confirmed.');
    }
    const lockEndsAt = Timestamp.fromMillis(Date.now() + LOCK_DAYS * 24 * 60 * 60 * 1000);
    tx.update(tripRef, { state: 'closed', closedAt: FieldValue.serverTimestamp(), lockEndsAt });
    audit(tx, tripRef, who.uid, 'trip_closed');
  });
  return {};
});

/**
 * The admin settles one who-pays-whom line (active or closing):
 *  - paying a removed member: confirmed on their behalf, since they can no longer open the trip
 *    (open item 2, decided Dec 2026);
 *  - otherwise: force-settled, for when the person owed never confirms.
 * A waiting "I've paid" claim for the same line is used if there is one.
 */
export const settleLine = onCall(async (request) => {
  const who = caller(request);
  const { tripId, fromUid, toUid } = args(request, 'tripId', 'fromUid', 'toUid');
  const tripRef = db.doc(`trips/${tripId}`);
  return db.runTransaction(async (tx) => {
    const t = await loadTrip(tx, tripRef);
    requireAdmin(t.trip, who.uid);
    requireState(t.trip, 'active', 'closing');
    const line = whoPaysWhom(t.members, balances(t.members, t.expenses, t.settlements)).find((l) => l.from === fromUid && l.to === toUid);
    if (line === undefined) throw new HttpsError('failed-precondition', 'That line is already settled.');

    const forRemoved = t.members.find((m) => m.uid === toUid)?.removal != null;
    const decision = {
      status: forRemoved ? 'confirmed' : 'force_settled',
      decidedAt: FieldValue.serverTimestamp(),
      decidedBy: who.uid,
      onBehalfOf: forRemoved ? toUid : null,
    };
    const claim = t.settlementDocs.find(
      (d) => d.get('status') === 'claimed' && d.get('fromUid') === fromUid && d.get('toUid') === toUid && d.get('amountMinor') === line.amount,
    );
    if (claim !== undefined) {
      tx.update(claim.ref, decision);
    } else {
      tx.create(tripRef.collection('settlements').doc(), {
        fromUid,
        toUid,
        amountMinor: line.amount,
        createdAt: FieldValue.serverTimestamp(),
        createdAtDevice: Date.now(),
        ...decision,
      });
    }
    const type = forRemoved ? 'settled_for_removed' : 'force_settled';
    const details = { fromUid, toUid, amountMinor: line.amount };
    audit(tx, tripRef, who.uid, type, details);
    note(tx, tripRef, type, details);
    return { status: decision.status, amountMinor: line.amount };
  });
});

/** Changes the estimated budget (active trips). Re-arms the budget alerts. */
export const setBudget = onCall(async (request) => {
  const who = caller(request);
  const { tripId } = args(request, 'tripId');
  const budget = (request.data as { budgetMinor?: unknown }).budgetMinor;
  if (typeof budget !== 'number' || !Number.isSafeInteger(budget) || budget <= 0) throw new HttpsError('invalid-argument', 'Enter an estimated budget.');
  if (budget > MAX_BUDGET_MINOR) throw new HttpsError('invalid-argument', 'That budget is too large.');
  await changeBudget(tripId, who.uid, 'budget_changed', () => budget);
  return { budgetMinor: budget };
});

/** "Reset the budget meter": the budget becomes what has been spent so far (meter at 100%). */
export const resetBudget = onCall(async (request) => {
  const who = caller(request);
  const { tripId } = args(request, 'tripId');
  const budget = await changeBudget(tripId, who.uid, 'budget_reset', (spent) => {
    if (spent <= 0) throw new HttpsError('failed-precondition', 'Nothing has been spent yet.');
    return spent;
  });
  return { budgetMinor: budget };
});

async function changeBudget(tripId: string, uid: string, type: string, next: (spent: number) => number): Promise<number> {
  const tripRef = db.doc(`trips/${tripId}`);
  return db.runTransaction(async (tx) => {
    const t = await loadTrip(tx, tripRef);
    requireAdmin(t.trip, uid);
    requireState(t.trip, 'active');
    const spent = t.expenses.filter((e) => !e.deleted).reduce((a, e) => a + e.amount, 0);
    const old = t.trip.get('estimatedBudgetMinor') as number;
    const budget = next(spent);
    if (budget === old) return budget;
    tx.update(tripRef, { estimatedBudgetMinor: budget });
    // Re-arm every alert (docs/budget-and-alerts.md).
    tx.set(tripRef.collection('summary').doc('current'), { alertsFired: [], alertsFiredAt: {} }, { mergeFields: ['alertsFired', 'alertsFiredAt'] });
    audit(tx, tripRef, uid, type, { oldValue: old, newValue: budget });
    return budget;
  });
}
