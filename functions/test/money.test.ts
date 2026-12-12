/* Runs every shared case in testdata/money against the TypeScript money engine. */
import { strict as assert } from 'node:assert';
import { readFileSync } from 'node:fs';
import { join } from 'node:path';
import { test } from 'node:test';
import {
  balances,
  budgetSummary,
  canClose,
  checkExpense,
  dueAlerts,
  equalSplit,
  fnv1a32,
  linesFor,
  whoPaysWhom,
  type Expense,
  type Member,
  type Settlement,
} from '../src/money.js';

// npm test runs from functions/, so the shared cases are one level up.
const load = (name: string) => JSON.parse(readFileSync(join(process.cwd(), '..', 'testdata', 'money', name), 'utf8'));

interface Trip {
  name: string;
  members: Member[];
  expenses: Expense[];
  settlements: Settlement[];
}

test('hash.json: FNV-1a 32-bit', () => {
  for (const c of load('hash.json').cases) assert.equal(fnv1a32(c.text), c.fnv1a32, c.text);
});

test('splits.json: equal split and rejected inputs', () => {
  const data = load('splits.json');
  for (const c of data.cases) assert.deepEqual(Object.fromEntries(equalSplit(c.expenseId, c.amount, c.participants)), c.expected, c.name);
  for (const c of data.rejected) assert.throws(() => equalSplit(c.expenseId, c.amount, c.participants), Error, c.name);
});

test('scenarios.json: balances, who pays whom, closing', () => {
  const data = load('scenarios.json');
  for (const c of data.cases as (Trip & { expected: { balances: object; lines: object; canClose: boolean } })[]) {
    const bal = balances(c.members, c.expenses, c.settlements);
    assert.deepEqual(Object.fromEntries(bal), c.expected.balances, c.name);
    assert.deepEqual(whoPaysWhom(c.members, bal), c.expected.lines, c.name);
    assert.equal(canClose(bal, c.settlements), c.expected.canClose, c.name);
  }
  for (const c of data.invalidExpenses) assert.equal(checkExpense(c.expense, c.members), c.problem, c.name);
});

test('settle-outside.json: the lines that close one member', () => {
  for (const c of load('settle-outside.json').cases) {
    const bal = balances(c.members, c.expenses, c.settlements);
    assert.deepEqual(linesFor(c.uid, c.members, bal), c.expectedLines, c.name);
  }
});

test('budget.json: share, percentages and due alerts', () => {
  const data = load('budget.json');
  for (const c of data.percentages) {
    const s = budgetSummary(c.budget, c.members, c.paid);
    assert.deepEqual({ share: s.share, groupPercent: s.groupPercent, personPercent: Object.fromEntries(s.personPercent) }, c.expected, c.name);
  }
  for (const c of data.alerts) assert.deepEqual(dueAlerts(c.budget, c.members, c.paid, c.alreadyFired), c.expectedDue, c.name);
});
