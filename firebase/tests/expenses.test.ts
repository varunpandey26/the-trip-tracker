/* Security rules for expenses and categories (Phase 3). */
import { after, before, beforeEach, test } from 'node:test';
import { assertFails, assertSucceeds, type RulesTestEnvironment } from '@firebase/rules-unit-testing';
import { deleteDoc, doc, getDoc, serverTimestamp, setDoc, updateDoc } from 'firebase/firestore';
import { testEnvironment } from './helpers.js';

let env: RulesTestEnvironment;

before(async () => {
  env = await testEnvironment();
});
after(async () => {
  await env.cleanup();
});

const stored = {
  paidBy: 'alice',
  amountMinor: 120000,
  categoryId: 'food',
  note: 'Dinner',
  participants: ['alice', 'dave'],
  sharesMinor: { alice: 60000, dave: 60000 },
  createdAt: new Date(1),
  createdAtDevice: 1,
  updatedAtDevice: null,
  location: { lat: 15.5, lng: 73.8, accuracyM: 12, capturedAt: 1 },
  locationNote: null,
  place: 'Calangute',
  deleted: false,
  joinSeq: 3,
};

beforeEach(async () => {
  await env.clearFirestore();
  await env.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await setDoc(doc(db, 'trips/t1'), { name: 'Goa', state: 'active', adminUid: 'alice', memberUids: ['alice', 'dave'], joinOrder: ['alice', 'bob', 'dave'] });
    await setDoc(doc(db, 'trips/t1/members/alice'), { uid: 'alice', role: 'admin', removedAt: null });
    await setDoc(doc(db, 'trips/t1/members/dave'), { uid: 'dave', role: 'member', removedAt: null });
    await setDoc(doc(db, 'trips/t1/members/bob'), { uid: 'bob', role: 'member', removedAt: 123 });
    await setDoc(doc(db, 'trips/t1/expenses/e1'), stored);
    await setDoc(doc(db, 'trips/t1/categories/c1'), { name: 'Gifts', colorKey: 'cyan', iconKey: 'gift' });
  });
});

const as = (uid: string) => env.authenticatedContext(uid).firestore();

/** A new expense as the phone writes it. */
function fresh(paidBy: string, extra: Record<string, unknown> = {}) {
  return {
    paidBy,
    amountMinor: 50050,
    categoryId: 'fuel',
    note: 'Diesel',
    participants: [paidBy, 'alice'],
    sharesMinor: { [paidBy]: 25025, alice: 25025 },
    createdAt: serverTimestamp(),
    createdAtDevice: Date.now(),
    updatedAtDevice: null,
    location: null,
    locationNote: 'not captured',
    place: null,
    deleted: false,
    joinSeq: 3,
    ...extra,
  };
}

test('a member adds their own expense, with or without a location', async () => {
  await assertSucceeds(setDoc(doc(as('dave'), 'trips/t1/expenses/n1'), fresh('dave')));
  await assertSucceeds(
    setDoc(doc(as('dave'), 'trips/t1/expenses/n2'), fresh('dave', { location: { lat: 1, lng: 2, accuracyM: 5, capturedAt: 3 }, locationNote: null, place: 'Panaji' })),
  );
});

test('nobody adds an expense in someone else\'s name', async () => {
  await assertFails(setDoc(doc(as('dave'), 'trips/t1/expenses/n1'), fresh('alice')));
});

test('outsiders and removed members cannot add expenses or read them', async () => {
  await assertFails(setDoc(doc(as('carol'), 'trips/t1/expenses/n1'), fresh('carol')));
  await assertFails(setDoc(doc(as('bob'), 'trips/t1/expenses/n1'), fresh('bob')));
  await assertFails(getDoc(doc(as('carol'), 'trips/t1/expenses/e1')));
  await assertFails(getDoc(doc(as('bob'), 'trips/t1/expenses/e1')));
  await assertSucceeds(getDoc(doc(as('dave'), 'trips/t1/expenses/e1')));
});

test('amounts are whole positive minor units and the fields are fixed', async () => {
  const db = as('dave');
  await assertFails(setDoc(doc(db, 'trips/t1/expenses/n1'), fresh('dave', { amountMinor: 0 })));
  await assertFails(setDoc(doc(db, 'trips/t1/expenses/n1'), fresh('dave', { amountMinor: 10.5 })));
  await assertFails(setDoc(doc(db, 'trips/t1/expenses/n1'), fresh('dave', { participants: [] })));
  await assertFails(setDoc(doc(db, 'trips/t1/expenses/n1'), fresh('dave', { extra: true })));
  await assertFails(setDoc(doc(db, 'trips/t1/expenses/n1'), fresh('dave', { deleted: true })));
  await assertFails(setDoc(doc(db, 'trips/t1/expenses/n1'), fresh('dave', { createdAt: new Date(5) })));
  await assertFails(setDoc(doc(db, 'trips/t1/expenses/n1'), fresh('dave', { locationNote: 'somewhere' })));
  const { note: _note, ...withoutNote } = fresh('dave');
  await assertFails(setDoc(doc(db, 'trips/t1/expenses/n1'), withoutNote));
});

test('the payer edits and soft-deletes their expense; others cannot', async () => {
  await assertFails(updateDoc(doc(as('dave'), 'trips/t1/expenses/e1'), { amountMinor: 1 }));
  const mine = doc(as('alice'), 'trips/t1/expenses/e1');
  await assertSucceeds(updateDoc(mine, { amountMinor: 90000, note: 'Dinner and dessert', updatedAtDevice: 2 }));
  await assertFails(deleteDoc(mine));
  await assertSucceeds(updateDoc(mine, { deleted: true, updatedAtDevice: 3 }));
  await assertFails(updateDoc(mine, { deleted: false, updatedAtDevice: 4 }));
});

test('where, when and who paid never change', async () => {
  const mine = doc(as('alice'), 'trips/t1/expenses/e1');
  await assertFails(updateDoc(mine, { location: null }));
  await assertFails(updateDoc(mine, { place: 'Elsewhere' }));
  await assertFails(updateDoc(mine, { createdAtDevice: 99 }));
  await assertFails(updateDoc(mine, { paidBy: 'dave' }));
});

test('nothing about expenses changes once the trip has ended', async () => {
  for (const state of ['closing', 'closed']) {
    await env.withSecurityRulesDisabled((ctx) => updateDoc(doc(ctx.firestore(), 'trips/t1'), { state }));
    await assertFails(setDoc(doc(as('dave'), 'trips/t1/expenses/n1'), fresh('dave')));
    await assertFails(updateDoc(doc(as('alice'), 'trips/t1/expenses/e1'), { note: 'Late edit' }));
  }
});

test('members read custom categories; only the server writes them', async () => {
  await assertSucceeds(getDoc(doc(as('dave'), 'trips/t1/categories/c1')));
  await assertFails(getDoc(doc(as('carol'), 'trips/t1/categories/c1')));
  await assertFails(setDoc(doc(as('dave'), 'trips/t1/categories/c2'), { name: 'Mine', colorKey: 'green', iconKey: 'bag' }));
});
