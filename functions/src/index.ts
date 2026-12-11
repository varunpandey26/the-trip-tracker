/*
 * Cloud Functions (docs/data-model.md, "Cloud Functions"). Phase 2: create a trip, join with a code,
 * change the nickname, and turn joining on/off. Phase 3: add a custom category, and the audit
 * trigger for expenses. They run with admin rights, so the checks here are the real ones; the app
 * only mirrors them for friendly messages.
 */
import { randomInt } from 'node:crypto';
import { initializeApp } from 'firebase-admin/app';
import { FieldValue, getFirestore, type DocumentReference, type Transaction } from 'firebase-admin/firestore';
import { setGlobalOptions } from 'firebase-functions/v2';
import { onDocumentWritten } from 'firebase-functions/v2/firestore';
import { HttpsError, onCall, type CallableRequest } from 'firebase-functions/v2/https';
import {
  checkNewCategory,
  checkNewTrip,
  checkNickname,
  expenseAudit,
  generateCode,
  isJoinBlocked,
  normalizeCode,
  recordFailedJoin,
  type ExpenseFields,
  type JoinLimit,
} from './rules.js';

// Next to Firestore (asia-south1) for fast calls from India.
setGlobalOptions({ region: 'asia-south1', maxInstances: 10 });
initializeApp();
const db = getFirestore();

interface Caller {
  uid: string;
  displayName: string;
  email: string;
  photoUrl: string | null;
}

function caller(request: CallableRequest): Caller {
  const auth = request.auth;
  if (!auth) throw new HttpsError('unauthenticated', 'Sign in first.');
  const token = auth.token;
  return {
    uid: auth.uid,
    displayName: (token.name as string | undefined) ?? token.email ?? 'Someone',
    email: token.email ?? '',
    photoUrl: (token.picture as string | undefined) ?? null,
  };
}

function audit(tx: Transaction, tripRef: DocumentReference, actorUid: string, type: string, data: object = {}) {
  tx.create(tripRef.collection('auditLog').doc(), { type, actorUid, at: FieldValue.serverTimestamp(), ...data });
}

function profile(tx: Transaction, who: Caller) {
  tx.set(
    db.doc(`users/${who.uid}`),
    { displayName: who.displayName, email: who.email, photoUrl: who.photoUrl, updatedAt: FieldValue.serverTimestamp() },
    { merge: true },
  );
}

function newMember(who: Caller, nickname: string, role: 'admin' | 'member') {
  return {
    uid: who.uid,
    displayName: who.displayName,
    photoUrl: who.photoUrl,
    nickname,
    role,
    joinedAt: FieldValue.serverTimestamp(),
    removedAt: null,
  };
}

/** Creates a trip with a unique code; the caller becomes its admin. Returns { tripId, code }. */
export const createTrip = onCall(async (request) => {
  const who = caller(request);
  const trip = checkNewTrip(request.data);
  if (typeof trip === 'string') throw new HttpsError('invalid-argument', trip);

  const tripRef = db.collection('trips').doc();
  const code = await db.runTransaction(async (tx) => {
    let code: string | null = null;
    for (let attempt = 0; attempt < 8 && code === null; attempt++) {
      const candidate = generateCode(randomInt);
      if (!(await tx.get(db.doc(`tripCodes/${candidate}`))).exists) code = candidate;
    }
    if (code === null) throw new HttpsError('unavailable', 'Could not make a trip code. Try again.');
    const user = await tx.get(db.doc(`users/${who.uid}`));
    const nickname = (user.get('nickname') as string | undefined) ?? '';

    tx.create(tripRef, {
      name: trip.name,
      currency: trip.currency,
      estimatedBudgetMinor: trip.budgetMinor,
      state: 'active',
      adminUid: who.uid,
      code,
      joiningOpen: true,
      memberCount: 1,
      createdAt: FieldValue.serverTimestamp(),
    });
    tx.create(tripRef.collection('members').doc(who.uid), newMember(who, nickname, 'admin'));
    tx.create(db.doc(`tripCodes/${code}`), { tripId: tripRef.id, createdAt: FieldValue.serverTimestamp() });
    profile(tx, who);
    audit(tx, tripRef, who.uid, 'trip_created', { name: trip.name, estimatedBudgetMinor: trip.budgetMinor });
    return code;
  });
  return { tripId: tripRef.id, code };
});

/**
 * Joins a trip by code. Wrong codes count towards the limit of failed tries; removed members are
 * blocked until the admin re-approves them. Returns { tripId, alreadyMember }.
 */
export const joinTrip = onCall(async (request) => {
  const who = caller(request);
  const now = Date.now();
  const limitRef = db.doc(`joinLimits/${who.uid}`);
  const limit = (await limitRef.get()).data() as JoinLimit | undefined;
  if (isJoinBlocked(limit, now)) throw new HttpsError('resource-exhausted', 'Too many tries. Try again in a while.');

  const code = normalizeCode((request.data as { code?: unknown } | null)?.code);
  const codeDoc = code === null ? null : await db.doc(`tripCodes/${code}`).get();
  const tripId = codeDoc?.exists ? (codeDoc.get('tripId') as string) : null;
  if (tripId === null) {
    await limitRef.set(recordFailedJoin(limit, now));
    throw new HttpsError('not-found', "That code doesn't match a trip. Check it with the trip admin.");
  }

  const tripRef = db.doc(`trips/${tripId}`);
  const memberRef = tripRef.collection('members').doc(who.uid);
  return db.runTransaction(async (tx) => {
    const [trip, member, user] = await Promise.all([tx.get(tripRef), tx.get(memberRef), tx.get(db.doc(`users/${who.uid}`))]);
    if (!trip.exists) throw new HttpsError('not-found', "That code doesn't match a trip. Check it with the trip admin.");
    if (member.exists) {
      if (member.get('removedAt') != null) {
        throw new HttpsError('permission-denied', 'You were removed from this trip. Ask the admin to let you back in.');
      }
      return { tripId, alreadyMember: true };
    }
    if (trip.get('state') !== 'active') throw new HttpsError('failed-precondition', 'This trip has ended, so nobody new can join.');
    if (trip.get('joiningOpen') !== true) throw new HttpsError('failed-precondition', 'The admin has turned joining off for this trip.');

    const nickname = (user.get('nickname') as string | undefined) ?? '';
    tx.create(memberRef, newMember(who, nickname, 'member'));
    tx.update(tripRef, { memberCount: FieldValue.increment(1) });
    profile(tx, who);
    audit(tx, tripRef, who.uid, 'member_joined', { displayName: who.displayName });
    return { tripId, alreadyMember: false };
  });
});

/** Sets the caller's one nickname (empty clears it) and copies it to every trip they are still in. */
export const setNickname = onCall(async (request) => {
  const who = caller(request);
  const nickname = checkNickname((request.data as { nickname?: unknown } | null)?.nickname);
  if (nickname === null) throw new HttpsError('invalid-argument', 'Keep the nickname under 30 characters.');

  const memberships = await db.collectionGroup('members').where('uid', '==', who.uid).get();
  await db.runTransaction(async (tx) => {
    const userRef = db.doc(`users/${who.uid}`);
    const old = ((await tx.get(userRef)).get('nickname') as string | undefined) ?? '';
    const live = [];
    for (const m of memberships.docs) {
      if (m.get('removedAt') != null) continue;
      const tripRef = m.ref.parent.parent!;
      const trip = await tx.get(tripRef);
      if (trip.exists && trip.get('state') !== 'closed') live.push({ member: m.ref, trip: tripRef });
    }
    tx.set(userRef, { nickname, updatedAt: FieldValue.serverTimestamp() }, { merge: true });
    if (old === nickname) return;
    for (const { member, trip } of live) {
      tx.update(member, { nickname });
      audit(tx, trip, who.uid, 'nickname_changed', { oldValue: old, newValue: nickname });
    }
  });
  return { nickname };
});

/** Admin only: turn joining with the trip code on or off. */
export const setJoining = onCall(async (request) => {
  const who = caller(request);
  const data = (request.data ?? {}) as { tripId?: unknown; open?: unknown };
  if (typeof data.tripId !== 'string' || typeof data.open !== 'boolean') throw new HttpsError('invalid-argument', 'Bad request.');
  const tripRef = db.doc(`trips/${data.tripId}`);
  const open = data.open;
  await db.runTransaction(async (tx) => {
    const trip = await tx.get(tripRef);
    if (!trip.exists || trip.get('adminUid') !== who.uid) throw new HttpsError('permission-denied', 'Only the admin can do that.');
    if (trip.get('state') !== 'active') throw new HttpsError('failed-precondition', 'This trip has ended.');
    if (trip.get('joiningOpen') === open) return;
    tx.update(tripRef, { joiningOpen: open });
    audit(tx, tripRef, who.uid, open ? 'joining_opened' : 'joining_closed');
  });
  return { open };
});

/** Any member of an active trip adds a custom category with an unused colour and icon. Returns { categoryId }. */
export const addCategory = onCall(async (request) => {
  const who = caller(request);
  const data = (request.data ?? {}) as { tripId?: unknown };
  if (typeof data.tripId !== 'string' || data.tripId.length === 0) throw new HttpsError('invalid-argument', 'Bad request.');
  const tripRef = db.doc(`trips/${data.tripId}`);
  const categoryRef = tripRef.collection('categories').doc();
  await db.runTransaction(async (tx) => {
    const [trip, member, existing] = await Promise.all([
      tx.get(tripRef),
      tx.get(tripRef.collection('members').doc(who.uid)),
      tx.get(tripRef.collection('categories')),
    ]);
    if (!trip.exists || !member.exists || member.get('removedAt') != null) {
      throw new HttpsError('permission-denied', "You're not a member of this trip.");
    }
    if (trip.get('state') !== 'active') throw new HttpsError('failed-precondition', 'This trip has ended.');
    const category = checkNewCategory(
      request.data,
      existing.docs.map((d) => ({ name: d.get('name'), colorKey: d.get('colorKey'), iconKey: d.get('iconKey') })),
    );
    if (typeof category === 'string') throw new HttpsError('invalid-argument', category);
    tx.create(categoryRef, { ...category, createdBy: who.uid, createdAt: FieldValue.serverTimestamp() });
    audit(tx, tripRef, who.uid, 'category_added', { categoryId: categoryRef.id, name: category.name });
  });
  return { categoryId: categoryRef.id };
});

/**
 * Writes the audit entry for every expense add, edit and soft delete. Phones write expenses
 * directly (so it works offline); this trigger is the trusted record of what changed.
 */
export const onExpenseWritten = onDocumentWritten('trips/{tripId}/expenses/{expenseId}', async (event) => {
  const before = event.data?.before.exists ? (event.data.before.data() as ExpenseFields) : undefined;
  const after = event.data?.after.exists ? (event.data.after.data() as ExpenseFields) : undefined;
  const entry = expenseAudit(before, after);
  if (entry === null || after === undefined) return;
  // The event id keeps a retried trigger from writing the same entry twice.
  await db
    .doc(`trips/${event.params.tripId}/auditLog/expense-${event.id}`)
    .create({
      ...entry,
      at: FieldValue.serverTimestamp(),
      expenseId: event.params.expenseId,
      amountMinor: after.amountMinor,
      categoryId: after.categoryId,
      note: after.note,
    })
    .catch((e: { code?: number }) => {
      if (e.code !== 6) throw e; // 6 = ALREADY_EXISTS: this event was handled before.
    });
});
