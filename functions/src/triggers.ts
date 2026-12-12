/*
 * Firestore triggers. Phones write expenses and settlement taps directly (so they work offline);
 * these triggers are the trusted record of what happened (audit log) and keep the summary
 * document (totals and budget alerts) up to date. Visible numbers never wait for them: the phones
 * compute totals themselves (docs/data-model.md, "Live totals and the summary document").
 */
import { FieldValue, type DocumentSnapshot } from 'firebase-admin/firestore';
import { onDocumentWritten } from 'firebase-functions/v2/firestore';
import { db, toMember } from './common.js';
import { dueAlerts } from './money.js';
import { expenseAudit, type ExpenseFields } from './rules.js';

/** Writes once per event: a retried trigger finds the document already there and stops. */
async function createOnce(path: string, data: object) {
  await db
    .doc(path)
    .create(data)
    .catch((e: { code?: number }) => {
      if (e.code !== 6) throw e; // 6 = ALREADY_EXISTS: this event was handled before.
    });
}

/** What one expense adds to the totals; nothing once it is deleted. */
function contribution(e: ExpenseFields | undefined) {
  return e === undefined || e.deleted ? null : { amount: e.amountMinor, categoryId: e.categoryId, paidBy: e.paidBy };
}

/** Audit entry and summary update for every expense add, edit and soft delete. */
export const onExpenseWritten = onDocumentWritten('trips/{tripId}/expenses/{expenseId}', async (event) => {
  const before = event.data?.before.exists ? (event.data.before.data() as ExpenseFields) : undefined;
  const after = event.data?.after.exists ? (event.data.after.data() as ExpenseFields) : undefined;
  const { tripId, expenseId } = event.params;

  const entry = expenseAudit(before, after);
  if (entry !== null && after !== undefined) {
    // The event id keeps a retried trigger from writing the same entry twice.
    await createOnce(`trips/${tripId}/auditLog/expense-${event.id}`, {
      ...entry,
      at: FieldValue.serverTimestamp(),
      expenseId,
      amountMinor: after.amountMinor,
      categoryId: after.categoryId,
      note: after.note,
    });
  }

  const was = contribution(before);
  const now = contribution(after);
  if (JSON.stringify(was) === JSON.stringify(now)) return;
  await updateSummary(tripId, event.id, was, now);
});

/**
 * summary/current: total, paid per person, spent per category and expense count, changed by the
 * difference one expense made. Then any budget alert that is now due is marked fired (the
 * notifications phase sends them). A marker per event keeps a retry from counting twice.
 */
async function updateSummary(tripId: string, eventId: string, was: ReturnType<typeof contribution>, now: ReturnType<typeof contribution>) {
  const tripRef = db.doc(`trips/${tripId}`);
  const summaryRef = tripRef.collection('summary').doc('current');
  const markerRef = summaryRef.collection('events').doc(eventId);
  await db.runTransaction(async (tx) => {
    const [marker, summary, trip, members] = await Promise.all([
      tx.get(markerRef),
      tx.get(summaryRef),
      tx.get(tripRef),
      tx.get(tripRef.collection('members')),
    ]);
    if (marker.exists || !trip.exists) return;

    const total = ((summary.get('totalMinor') as number | undefined) ?? 0) + (now?.amount ?? 0) - (was?.amount ?? 0);
    const paid = { ...((summary.get('paidMinor') as Record<string, number> | undefined) ?? {}) };
    const byCategory = { ...((summary.get('byCategoryMinor') as Record<string, number> | undefined) ?? {}) };
    let count = (summary.get('expenseCount') as number | undefined) ?? 0;
    const move = (c: NonNullable<ReturnType<typeof contribution>>, sign: 1 | -1) => {
      paid[c.paidBy] = (paid[c.paidBy] ?? 0) + sign * c.amount;
      byCategory[c.categoryId] = (byCategory[c.categoryId] ?? 0) + sign * c.amount;
      count += sign;
    };
    if (was !== null) move(was, -1);
    if (now !== null) move(now, 1);
    for (const k of Object.keys(byCategory)) if (byCategory[k] === 0) delete byCategory[k];

    const fired = (summary.get('alertsFired') as string[] | undefined) ?? [];
    const firedAt = { ...((summary.get('alertsFiredAt') as Record<string, unknown> | undefined) ?? {}) };
    const due = dueAlerts((trip.get('estimatedBudgetMinor') as number | undefined) ?? 0, members.docs.map(toMember), paid, fired);
    for (const key of due) firedAt[key] = FieldValue.serverTimestamp();

    tx.set(summaryRef, {
      totalMinor: total,
      paidMinor: paid,
      byCategoryMinor: byCategory,
      expenseCount: count,
      alertsFired: [...fired, ...due],
      alertsFiredAt: firedAt,
      updatedAt: FieldValue.serverTimestamp(),
    });
    tx.create(markerRef, { at: FieldValue.serverTimestamp() });
  });
}

/**
 * Audit entries for the settlement taps phones write: "I've paid", "Received", "Not received" and
 * "Retry". Settlements written by admin functions (force-settle, settled for a removed member,
 * settled outside on removal) are logged by those functions instead.
 */
export const onSettlementWritten = onDocumentWritten('trips/{tripId}/settlements/{settlementId}', async (event) => {
  const before: DocumentSnapshot | undefined = event.data?.before.exists ? event.data.before : undefined;
  const after: DocumentSnapshot | undefined = event.data?.after.exists ? event.data.after : undefined;
  if (after === undefined || after.get('onBehalfOf') != null) return;
  const was = before?.get('status') as string | undefined;
  const now = after.get('status') as string;

  let type: string | null = null;
  let actorUid = after.get('fromUid') as string;
  if (was === undefined && now === 'claimed') type = 'settlement_claimed';
  else if (was === 'claimed' && (now === 'confirmed' || now === 'rejected')) {
    type = now === 'confirmed' ? 'settlement_confirmed' : 'settlement_rejected';
    actorUid = after.get('toUid');
  } else if (was === 'rejected' && now === 'claimed') type = 'settlement_retried';
  if (type === null) return;

  await createOnce(`trips/${event.params.tripId}/auditLog/settlement-${event.id}`, {
    type,
    actorUid,
    at: FieldValue.serverTimestamp(),
    settlementId: event.params.settlementId,
    fromUid: after.get('fromUid'),
    toUid: after.get('toUid'),
    amountMinor: after.get('amountMinor'),
  });
});
