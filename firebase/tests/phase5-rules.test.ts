/* Phase 5 security rules: each phone reports only its own sync state for the end-trip gate. */
import { after, before, beforeEach, test } from 'node:test';
import { assertFails, assertSucceeds, type RulesTestEnvironment } from '@firebase/rules-unit-testing';
import { doc, serverTimestamp, setDoc, updateDoc } from 'firebase/firestore';
import { testEnvironment } from './helpers.js';

let env: RulesTestEnvironment;

before(async () => {
  env = await testEnvironment();
});
after(async () => {
  await env.cleanup();
});

beforeEach(async () => {
  await env.clearFirestore();
  await env.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await setDoc(doc(db, 'trips/t1'), { state: 'active', adminUid: 'alice', memberUids: ['alice', 'dave'], joinOrder: ['alice', 'bob', 'dave'] });
    for (const uid of ['alice', 'bob', 'dave']) {
      await setDoc(doc(db, `trips/t1/members/${uid}`), { uid, role: uid === 'alice' ? 'admin' : 'member', removedAt: uid === 'bob' ? new Date(1) : null });
    }
  });
});

const as = (uid: string) => env.authenticatedContext(uid).firestore();
const report = (pending: number) => ({ sync: { pending, at: serverTimestamp() } });

test('a member reports their own sync state', async () => {
  await assertSucceeds(updateDoc(doc(as('dave'), 'trips/t1/members/dave'), report(2)));
  await assertSucceeds(updateDoc(doc(as('dave'), 'trips/t1/members/dave'), report(0)));
});

test("nobody reports another member's sync state", async () => {
  await assertFails(updateDoc(doc(as('alice'), 'trips/t1/members/dave'), report(0)));
});

test('a removed member cannot report', async () => {
  await assertFails(updateDoc(doc(as('bob'), 'trips/t1/members/bob'), report(0)));
});

test('only the sync field, with the server time and a sane count', async () => {
  const d = doc(as('dave'), 'trips/t1/members/dave');
  await assertFails(updateDoc(d, { role: 'admin' }));
  await assertFails(updateDoc(d, { ...report(0), nickname: 'x' }));
  await assertFails(updateDoc(d, { sync: { pending: 0, at: new Date(5) } }));
  await assertFails(updateDoc(d, { sync: { pending: -1, at: serverTimestamp() } }));
  await assertFails(updateDoc(d, { sync: { pending: 1, at: serverTimestamp(), extra: true } }));
});

test('reporting works while closing, not once closed', async () => {
  const d = () => doc(as('dave'), 'trips/t1/members/dave');
  await env.withSecurityRulesDisabled((ctx) => updateDoc(doc(ctx.firestore(), 'trips/t1'), { state: 'closing' }));
  await assertSucceeds(updateDoc(d(), report(0)));
  await env.withSecurityRulesDisabled((ctx) => updateDoc(doc(ctx.firestore(), 'trips/t1'), { state: 'closed' }));
  await assertFails(updateDoc(d(), report(0)));
});

test('members still cannot create or delete member documents', async () => {
  await assertFails(setDoc(doc(as('dave'), 'trips/t1/members/zed'), { uid: 'zed' }));
});

function expense(paidBy: string, extra: Record<string, unknown> = {}) {
  return {
    paidBy,
    amountMinor: 1000,
    categoryId: 'food',
    note: '',
    participants: [paidBy],
    sharesMinor: { [paidBy]: 1000 },
    createdAt: serverTimestamp(),
    createdAtDevice: 1,
    updatedAtDevice: null,
    location: null,
    locationNote: 'not captured',
    place: null,
    deleted: false,
    joinSeq: 3,
    ...extra,
  };
}

test('an expense may name its receipt photo, only as receipt.jpg', async () => {
  const db = as('dave');
  await assertSucceeds(setDoc(doc(db, 'trips/t1/expenses/r1'), expense('dave', { receipt: 'receipt.jpg' })));
  await assertSucceeds(setDoc(doc(db, 'trips/t1/expenses/r2'), expense('dave', { receipt: null })));
  await assertSucceeds(setDoc(doc(db, 'trips/t1/expenses/r3'), expense('dave')));
  await assertFails(setDoc(doc(db, 'trips/t1/expenses/r4'), expense('dave', { receipt: '../x.jpg' })));
  await assertFails(setDoc(doc(db, 'trips/t1/expenses/r5'), expense('dave', { receipt: 'photo.png' })));
});

test('an edit cannot add, change or drop the receipt (Phase 7 adds that)', async () => {
  const db = as('dave');
  await assertSucceeds(setDoc(doc(db, 'trips/t1/expenses/r1'), expense('dave', { receipt: 'receipt.jpg' })));
  await assertSucceeds(setDoc(doc(db, 'trips/t1/expenses/r2'), expense('dave')));
  await assertSucceeds(updateDoc(doc(db, 'trips/t1/expenses/r1'), { note: 'Dinner', updatedAtDevice: 2 }));
  await assertFails(updateDoc(doc(db, 'trips/t1/expenses/r1'), { receipt: null, updatedAtDevice: 3 }));
  await assertFails(updateDoc(doc(db, 'trips/t1/expenses/r2'), { receipt: 'receipt.jpg', updatedAtDevice: 3 }));
});
