/* Phase 4 security rules: late joiners, removed members, settlement taps, notes, summary, receipts. */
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

/*
 * Join order: alice, bob (removed), dave, erin. An old expense e1 was made when only alice and
 * bob had joined (joinSeq 2), so dave and erin can never be put on it.
 */
beforeEach(async () => {
  await env.clearFirestore();
  await env.clearStorage();
  await env.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await setDoc(doc(db, 'trips/t1'), {
      name: 'Goa',
      state: 'active',
      adminUid: 'alice',
      memberUids: ['alice', 'dave', 'erin'],
      joinOrder: ['alice', 'bob', 'dave', 'erin'],
    });
    await setDoc(doc(db, 'trips/t1/expenses/e1'), expense('alice', ['alice', 'bob'], 2, { createdAt: new Date(1) }));
    await setDoc(doc(db, 'trips/t1/settlements/s1'), claim('dave', 'alice'));
    await setDoc(doc(db, 'trips/t1/notes/n1'), { type: 'force_settled', fromUid: 'dave', toUid: 'alice', amountMinor: 100 });
    await setDoc(doc(db, 'trips/t1/summary/current'), { totalMinor: 100 });
    await ctx.storage().ref('trips/t1/receipts/e1/r.jpg').put(new Uint8Array([1, 2, 3]), { contentType: 'image/jpeg' });
  });
});

const as = (uid: string) => env.authenticatedContext(uid).firestore();

function expense(paidBy: string, participants: string[], joinSeq: number, extra: Record<string, unknown> = {}) {
  return {
    paidBy,
    amountMinor: 1000 * participants.length,
    categoryId: 'food',
    note: '',
    participants,
    sharesMinor: Object.fromEntries(participants.map((p) => [p, 1000])),
    createdAt: serverTimestamp(),
    createdAtDevice: 1,
    updatedAtDevice: null,
    location: null,
    locationNote: 'not captured',
    place: null,
    deleted: false,
    joinSeq,
    ...extra,
  };
}

function claim(fromUid: string, toUid: string, extra: Record<string, unknown> = {}) {
  return {
    fromUid,
    toUid,
    amountMinor: 50000,
    status: 'claimed',
    createdAt: serverTimestamp(),
    createdAtDevice: 1,
    decidedAt: null,
    decidedBy: null,
    onBehalfOf: null,
    ...extra,
  };
}

test('a new expense may include only current members who had joined', async () => {
  const db = as('dave');
  await assertSucceeds(setDoc(doc(db, 'trips/t1/expenses/a'), expense('dave', ['dave', 'alice', 'erin'], 4)));
  // bob was removed: he can't be put on new expenses.
  await assertFails(setDoc(doc(db, 'trips/t1/expenses/b'), expense('dave', ['dave', 'bob'], 4)));
  // A phone that hasn't seen erin join yet sends a smaller joinSeq; erin can't be on it.
  await assertSucceeds(setDoc(doc(db, 'trips/t1/expenses/c'), expense('dave', ['dave', 'alice'], 3)));
  await assertFails(setDoc(doc(db, 'trips/t1/expenses/d'), expense('dave', ['dave', 'erin'], 3)));
  // joinSeq can't claim more people than have ever joined, or be missing.
  await assertFails(setDoc(doc(db, 'trips/t1/expenses/e'), expense('dave', ['dave'], 5)));
  const { joinSeq: _j, ...noSeq } = expense('dave', ['dave'], 4);
  await assertFails(setDoc(doc(db, 'trips/t1/expenses/f'), noSeq));
});

test('shares must name exactly the participants, each once', async () => {
  const db = as('dave');
  await assertFails(setDoc(doc(db, 'trips/t1/expenses/a'), expense('dave', ['dave', 'dave'], 4)));
  await assertFails(setDoc(doc(db, 'trips/t1/expenses/b'), expense('dave', ['dave', 'alice'], 4, { sharesMinor: { dave: 2000 } })));
});

test('a late joiner cannot be added to an older expense on edit; removed members can stay on it', async () => {
  const mine = doc(as('alice'), 'trips/t1/expenses/e1');
  await assertFails(updateDoc(mine, { participants: ['alice', 'bob', 'dave'], sharesMinor: { alice: 1, bob: 1, dave: 1 } }));
  // Changing the note keeps bob on it even though he was removed.
  await assertSucceeds(updateDoc(mine, { note: 'Lunch', updatedAtDevice: 2 }));
  // Taking someone off is fine.
  await assertSucceeds(updateDoc(mine, { participants: ['alice'], sharesMinor: { alice: 2000 }, updatedAtDevice: 3 }));
  // ...but bob can't be put back, since he is no longer a member.
  await assertFails(updateDoc(mine, { participants: ['alice', 'bob'], sharesMinor: { alice: 1000, bob: 1000 }, updatedAtDevice: 4 }));
  await assertFails(updateDoc(mine, { joinSeq: 4 }));
});

test('the debtor taps "I\'ve paid"; nobody claims for someone else', async () => {
  await assertSucceeds(setDoc(doc(as('erin'), 'trips/t1/settlements/a'), claim('erin', 'alice')));
  // Paying back a removed member is allowed: they are still in the join order.
  await assertSucceeds(setDoc(doc(as('erin'), 'trips/t1/settlements/b'), claim('erin', 'bob')));
  await assertFails(setDoc(doc(as('erin'), 'trips/t1/settlements/c'), claim('dave', 'alice')));
  await assertFails(setDoc(doc(as('erin'), 'trips/t1/settlements/d'), claim('erin', 'erin')));
  await assertFails(setDoc(doc(as('erin'), 'trips/t1/settlements/e'), claim('erin', 'carol')));
  await assertFails(setDoc(doc(as('erin'), 'trips/t1/settlements/f'), claim('erin', 'alice', { status: 'confirmed' })));
  await assertFails(setDoc(doc(as('erin'), 'trips/t1/settlements/g'), claim('erin', 'alice', { amountMinor: 0 })));
  await assertFails(setDoc(doc(as('erin'), 'trips/t1/settlements/h'), claim('erin', 'alice', { status: 'force_settled' })));
  await assertFails(setDoc(doc(as('bob'), 'trips/t1/settlements/i'), claim('bob', 'alice')));
});

test('only the person owed taps "Received" or "Not received"', async () => {
  const decide = (uid: string, status: string) =>
    updateDoc(doc(as(uid), 'trips/t1/settlements/s1'), { status, decidedBy: uid, decidedAt: serverTimestamp() });
  await assertFails(decide('dave', 'confirmed'));
  await assertFails(decide('erin', 'confirmed'));
  await assertFails(decide('alice', 'force_settled'));
  await assertFails(updateDoc(doc(as('alice'), 'trips/t1/settlements/s1'), { amountMinor: 1, status: 'confirmed', decidedBy: 'alice', decidedAt: serverTimestamp() }));
  await assertSucceeds(decide('alice', 'rejected'));
  // After "Not received", the debtor may try again.
  await assertFails(decide('alice', 'confirmed'));
  await assertSucceeds(updateDoc(doc(as('dave'), 'trips/t1/settlements/s1'), { status: 'claimed', decidedBy: null, decidedAt: null }));
  await assertSucceeds(decide('alice', 'confirmed'));
  // A confirmed settlement never changes again, and none is ever deleted.
  await assertFails(decide('alice', 'rejected'));
  await assertFails(deleteDoc(doc(as('alice'), 'trips/t1/settlements/s1')));
});

test('settlement taps still work while closing, but not once closed', async () => {
  await env.withSecurityRulesDisabled((ctx) => updateDoc(doc(ctx.firestore(), 'trips/t1'), { state: 'closing' }));
  await assertSucceeds(setDoc(doc(as('erin'), 'trips/t1/settlements/a'), claim('erin', 'alice')));
  await env.withSecurityRulesDisabled((ctx) => updateDoc(doc(ctx.firestore(), 'trips/t1'), { state: 'closed' }));
  await assertFails(setDoc(doc(as('erin'), 'trips/t1/settlements/b'), claim('erin', 'alice')));
  await assertFails(updateDoc(doc(as('alice'), 'trips/t1/settlements/s1'), { status: 'confirmed', decidedBy: 'alice', decidedAt: serverTimestamp() }));
});

test('members read notes and the summary; only the server writes them', async () => {
  await assertSucceeds(getDoc(doc(as('erin'), 'trips/t1/notes/n1')));
  await assertSucceeds(getDoc(doc(as('erin'), 'trips/t1/summary/current')));
  await assertFails(getDoc(doc(as('bob'), 'trips/t1/notes/n1')));
  await assertFails(getDoc(doc(as('carol'), 'trips/t1/summary/current')));
  await assertFails(setDoc(doc(as('alice'), 'trips/t1/notes/n2'), { type: 'x' }));
  await assertFails(setDoc(doc(as('alice'), 'trips/t1/summary/current'), { totalMinor: 0 }));
  await assertFails(setDoc(doc(as('alice'), 'trips/t1/summary/current/events/x'), { at: 1 }));
});

test('receipt photos: members look, only the payer uploads the file the expense names', async () => {
  await env.withSecurityRulesDisabled(async (ctx) => {
    await setDoc(doc(ctx.firestore(), 'trips/t1/expenses/e2'), expense('dave', ['dave'], 3, { createdAt: new Date(2), receipt: 'receipt.jpg' }));
    await setDoc(doc(ctx.firestore(), 'trips/t1/expenses/e3'), expense('dave', ['dave'], 3, { createdAt: new Date(3) }));
  });
  const storage = (uid: string) => env.authenticatedContext(uid).storage();
  const jpg = { contentType: 'image/jpeg' };
  const small = new Uint8Array(300 * 1024);
  const upload = (uid: string, path: string, data: Uint8Array, meta: { contentType: string }) =>
    storage(uid).ref(path).put(data, meta).then(() => undefined);
  const setState = (state: string) =>
    env.withSecurityRulesDisabled((ctx) => updateDoc(doc(ctx.firestore(), 'trips/t1'), { state }));

  await assertSucceeds(storage('erin').ref('trips/t1/receipts/e1/r.jpg').getMetadata());
  await assertFails(storage('bob').ref('trips/t1/receipts/e1/r.jpg').getMetadata());
  await assertFails(storage('carol').ref('trips/t1/receipts/e1/r.jpg').getMetadata());

  await assertSucceeds(upload('dave', 'trips/t1/receipts/e2/receipt.jpg', small, jpg));
  await assertFails(upload('dave', 'trips/t1/receipts/e2/other.jpg', small, jpg));
  await assertFails(upload('dave', 'trips/t1/receipts/e3/receipt.jpg', small, jpg));
  await assertFails(upload('erin', 'trips/t1/receipts/e2/receipt.jpg', small, jpg));
  await assertFails(upload('dave', 'trips/t1/receipts/e2/receipt.jpg', small, { contentType: 'application/pdf' }));
  await assertFails(upload('dave', 'trips/t1/receipts/e2/receipt.jpg', new Uint8Array(1100 * 1024), jpg));
  await assertFails(upload('dave', 'elsewhere/x.jpg', small, jpg));

  // A late upload for an expense that got in is still accepted while closing, not once closed.
  await setState('closing');
  await assertSucceeds(upload('dave', 'trips/t1/receipts/e2/receipt.jpg', small, jpg));
  await setState('closed');
  await assertFails(upload('dave', 'trips/t1/receipts/e2/receipt.jpg', small, jpg));
});
