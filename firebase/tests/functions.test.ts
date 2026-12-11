/* Cloud Functions end to end on the emulators: create, join, nickname, joining on/off. */
import { after, before, beforeEach, test } from 'node:test';
import assert from 'node:assert/strict';
import type { RulesTestEnvironment } from '@firebase/rules-unit-testing';
import { collection, collectionGroup, doc, getDoc, getDocs, query, setDoc, updateDoc, where } from 'firebase/firestore';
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

interface Created {
  tripId: string;
  code: string;
}

const goa = { name: 'Goa trip', budgetMinor: 5_000_000, currency: 'INR' };

test('creating a trip makes the caller its admin and gives a code', async () => {
  const alice = await person('Alice');
  const { tripId, code } = await alice.call<Created>('createTrip', goa);
  assert.match(code, /^[ABCDEFGHJKMNPQRSTUVWXYZ2-9]{6}$/);

  const trip = (await getDoc(doc(alice.db, `trips/${tripId}`))).data()!;
  assert.equal(trip.name, 'Goa trip');
  assert.equal(trip.estimatedBudgetMinor, 5_000_000);
  assert.equal(trip.currency, 'INR');
  assert.equal(trip.state, 'active');
  assert.equal(trip.adminUid, alice.uid);
  assert.equal(trip.code, code);
  assert.equal(trip.joiningOpen, true);
  assert.equal(trip.memberCount, 1);

  const me = (await getDoc(doc(alice.db, `trips/${tripId}/members/${alice.uid}`))).data()!;
  assert.equal(me.role, 'admin');
  assert.equal(me.displayName, 'Alice');
  assert.equal(me.removedAt, null);
  assert.ok(me.joinedAt);

  const log = await getDocs(collection(alice.db, `trips/${tripId}/auditLog`));
  assert.deepEqual(log.docs.map((d) => d.get('type')), ['trip_created']);
});

test('bad trip details are refused', async () => {
  const alice = await person('Alice');
  assert.equal(await errorCode(alice.call('createTrip', { ...goa, name: '  ' })), 'functions/invalid-argument');
  assert.equal(await errorCode(alice.call('createTrip', { ...goa, budgetMinor: 0 })), 'functions/invalid-argument');
  assert.equal(await errorCode(alice.call('createTrip', { ...goa, budgetMinor: 12.5 })), 'functions/invalid-argument');
});

test('a second person joins with the code typed in lowercase without the dash', async () => {
  const alice = await person('Alice');
  const bob = await person('Bob');
  const { tripId, code } = await alice.call<Created>('createTrip', goa);

  assert.deepEqual(await bob.call('joinTrip', { code: code.toLowerCase() }), { tripId, alreadyMember: false });
  assert.deepEqual(await bob.call('joinTrip', { code: `${code.slice(0, 3)}-${code.slice(3)}` }), { tripId, alreadyMember: true });

  // Both phones now see the same member list.
  for (const phone of [alice, bob]) {
    const members = await getDocs(collection(phone.db, `trips/${tripId}/members`));
    assert.deepEqual(members.docs.map((d) => d.get('displayName')).sort(), ['Alice', 'Bob']);
  }
  const trip = (await getDoc(doc(bob.db, `trips/${tripId}`))).data()!;
  assert.equal(trip.memberCount, 2);
  const mine = await getDocs(query(collectionGroup(bob.db, 'members'), where('uid', '==', bob.uid)));
  assert.deepEqual(mine.docs.map((d) => d.ref.parent.parent!.id), [tripId]);
});

test('wrong codes count, and the tenth one locks joining for the hour', async () => {
  const alice = await person('Alice');
  const mallory = await person('Mallory');
  const { code } = await alice.call<Created>('createTrip', goa);

  assert.equal(await errorCode(mallory.call('joinTrip', { code: 'nope' })), 'functions/not-found');
  for (let i = 0; i < 9; i++) {
    assert.equal(await errorCode(mallory.call('joinTrip', { code: 'ZZZZZZ' })), 'functions/not-found');
  }
  assert.equal(await errorCode(mallory.call('joinTrip', { code })), 'functions/resource-exhausted');
});

test('a removed member cannot rejoin with the code', async () => {
  const alice = await person('Alice');
  const bob = await person('Bob');
  const { tripId, code } = await alice.call<Created>('createTrip', goa);
  await bob.call('joinTrip', { code });
  await env.withSecurityRulesDisabled(async (ctx) => {
    await updateDoc(doc(ctx.firestore(), `trips/${tripId}/members/${bob.uid}`), { removedAt: Date.now() });
  });
  assert.equal(await errorCode(bob.call('joinTrip', { code })), 'functions/permission-denied');
});

test('the admin can turn joining off; nobody else can', async () => {
  const alice = await person('Alice');
  const bob = await person('Bob');
  const carol = await person('Carol');
  const { tripId, code } = await alice.call<Created>('createTrip', goa);
  await bob.call('joinTrip', { code });

  assert.equal(await errorCode(bob.call('setJoining', { tripId, open: false })), 'functions/permission-denied');
  await alice.call('setJoining', { tripId, open: false });
  assert.equal(await errorCode(carol.call('joinTrip', { code })), 'functions/failed-precondition');
  await alice.call('setJoining', { tripId, open: true });
  assert.equal((await carol.call<{ alreadyMember: boolean }>('joinTrip', { code })).alreadyMember, false);

  const log = await getDocs(collection(alice.db, `trips/${tripId}/auditLog`));
  const types = log.docs.map((d) => d.get('type'));
  assert.equal(types.filter((t) => t === 'joining_closed').length, 1);
  assert.equal(types.filter((t) => t === 'joining_opened').length, 1);
});

test('one nickname for all trips: set once, copied to every live membership and logged', async () => {
  const alice = await person('Alice');
  const bob = await person('Bob');
  const t1 = await alice.call<Created>('createTrip', goa);
  const t2 = await bob.call<Created>('createTrip', { ...goa, name: 'Manali' });
  await alice.call('joinTrip', { code: t2.code });

  await alice.call('setNickname', { nickname: '  Al  ' });
  assert.equal((await getDoc(doc(alice.db, `users/${alice.uid}`))).get('nickname'), 'Al');
  for (const tripId of [t1.tripId, t2.tripId]) {
    assert.equal((await getDoc(doc(alice.db, `trips/${tripId}/members/${alice.uid}`))).get('nickname'), 'Al');
    const log = await getDocs(collection(alice.db, `trips/${tripId}/auditLog`));
    const entry = log.docs.find((d) => d.get('type') === 'nickname_changed');
    assert.ok(entry);
    assert.equal(entry.get('oldValue'), '');
    assert.equal(entry.get('newValue'), 'Al');
  }
  // A trip joined later starts with the nickname.
  const t3 = await bob.call<Created>('createTrip', { ...goa, name: 'Ooty' });
  await alice.call('joinTrip', { code: t3.code });
  assert.equal((await getDoc(doc(alice.db, `trips/${t3.tripId}/members/${alice.uid}`))).get('nickname'), 'Al');

  assert.equal(await errorCode(alice.call('setNickname', { nickname: 'x'.repeat(31) })), 'functions/invalid-argument');
});

test('signed-out callers are refused', async () => {
  const alice = await person('Alice');
  await env.withSecurityRulesDisabled(async (ctx) => {
    await setDoc(doc(ctx.firestore(), 'tripCodes/ABCDEF'), { tripId: 'x' });
  });
  // A fresh app instance that never signed in.
  const { initializeApp, deleteApp } = await import('firebase/app');
  const { getFunctions, connectFunctionsEmulator, httpsCallable } = await import('firebase/functions');
  const app = initializeApp({ projectId: 'demo-trip-tracker', apiKey: 'demo-key', appId: 'demo' }, 'anon');
  const fns = getFunctions(app, 'asia-south1');
  connectFunctionsEmulator(fns, '127.0.0.1', 5001);
  assert.equal(await errorCode(httpsCallable(fns, 'joinTrip')({ code: 'ABCDEF' })), 'functions/unauthenticated');
  await deleteApp(app);
  assert.ok(alice.uid);
});
