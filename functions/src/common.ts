/*
 * Shared setup and helpers for the Cloud Functions: the Firestore handle, the signed-in caller,
 * audit entries, and loading a trip into the money engine's shapes.
 */
import { initializeApp } from 'firebase-admin/app';
import { FieldValue, getFirestore, Timestamp, type DocumentReference, type DocumentSnapshot, type Transaction } from 'firebase-admin/firestore';
import { setGlobalOptions } from 'firebase-functions/v2';
import { HttpsError, type CallableRequest } from 'firebase-functions/v2/https';
import type { Expense, Member, RemovalMode, Settlement, SettlementStatus } from './money.js';

// Next to Firestore (asia-south1) for fast calls from India.
setGlobalOptions({ region: 'asia-south1', maxInstances: 10 });
initializeApp();
export const db = getFirestore();

export interface Caller {
  uid: string;
  displayName: string;
  email: string;
  photoUrl: string | null;
}

export function caller(request: CallableRequest): Caller {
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

export function audit(tx: Transaction, tripRef: DocumentReference, actorUid: string, type: string, data: object = {}) {
  tx.create(tripRef.collection('auditLog').doc(), { type, actorUid, at: FieldValue.serverTimestamp(), ...data });
}

/** A note for the closed-trip section of the dashboard (docs/trip-lifecycle.md, docs/settlements.md). */
export function note(tx: Transaction, tripRef: DocumentReference, type: string, data: object) {
  tx.create(tripRef.collection('notes').doc(), { type, at: FieldValue.serverTimestamp(), ...data });
}

/** Reads the request's tripId and other string fields; throws invalid-argument when missing. */
export function args<K extends string>(request: CallableRequest, ...keys: K[]): Record<K, string> {
  const data = (request.data ?? {}) as Record<string, unknown>;
  const out = {} as Record<K, string>;
  for (const k of keys) {
    const v = data[k];
    if (typeof v !== 'string' || v.length === 0 || v.length > 128) throw new HttpsError('invalid-argument', 'Bad request.');
    out[k] = v;
  }
  return out;
}

export const millis = (v: unknown): number => (v instanceof Timestamp ? v.toMillis() : typeof v === 'number' ? v : 0);

export function toMember(d: DocumentSnapshot): Member {
  const removedAt = d.get('removedAt');
  return {
    uid: d.id,
    joinedAt: millis(d.get('joinedAt')),
    removal: removedAt == null ? null : { at: millis(removedAt), mode: (d.get('removalMode') as RemovalMode | undefined) ?? 'pay_back_through_settlements' },
  };
}

export function toExpense(d: DocumentSnapshot): Expense {
  return {
    id: d.id,
    paidBy: d.get('paidBy'),
    amount: d.get('amountMinor'),
    participants: d.get('participants') ?? [],
    createdAt: millis(d.get('createdAt')),
    deleted: d.get('deleted') === true,
  };
}

export function toSettlement(d: DocumentSnapshot): Settlement {
  return { id: d.id, from: d.get('fromUid'), to: d.get('toUid'), amount: d.get('amountMinor'), status: d.get('status') as SettlementStatus };
}

export interface LoadedTrip {
  trip: DocumentSnapshot;
  members: Member[];
  memberDocs: Map<string, DocumentSnapshot>;
  expenses: Expense[];
  settlements: Settlement[];
  settlementDocs: DocumentSnapshot[];
}

/** Reads the whole trip inside a transaction (admin actions are rare, so the reads are fine). */
export async function loadTrip(tx: Transaction, tripRef: DocumentReference): Promise<LoadedTrip> {
  const [trip, members, expenses, settlements] = await Promise.all([
    tx.get(tripRef),
    tx.get(tripRef.collection('members')),
    tx.get(tripRef.collection('expenses')),
    tx.get(tripRef.collection('settlements')),
  ]);
  if (!trip.exists) throw new HttpsError('not-found', "That trip doesn't exist.");
  return {
    trip,
    members: members.docs.map(toMember),
    memberDocs: new Map(members.docs.map((d) => [d.id, d])),
    expenses: expenses.docs.map(toExpense),
    settlements: settlements.docs.map(toSettlement),
    settlementDocs: settlements.docs,
  };
}

/** Throws unless the caller is the trip's admin and still a member. */
export function requireAdmin(trip: DocumentSnapshot, uid: string) {
  const current = (trip.get('memberUids') as string[] | undefined) ?? [];
  if (trip.get('adminUid') !== uid || !current.includes(uid)) throw new HttpsError('permission-denied', 'Only the admin can do that.');
}

export function requireState(trip: DocumentSnapshot, ...states: string[]) {
  const state = trip.get('state') as string;
  if (states.includes(state)) return;
  throw new HttpsError('failed-precondition', state === 'active' ? 'End the trip first.' : state === 'closing' ? 'This trip has ended.' : 'This trip is closed.');
}
