/* Security rules: who may read what, and that phones write nothing but their own expenses (see expenses.test.ts). */
import { after, before, beforeEach, test } from 'node:test';
import { assertFails, assertSucceeds, type RulesTestEnvironment } from '@firebase/rules-unit-testing';
import { collectionGroup, deleteDoc, doc, getDoc, getDocs, query, setDoc, updateDoc, where } from 'firebase/firestore';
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
    await setDoc(doc(db, 'trips/t1'), { name: 'Goa', state: 'active', adminUid: 'alice', code: 'ABCDEF', joiningOpen: true, memberUids: ['alice'], joinOrder: ['alice', 'bob'] });
    await setDoc(doc(db, 'trips/t1/members/alice'), { uid: 'alice', role: 'admin', removedAt: null });
    await setDoc(doc(db, 'trips/t1/members/bob'), { uid: 'bob', role: 'member', removedAt: 123 });
    await setDoc(doc(db, 'trips/t1/auditLog/a1'), { type: 'trip_created', actorUid: 'alice' });
    await setDoc(doc(db, 'tripCodes/ABCDEF'), { tripId: 't1' });
    await setDoc(doc(db, 'joinLimits/carol'), { windowStart: 1, failures: 3 });
    await setDoc(doc(db, 'users/alice'), { nickname: 'Al' });
  });
});

const as = (uid: string) => env.authenticatedContext(uid).firestore();

test('a current member reads the trip, its members and its activity log', async () => {
  const db = as('alice');
  await assertSucceeds(getDoc(doc(db, 'trips/t1')));
  await assertSucceeds(getDocs(query(collectionGroup(db, 'members'), where('uid', '==', 'alice'))));
  await assertSucceeds(getDoc(doc(db, 'trips/t1/members/bob')));
  await assertSucceeds(getDoc(doc(db, 'trips/t1/auditLog/a1')));
});

test('outsiders and signed-out phones read nothing in the trip', async () => {
  for (const db of [as('carol'), env.unauthenticatedContext().firestore()]) {
    await assertFails(getDoc(doc(db, 'trips/t1')));
    await assertFails(getDoc(doc(db, 'trips/t1/members/alice')));
    await assertFails(getDoc(doc(db, 'trips/t1/auditLog/a1')));
  }
});

test('a removed member loses access to the live trip but still sees their own membership', async () => {
  const db = as('bob');
  await assertFails(getDoc(doc(db, 'trips/t1')));
  await assertFails(getDoc(doc(db, 'trips/t1/members/alice')));
  await assertSucceeds(getDoc(doc(db, 'trips/t1/members/bob')));
  await assertSucceeds(getDocs(query(collectionGroup(db, 'members'), where('uid', '==', 'bob'))));
});

test("nobody can list someone else's memberships", async () => {
  await assertFails(getDocs(query(collectionGroup(as('carol'), 'members'), where('uid', '==', 'alice'))));
  await assertFails(getDocs(collectionGroup(as('alice'), 'members')));
});

test('trip codes and join limits are server-only', async () => {
  const db = as('alice');
  await assertFails(getDoc(doc(db, 'tripCodes/ABCDEF')));
  await assertFails(getDoc(doc(db, 'joinLimits/carol')));
  await assertFails(getDoc(doc(as('carol'), 'joinLimits/carol')));
});

test('you read only your own profile', async () => {
  await assertSucceeds(getDoc(doc(as('alice'), 'users/alice')));
  await assertFails(getDoc(doc(as('carol'), 'users/alice')));
});

test('phones cannot write anything directly', async () => {
  const db = as('alice');
  await assertFails(updateDoc(doc(db, 'trips/t1'), { joiningOpen: false }));
  await assertFails(setDoc(doc(db, 'trips/t2'), { name: 'Mine', adminUid: 'alice' }));
  await assertFails(setDoc(doc(db, 'trips/t1/members/carol'), { uid: 'carol', removedAt: null }));
  await assertFails(updateDoc(doc(as('bob'), 'trips/t1/members/bob'), { removedAt: null }));
  await assertFails(deleteDoc(doc(db, 'trips/t1/auditLog/a1')));
  await assertFails(setDoc(doc(db, 'users/alice'), { nickname: 'x' }));
  await assertFails(setDoc(doc(db, 'tripCodes/ZZZZZZ'), { tripId: 't1' }));
  await assertFails(setDoc(doc(as('carol'), 'joinLimits/carol'), { windowStart: 0, failures: 0 }));
});
