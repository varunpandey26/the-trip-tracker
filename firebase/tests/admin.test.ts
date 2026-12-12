/* Phase 4 functions on the emulators: admin actions, settlements, budget, summary and audit triggers. */
import { after, before, beforeEach, test } from 'node:test';
import assert from 'node:assert/strict';
import type { RulesTestEnvironment } from '@firebase/rules-unit-testing';
import { collection, doc, getDoc, getDocs, query, serverTimestamp, setDoc, updateDoc, where, type Firestore } from 'firebase/firestore';
import { errorCode, signIn, testEnvironment, type Client } from './helpers.js';

let env: RulesTestEnvironment;
const clients: Client[] = [];

before(async () => {
  env = await testEnvironment();
});
after(async () => {
  await Promise.all(clients.map((c) => c.close()));
  await env.cleanup();
});
beforeEach(async () => {
  await env.clearFirestore();
});

async function person(name: string): Promise<Client> {
  const c = await signIn(name);
  clients.push(c);
  return c;
}

/** Alice's trip (budget ₹50,000) with Dave and Erin, in that join order. */
async function trip() {
  const alice = await person('Alice');
  const dave = await person('Dave');
  const erin = await person('Erin');
  const { tripId, code } = await alice.call<{ tripId: string; code: string }>('createTrip', { name: 'Goa', budgetMinor: 5_000_000, currency: 'INR' });
  await dave.call('joinTrip', { code });
  await erin.call('joinTrip', { code });
  return { alice, dave, erin, tripId, code };
}

let n = 0;
/** Adds an expense the way the phone does. */
async function spend(c: Client, tripId: string, amountMinor: number, participants: string[], categoryId = 'food') {
  const t = (await getDoc(doc(c.db, `trips/${tripId}`))).data()!;
  const id = `x${++n}`;
  await setDoc(doc(c.db, `trips/${tripId}/expenses/${id}`), {
    paidBy: c.uid,
    amountMinor,
    categoryId,
    note: '',
    participants,
    sharesMinor: Object.fromEntries(participants.map((p) => [p, 0])),
    createdAt: serverTimestamp(),
    createdAtDevice: Date.now(),
    updatedAtDevice: null,
    location: null,
    locationNote: 'not captured',
    place: null,
    deleted: false,
    joinSeq: (t.joinOrder as string[]).length,
  });
  return id;
}

async function until<T>(read: () => Promise<T | undefined>, what: string): Promise<T> {
  for (let i = 0; i < 80; i++) {
    const v = await read();
    if (v !== undefined) return v;
    await new Promise((r) => setTimeout(r, 250));
  }
  throw new Error(`Timed out waiting for ${what}`);
}

async function entries(db: Firestore, tripId: string, type: string) {
  return (await getDocs(query(collection(db, `trips/${tripId}/auditLog`), where('type', '==', type)))).docs.map((d) => d.data());
}

const settlementsOf = async (db: Firestore, tripId: string) => (await getDocs(collection(db, `trips/${tripId}/settlements`))).docs.map((d) => d.data());

test('only the admin can do admin actions', async () => {
  const { dave, erin, tripId } = await trip();
  for (const [fn, data] of [
    ['removeMember', { tripId, uid: erin.uid, mode: 'settled_outside' }],
    ['reapproveMember', { tripId, uid: erin.uid }],
    ['transferAdmin', { tripId, uid: dave.uid }],
    ['endTrip', { tripId }],
    ['closeTrip', { tripId }],
    ['settleLine', { tripId, fromUid: erin.uid, toUid: dave.uid }],
    ['setBudget', { tripId, budgetMinor: 100 }],
    ['resetBudget', { tripId }],
  ] as const) {
    assert.equal(await errorCode(dave.call(fn, data)), 'functions/permission-denied', fn);
  }
});

test('removing someone who owes, split between others: their share moves and they lose access', async () => {
  const { alice, dave, erin, tripId, code } = await trip();
  await spend(alice, tripId, 3000, [alice.uid, dave.uid, erin.uid]);
  // Owes 1,000: "pay back through settlements" is for people who are owed, so it's refused.
  assert.equal(await errorCode(alice.call('removeMember', { tripId, uid: dave.uid, mode: 'pay_back_through_settlements' })), 'functions/invalid-argument');
  assert.equal(await errorCode(alice.call('removeMember', { tripId, uid: alice.uid, mode: 'settled_outside' })), 'functions/failed-precondition');

  await alice.call('removeMember', { tripId, uid: dave.uid, mode: 'split_between_others' });
  const t = (await getDoc(doc(alice.db, `trips/${tripId}`))).data()!;
  assert.deepEqual(t.memberUids, [alice.uid, erin.uid]);
  assert.deepEqual(t.joinOrder, [alice.uid, dave.uid, erin.uid]);
  assert.equal(t.memberCount, 2);
  const m = (await getDoc(doc(alice.db, `trips/${tripId}/members/${dave.uid}`))).data()!;
  assert.ok(m.removedAt);
  assert.equal(m.removalMode, 'split_between_others');
  const [removed] = await entries(alice.db, tripId, 'member_removed');
  assert.equal(removed!.splitMinor, 1000);
  assert.deepEqual([...removed!.splitAmong].sort(), [alice.uid, erin.uid].sort());
  assert.equal((await getDocs(collection(alice.db, `trips/${tripId}/notes`))).size, 1);

  // Dave can't read the live trip or add to it, and the code doesn't let him back in.
  assert.equal(await errorCode(getDoc(doc(dave.db, `trips/${tripId}`))), 'permission-denied');
  assert.equal(await errorCode(dave.call('joinTrip', { code })), 'functions/permission-denied');
});

test('a re-approved member comes back as before', async () => {
  const { alice, dave, tripId, code } = await trip();
  const joinedAt = (await getDoc(doc(alice.db, `trips/${tripId}/members/${dave.uid}`))).get('joinedAt');
  await spend(dave, tripId, 2000, [dave.uid, alice.uid]);
  await alice.call('removeMember', { tripId, uid: dave.uid, mode: 'pay_back_through_settlements' });
  await alice.call('reapproveMember', { tripId, uid: dave.uid });
  await dave.call('joinTrip', { code });

  const m = (await getDoc(doc(alice.db, `trips/${tripId}/members/${dave.uid}`))).data()!;
  assert.equal(m.removedAt, null);
  assert.equal(m.removalMode, null);
  assert.ok(m.joinedAt.isEqual(joinedAt));
  const t = (await getDoc(doc(alice.db, `trips/${tripId}`))).data()!;
  assert.ok(t.memberUids.includes(dave.uid));
  assert.equal(t.memberCount, 3);
  assert.equal((await entries(alice.db, tripId, 'member_rejoined')).length, 1);
  await spend(dave, tripId, 500, [dave.uid]);
});

test('removing someone who is owed, settled outside: their lines are recorded as force-settled', async () => {
  const { alice, dave, erin, tripId } = await trip();
  await spend(dave, tripId, 3000, [alice.uid, dave.uid, erin.uid]);
  await alice.call('removeMember', { tripId, uid: dave.uid, mode: 'settled_outside' });
  const s = await settlementsOf(alice.db, tripId);
  assert.deepEqual(
    s.map((x) => [x.fromUid, x.toUid, x.amountMinor, x.status]).sort(),
    [[alice.uid, dave.uid, 1000, 'force_settled'], [erin.uid, dave.uid, 1000, 'force_settled']].sort(),
  );
});

test('the admin settles a line owed to a removed member on their behalf', async () => {
  const { alice, dave, erin, tripId } = await trip();
  await spend(dave, tripId, 3000, [alice.uid, dave.uid, erin.uid]);
  await alice.call('removeMember', { tripId, uid: dave.uid, mode: 'pay_back_through_settlements' });
  // Erin says she paid; Dave can't confirm any more, so the admin does.
  await setDoc(doc(erin.db, `trips/${tripId}/settlements/c1`), {
    fromUid: erin.uid, toUid: dave.uid, amountMinor: 1000, status: 'claimed',
    createdAt: serverTimestamp(), createdAtDevice: 1, decidedAt: null, decidedBy: null, onBehalfOf: null,
  });
  const r = await alice.call<{ status: string }>('settleLine', { tripId, fromUid: erin.uid, toUid: dave.uid });
  assert.equal(r.status, 'confirmed');
  const c1 = (await getDoc(doc(alice.db, `trips/${tripId}/settlements/c1`))).data()!;
  assert.equal(c1.status, 'confirmed');
  assert.equal(c1.onBehalfOf, dave.uid);
  assert.equal(c1.decidedBy, alice.uid);
  // Alice's own line has no claim: a new confirmed settlement is written.
  await alice.call('settleLine', { tripId, fromUid: alice.uid, toUid: dave.uid });
  assert.equal(await errorCode(alice.call('settleLine', { tripId, fromUid: alice.uid, toUid: dave.uid })), 'functions/failed-precondition');
  assert.equal((await entries(alice.db, tripId, 'settled_for_removed')).length, 2);
});

test('settlement taps are logged by the trigger', async () => {
  const { alice, erin, tripId } = await trip();
  await spend(alice, tripId, 2000, [alice.uid, erin.uid]);
  const ref = doc(erin.db, `trips/${tripId}/settlements/p1`);
  await setDoc(ref, {
    fromUid: erin.uid, toUid: alice.uid, amountMinor: 1000, status: 'claimed',
    createdAt: serverTimestamp(), createdAtDevice: 1, decidedAt: null, decidedBy: null, onBehalfOf: null,
  });
  await until(async () => (await entries(alice.db, tripId, 'settlement_claimed'))[0], 'settlement_claimed');
  await updateDoc(doc(alice.db, `trips/${tripId}/settlements/p1`), { status: 'confirmed', decidedBy: alice.uid, decidedAt: serverTimestamp() });
  const confirmed = await until(async () => (await entries(alice.db, tripId, 'settlement_confirmed'))[0], 'settlement_confirmed');
  assert.equal(confirmed.actorUid, alice.uid);
  assert.equal(confirmed.amountMinor, 1000);
});

test('ending the trip stops expenses and joining; closing waits until everything is settled', async () => {
  const { alice, dave, erin, tripId, code } = await trip();
  await spend(alice, tripId, 3000, [alice.uid, dave.uid, erin.uid]);
  assert.equal(await errorCode(alice.call('closeTrip', { tripId })), 'functions/failed-precondition');
  await alice.call('endTrip', { tripId });
  assert.equal((await getDoc(doc(alice.db, `trips/${tripId}`))).get('state'), 'closing');

  // A late entry from a phone is refused by the server.
  assert.equal(await errorCode(spend(dave, tripId, 100, [dave.uid])), 'permission-denied');
  const carol = await person('Carol');
  assert.equal(await errorCode(carol.call('joinTrip', { code })), 'functions/failed-precondition');
  assert.equal(await errorCode(alice.call('removeMember', { tripId, uid: dave.uid, mode: 'settled_outside' })), 'functions/failed-precondition');

  // Dave and Erin each owe 1,000. Dave pays and Alice confirms; Erin never does, so Alice force-settles.
  await setDoc(doc(dave.db, `trips/${tripId}/settlements/d1`), {
    fromUid: dave.uid, toUid: alice.uid, amountMinor: 1000, status: 'claimed',
    createdAt: serverTimestamp(), createdAtDevice: 1, decidedAt: null, decidedBy: null, onBehalfOf: null,
  });
  assert.equal(await errorCode(alice.call('closeTrip', { tripId })), 'functions/failed-precondition');
  await updateDoc(doc(alice.db, `trips/${tripId}/settlements/d1`), { status: 'confirmed', decidedBy: alice.uid, decidedAt: serverTimestamp() });
  const r = await alice.call<{ status: string }>('settleLine', { tripId, fromUid: erin.uid, toUid: alice.uid });
  assert.equal(r.status, 'force_settled');
  assert.equal((await entries(alice.db, tripId, 'force_settled')).length, 1);

  await alice.call('closeTrip', { tripId });
  const t = (await getDoc(doc(alice.db, `trips/${tripId}`))).data()!;
  assert.equal(t.state, 'closed');
  assert.ok(t.lockEndsAt.toMillis() - t.closedAt.toMillis() >= 7 * 24 * 60 * 60 * 1000 - 5000);
  assert.equal(await errorCode(alice.call('settleLine', { tripId, fromUid: erin.uid, toUid: alice.uid })), 'functions/failed-precondition');
});

test('admin transfer: the old admin loses admin rights', async () => {
  const { alice, erin, tripId } = await trip();
  assert.equal(await errorCode(alice.call('transferAdmin', { tripId, uid: alice.uid })), 'functions/failed-precondition');
  await alice.call('transferAdmin', { tripId, uid: erin.uid });
  assert.equal((await getDoc(doc(alice.db, `trips/${tripId}`))).get('adminUid'), erin.uid);
  assert.equal((await getDoc(doc(alice.db, `trips/${tripId}/members/${alice.uid}`))).get('role'), 'member');
  assert.equal((await getDoc(doc(alice.db, `trips/${tripId}/members/${erin.uid}`))).get('role'), 'admin');
  assert.equal(await errorCode(alice.call('endTrip', { tripId })), 'functions/permission-denied');
  await erin.call('endTrip', { tripId });
});

test('the summary keeps totals, and budget alerts fire once and re-arm when the budget changes', async () => {
  const { alice, dave, tripId } = await trip();
  assert.equal(await errorCode(alice.call('resetBudget', { tripId })), 'functions/failed-precondition');
  await spend(alice, tripId, 4_100_000, [alice.uid, dave.uid], 'stay');
  const id = await spend(dave, tripId, 100_000, [dave.uid], 'fuel');
  const summary = () => getDoc(doc(alice.db, `trips/${tripId}/summary/current`));
  const s = await until(async () => ((await summary()).get('expenseCount') === 2 ? (await summary()).data() : undefined), 'summary');
  assert.equal(s.totalMinor, 4_200_000);
  assert.deepEqual(s.byCategoryMinor, { stay: 4_100_000, fuel: 100_000 });
  assert.equal(s.paidMinor[alice.uid], 4_100_000);
  // 84% of the trip budget; Alice paid 246% of her ₹16,667 share.
  assert.ok(s.alertsFired.includes('group:80'));
  assert.ok(s.alertsFired.includes(`person:${alice.uid}:100`));
  assert.ok(!s.alertsFired.includes('group:100'));

  // Deleting an expense takes it out of the totals.
  await updateDoc(doc(dave.db, `trips/${tripId}/expenses/${id}`), { deleted: true, updatedAtDevice: 2 });
  await until(async () => ((await summary()).get('expenseCount') === 1 ? true : undefined), 'delete in summary');
  assert.equal((await summary()).get('totalMinor'), 4_100_000);
  assert.deepEqual((await summary()).get('byCategoryMinor'), { stay: 4_100_000 });

  await alice.call('setBudget', { tripId, budgetMinor: 10_000_000 });
  assert.deepEqual((await summary()).get('alertsFired'), []);
  const [changed] = await entries(alice.db, tripId, 'budget_changed');
  assert.deepEqual([changed!.oldValue, changed!.newValue], [5_000_000, 10_000_000]);

  const r = await alice.call<{ budgetMinor: number }>('resetBudget', { tripId });
  assert.equal(r.budgetMinor, 4_100_000);
  assert.equal((await getDoc(doc(alice.db, `trips/${tripId}`))).get('estimatedBudgetMinor'), 4_100_000);
  assert.equal((await entries(alice.db, tripId, 'budget_reset')).length, 1);
});
