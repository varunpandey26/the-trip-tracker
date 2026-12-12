/* Phase 3 functions on the emulators: custom categories and the expense audit trigger. */
import { after, before, beforeEach, test } from 'node:test';
import assert from 'node:assert/strict';
import type { RulesTestEnvironment } from '@firebase/rules-unit-testing';
import { collection, doc, getDoc, getDocs, query, serverTimestamp, setDoc, updateDoc, where } from 'firebase/firestore';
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

/** Alice's trip with Dave in it. */
async function tripWithTwo() {
  const alice = await person('Alice');
  const dave = await person('Dave');
  const { tripId, code } = await alice.call<{ tripId: string; code: string }>('createTrip', {
    name: 'Goa',
    budgetMinor: 5_000_000,
    currency: 'INR',
  });
  await dave.call('joinTrip', { code });
  return { alice, dave, tripId };
}

test('any member adds a custom category; colours, icons and names are not reused', async () => {
  const { alice, dave, tripId } = await tripWithTwo();
  const { categoryId } = await dave.call<{ categoryId: string }>('addCategory', {
    tripId,
    name: 'Gifts',
    colorKey: 'cyan',
    iconKey: 'gift',
  });
  const saved = (await getDoc(doc(alice.db, `trips/${tripId}/categories/${categoryId}`))).data()!;
  assert.equal(saved.name, 'Gifts');
  assert.equal(saved.createdBy, dave.uid);

  for (const bad of [
    { name: 'Other gifts', colorKey: 'cyan', iconKey: 'bag' },
    { name: 'Shop', colorKey: 'green', iconKey: 'gift' },
    { name: 'gifts', colorKey: 'green', iconKey: 'bag' },
  ]) {
    assert.equal(await errorCode(alice.call('addCategory', { tripId, ...bad })), 'functions/invalid-argument');
  }
  const log = await getDocs(query(collection(alice.db, `trips/${tripId}/auditLog`), where('type', '==', 'category_added')));
  assert.equal(log.size, 1);
  assert.equal(log.docs[0]!.get('name'), 'Gifts');
});

test('outsiders cannot add categories', async () => {
  const { tripId } = await tripWithTwo();
  const carol = await person('Carol');
  const code = await errorCode(carol.call('addCategory', { tripId, name: 'Mine', colorKey: 'green', iconKey: 'bag' }));
  assert.equal(code, 'functions/permission-denied');
});

/** Waits for the trigger to write the audit entry of [type] for [expenseId]. */
async function auditEntry(client: Client, tripId: string, expenseId: string, type: string) {
  for (let i = 0; i < 60; i++) {
    const found = await getDocs(
      query(collection(client.db, `trips/${tripId}/auditLog`), where('expenseId', '==', expenseId), where('type', '==', type)),
    );
    if (!found.empty) return found.docs.map((d) => d.data());
    await new Promise((r) => setTimeout(r, 250));
  }
  throw new Error(`No ${type} entry for ${expenseId}`);
}

test('adding, editing and deleting an expense each leave one audit entry with old and new values', async () => {
  const { alice, dave, tripId } = await tripWithTwo();
  const ref = doc(dave.db, `trips/${tripId}/expenses/x1`);
  await setDoc(ref, {
    paidBy: dave.uid,
    amountMinor: 320000,
    categoryId: 'fuel',
    note: 'Diesel',
    participants: [dave.uid, alice.uid],
    sharesMinor: { [dave.uid]: 160000, [alice.uid]: 160000 },
    createdAt: serverTimestamp(),
    createdAtDevice: 1000,
    updatedAtDevice: null,
    location: null,
    locationNote: 'not captured',
    place: null,
    deleted: false,
    joinSeq: 2,
  });
  const [added] = await auditEntry(alice, tripId, 'x1', 'expense_added');
  assert.equal(added!.actorUid, dave.uid);
  assert.equal(added!.amountMinor, 320000);
  assert.equal(added!.deviceAt, 1000);

  await updateDoc(ref, { amountMinor: 300000, participants: [dave.uid], sharesMinor: { [dave.uid]: 300000 }, updatedAtDevice: 2000 });
  const [edited] = await auditEntry(alice, tripId, 'x1', 'expense_edited');
  assert.deepEqual(edited!.changes.amountMinor, { oldValue: 320000, newValue: 300000 });
  assert.deepEqual(edited!.changes.participants, { oldValue: [dave.uid, alice.uid], newValue: [dave.uid] });

  await updateDoc(ref, { deleted: true, updatedAtDevice: 3000 });
  const deleted = await auditEntry(alice, tripId, 'x1', 'expense_deleted');
  assert.equal(deleted.length, 1);
  assert.equal(deleted[0]!.amountMinor, 300000);
});
