/*
 * The money engine, TypeScript copy (docs/money-math.md, docs/budget-and-alerts.md). Mirrors
 * app/src/main/java/com/thetriptracker/app/domain/money so the server and every phone agree to
 * the paisa. Both pass the shared cases in testdata/money. No Firebase imports here.
 *
 * Amounts are whole minor units held in JS numbers; they stay far below 2^53. Anything that
 * multiplies amounts (percentages) is done in BigInt so it can never lose precision.
 */

export type RemovalMode = 'split_between_others' | 'pay_back_through_settlements' | 'settled_outside';
export type SettlementStatus = 'claimed' | 'confirmed' | 'rejected' | 'force_settled';

export interface Member {
  uid: string;
  joinedAt: number;
  removal?: { at: number; mode: RemovalMode } | null;
}

export interface Expense {
  id: string;
  paidBy: string;
  amount: number;
  participants: string[];
  createdAt: number;
  deleted?: boolean;
}

export interface Settlement {
  id: string;
  from: string;
  to: string;
  amount: number;
  status: SettlementStatus;
}

export interface MemberBalance {
  paid: number;
  fairShare: number;
  sent: number;
  received: number;
  net: number;
}

export interface SettlementLine {
  from: string;
  to: string;
  amount: number;
}

/** Join order everywhere in the money math: earlier joiner first, then the lower uid. */
export function byJoinOrder(a: Member, b: Member): number {
  if (a.joinedAt !== b.joinedAt) return a.joinedAt < b.joinedAt ? -1 : 1;
  return a.uid < b.uid ? -1 : a.uid > b.uid ? 1 : 0;
}

const countsInBalances = (s: SettlementStatus) => s === 'confirmed' || s === 'force_settled';

/** FNV-1a, 32-bit, over UTF-8 bytes. */
export function fnv1a32(text: string): number {
  let h = 0x811c9dc5;
  for (const b of new TextEncoder().encode(text)) {
    h ^= b;
    h = Math.imul(h, 0x01000193) >>> 0;
  }
  return h >>> 0;
}

/**
 * Equal split with deterministic rounding (docs/money-math.md §2): everyone gets amount / n;
 * the leftover units go one each to consecutive participants in join order, starting at
 * fnv1a32(expenseId) % n and wrapping round. Returns shares keyed by uid, in join order.
 */
export function equalSplit(expenseId: string, amount: number, participants: Member[]): Map<string, number> {
  if (!Number.isSafeInteger(amount) || amount <= 0) throw new Error('Amount must be more than zero');
  if (participants.length === 0) throw new Error('An expense needs at least one participant');
  if (new Set(participants.map((p) => p.uid)).size !== participants.length) throw new Error('A participant is listed twice');

  const ordered = [...participants].sort(byJoinOrder);
  const n = ordered.length;
  const base = Math.floor(amount / n);
  const remainder = amount % n;
  const start = fnv1a32(expenseId) % n;
  const shares = new Map<string, number>();
  for (const m of ordered) shares.set(m.uid, base);
  for (let i = 0; i < remainder; i++) {
    const uid = ordered[(start + i) % n].uid;
    shares.set(uid, shares.get(uid)! + 1);
  }
  return shares;
}

/** Paid, fair share, settlements and net per member (removed ones included), in join order. */
export function balances(members: Member[], expenses: Expense[], settlements: Settlement[]): Map<string, MemberBalance> {
  const byUid = new Map(members.map((m) => [m.uid, m]));
  if (byUid.size !== members.length) throw new Error('A member is listed twice');
  const member = (uid: string) => {
    const m = byUid.get(uid);
    if (m === undefined) throw new Error(`Unknown member ${uid}`);
    return m;
  };
  const add = (map: Map<string, number>, uid: string, v: number) => map.set(uid, (map.get(uid) ?? 0) + v);
  const paid = new Map<string, number>();
  const fair = new Map<string, number>();
  const sent = new Map<string, number>();
  const received = new Map<string, number>();

  for (const e of expenses) {
    if (e.deleted) continue;
    member(e.paidBy);
    add(paid, e.paidBy, e.amount);
    const all = e.participants.map(member);
    // A member removed with "split between others" drops out; if nobody is left it stays on them.
    const remaining = all.filter((m) => m.removal?.mode !== 'split_between_others');
    for (const [uid, share] of equalSplit(e.id, e.amount, remaining.length > 0 ? remaining : all)) add(fair, uid, share);
  }
  for (const s of settlements) {
    if (!countsInBalances(s.status)) continue;
    member(s.from);
    member(s.to);
    add(sent, s.from, s.amount);
    add(received, s.to, s.amount);
  }

  const result = new Map<string, MemberBalance>();
  for (const m of [...members].sort(byJoinOrder)) {
    const b = { paid: paid.get(m.uid) ?? 0, fairShare: fair.get(m.uid) ?? 0, sent: sent.get(m.uid) ?? 0, received: received.get(m.uid) ?? 0 };
    result.set(m.uid, { ...b, net: b.paid - b.fairShare + b.sent - b.received });
  }
  return result;
}

/**
 * Who pays whom (docs/money-math.md §4): the person who owes most pays the person owed most, for
 * the smaller amount, until every balance is zero. Ties go to the earlier joiner, then the lower uid.
 */
export function whoPaysWhom(members: Member[], bal: Map<string, MemberBalance>): SettlementLine[] {
  const byUid = new Map(members.map((m) => [m.uid, m]));
  type Open = { member: Member; amount: number };
  const open: Open[] = [];
  for (const [uid, b] of bal) {
    if (b.net === 0) continue;
    const m = byUid.get(uid);
    if (m === undefined) throw new Error(`Unknown member ${uid}`);
    open.push({ member: m, amount: b.net });
  }
  const creditors = open.filter((o) => o.amount > 0);
  const debtors = open.filter((o) => o.amount < 0).map((o) => ({ member: o.member, amount: -o.amount }));
  const mostFirst = (a: Open, b: Open) => (a.amount !== b.amount ? b.amount - a.amount : byJoinOrder(a.member, b.member));
  const lines: SettlementLine[] = [];
  while (debtors.length > 0 && creditors.length > 0) {
    debtors.sort(mostFirst);
    creditors.sort(mostFirst);
    const debtor = debtors[0];
    const creditor = creditors[0];
    const amount = Math.min(debtor.amount, creditor.amount);
    lines.push({ from: debtor.member.uid, to: creditor.member.uid, amount });
    debtor.amount -= amount;
    creditor.amount -= amount;
    if (debtor.amount === 0) debtors.shift();
    if (creditor.amount === 0) creditors.shift();
  }
  if (debtors.length > 0 || creditors.length > 0) throw new Error('Net balances do not sum to zero');
  return lines;
}

/** The lines that close [uid]'s balance ("Already settled, remove!"). */
export function linesFor(uid: string, members: Member[], bal: Map<string, MemberBalance>): SettlementLine[] {
  return whoPaysWhom(members, bal).filter((l) => l.from === uid || l.to === uid);
}

/** The trip can close only when every balance is zero and no "I've paid" claim is still waiting. */
export function canClose(bal: Map<string, MemberBalance>, settlements: Settlement[]): boolean {
  for (const b of bal.values()) if (b.net !== 0) return false;
  return !settlements.some((s) => s.status === 'claimed');
}

export type ExpenseProblem =
  | 'non_positive_amount'
  | 'no_participants'
  | 'duplicate_participant'
  | 'payer_not_member'
  | 'participant_not_member'
  | 'participant_joined_later'
  | 'member_removed';

/** The first problem with an expense against the trip's members, or null if it can be saved. */
export function checkExpense(e: Expense, members: Member[]): ExpenseProblem | null {
  const byUid = new Map(members.map((m) => [m.uid, m]));
  const removedBy = (m: Member) => m.removal != null && m.removal.at <= e.createdAt;
  if (!(e.amount > 0)) return 'non_positive_amount';
  if (e.participants.length === 0) return 'no_participants';
  if (new Set(e.participants).size !== e.participants.length) return 'duplicate_participant';
  const payer = byUid.get(e.paidBy);
  if (payer === undefined) return 'payer_not_member';
  if (removedBy(payer)) return 'member_removed';
  for (const uid of e.participants) {
    const m = byUid.get(uid);
    if (m === undefined) return 'participant_not_member';
    if (removedBy(m)) return 'member_removed';
    if (m.joinedAt > e.createdAt) return 'participant_joined_later';
  }
  return null;
}

/* Budget (docs/budget-and-alerts.md). The budget is only an estimate: nothing here blocks anything. */

export const THRESHOLDS = [80, 100] as const;

export interface BudgetSummary {
  /** Budget ÷ current members, rounded down; 0 with no budget. */
  share: number;
  /** Everything paid (removed members included) ÷ budget, whole percent; null with no budget. */
  groupPercent: number | null;
  /** Paid ÷ share per current member, whole percent rounded down; null with no budget. */
  personPercent: Map<string, number | null>;
}

const current = (members: Member[]) => members.filter((m) => m.removal == null).sort(byJoinOrder);
const sum = (paid: Record<string, number>) => Object.values(paid).reduce((a, b) => a + b, 0);
const percent = (paid: number, n: number, budget: number) => Number((BigInt(paid) * BigInt(n) * 100n) / BigInt(budget));
const reached = (paid: number, n: number, budget: number, t: number) => BigInt(paid) * BigInt(n) * 100n >= BigInt(budget) * BigInt(t);

export function budgetSummary(budget: number, members: Member[], paid: Record<string, number>): BudgetSummary {
  const now = current(members);
  const n = now.length;
  const has = budget > 0;
  return {
    share: has && n > 0 ? Math.floor(budget / n) : 0,
    groupPercent: has ? percent(sum(paid), 1, budget) : null,
    personPercent: new Map(now.map((m) => [m.uid, has ? percent(paid[m.uid] ?? 0, n, budget) : null])),
  };
}

/** Alert key: `group:80` or `person:<uid>:100`. */
export function alertKey(uid: string | null, threshold: number): string {
  return uid === null ? `group:${threshold}` : `person:${uid}:${threshold}`;
}

/** Every threshold reached and not yet fired: group 80, 100, then each current member in join order. */
export function dueAlerts(budget: number, members: Member[], paid: Record<string, number>, alreadyFired: Iterable<string>): string[] {
  if (budget <= 0) return [];
  const fired = new Set(alreadyFired);
  const now = current(members);
  const due: string[] = [];
  for (const t of THRESHOLDS) if (reached(sum(paid), 1, budget, t)) due.push(alertKey(null, t));
  for (const m of now) for (const t of THRESHOLDS) if (reached(paid[m.uid] ?? 0, now.length, budget, t)) due.push(alertKey(m.uid, t));
  return due.filter((k) => !fired.has(k));
}
