import { test } from 'node:test';
import assert from 'node:assert/strict';
import {
  CODE_ALPHABET,
  JOIN_WINDOW_MS,
  MAX_FAILED_JOINS,
  checkNewTrip,
  checkNickname,
  formatCode,
  generateCode,
  isJoinBlocked,
  normalizeCode,
  recordFailedJoin,
  type JoinLimit,
} from '../src/rules.js';

test('alphabet has 31 characters and no look-alikes', () => {
  assert.equal(CODE_ALPHABET.length, 31);
  assert.equal(new Set(CODE_ALPHABET).size, 31);
  for (const ch of 'O0I1L') assert.ok(!CODE_ALPHABET.includes(ch), ch);
});

test('generated codes are 6 characters from the alphabet', () => {
  let n = 0;
  const code = generateCode((max) => n++ % max);
  assert.equal(code, 'ABCDEF');
  const last = generateCode((max) => max - 1);
  assert.equal(last, '999999');
});

test('typed codes are case-insensitive with an optional dash', () => {
  assert.equal(normalizeCode('abc-def'), 'ABCDEF');
  assert.equal(normalizeCode(' ABC DEF '), 'ABCDEF');
  assert.equal(normalizeCode('k7m2p9'), 'K7M2P9');
  assert.equal(normalizeCode('ABCDE'), null);
  assert.equal(normalizeCode('ABCDEFG'), null);
  assert.equal(normalizeCode('ABCDE0'), null); // zero is not in the alphabet
  assert.equal(normalizeCode('ABCDEO'), null);
  assert.equal(normalizeCode(123456), null);
  assert.equal(normalizeCode(undefined), null);
});

test('codes display as XXX-XXX', () => {
  assert.equal(formatCode('ABCDEF'), 'ABC-DEF');
});

test('ten failed joins in an hour block the account until the hour is over', () => {
  let limit: JoinLimit | undefined;
  const start = 1_000_000;
  for (let i = 0; i < MAX_FAILED_JOINS; i++) {
    assert.equal(isJoinBlocked(limit, start + i), false);
    limit = recordFailedJoin(limit, start + i);
  }
  assert.equal(limit?.failures, MAX_FAILED_JOINS);
  assert.equal(isJoinBlocked(limit, start + 60_000), true);
  assert.equal(isJoinBlocked(limit, start + JOIN_WINDOW_MS - 1), true);
  assert.equal(isJoinBlocked(limit, start + JOIN_WINDOW_MS), false);
  assert.deepEqual(recordFailedJoin(limit, start + JOIN_WINDOW_MS), { windowStart: start + JOIN_WINDOW_MS, failures: 1 });
});

test('new trip input is cleaned and checked', () => {
  assert.deepEqual(checkNewTrip({ name: '  Goa   trip ', budgetMinor: 5_000_000, currency: 'INR' }), {
    name: 'Goa trip',
    budgetMinor: 5_000_000,
    currency: 'INR',
  });
  assert.equal(typeof checkNewTrip({ name: ' ', budgetMinor: 1, currency: 'INR' }), 'string');
  assert.equal(typeof checkNewTrip({ name: 'x'.repeat(61), budgetMinor: 1, currency: 'INR' }), 'string');
  assert.equal(typeof checkNewTrip({ name: 'Goa', budgetMinor: 0, currency: 'INR' }), 'string');
  assert.equal(typeof checkNewTrip({ name: 'Goa', budgetMinor: 10.5, currency: 'INR' }), 'string');
  assert.equal(typeof checkNewTrip({ name: 'Goa', budgetMinor: '100', currency: 'INR' }), 'string');
  assert.equal(typeof checkNewTrip({ name: 'Goa', budgetMinor: 100, currency: 'inr' }), 'string');
  assert.equal(typeof checkNewTrip(null), 'string');
});

test('nicknames are trimmed, may be cleared, and have a length limit', () => {
  assert.equal(checkNickname('  Ro  '), 'Ro');
  assert.equal(checkNickname(''), '');
  assert.equal(checkNickname('x'.repeat(30)), 'x'.repeat(30));
  assert.equal(checkNickname('x'.repeat(31)), null);
  assert.equal(checkNickname(5), null);
});
