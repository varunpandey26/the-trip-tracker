/*
 * Pure rules for trip codes, the join rate limit and input checks (docs/data-model.md, "Trip code").
 * No Firebase imports here, so they are unit-tested in test/rules.test.ts.
 */

/** Capital letters and digits without look-alikes (no O, 0, I, 1, L): 31 characters. */
export const CODE_ALPHABET = 'ABCDEFGHJKMNPQRSTUVWXYZ23456789';
export const CODE_LENGTH = 6;

/** A random code from [randomInt], which returns 0 ≤ n < max (crypto.randomInt in production). */
export function generateCode(randomInt: (max: number) => number): string {
  let code = '';
  for (let i = 0; i < CODE_LENGTH; i++) code += CODE_ALPHABET[randomInt(CODE_ALPHABET.length)];
  return code;
}

/** "abc-def " → "ABCDEF". Null if it cannot be a trip code. Case-insensitive; dash and spaces optional. */
export function normalizeCode(input: unknown): string | null {
  if (typeof input !== 'string') return null;
  const code = input.replace(/[\s-]/g, '').toUpperCase();
  if (code.length !== CODE_LENGTH) return null;
  for (const ch of code) if (!CODE_ALPHABET.includes(ch)) return null;
  return code;
}

/** "ABCDEF" → "ABC-DEF". */
export function formatCode(code: string): string {
  return `${code.slice(0, 3)}-${code.slice(3)}`;
}

/** At most this many failed join attempts per account in one window. */
export const MAX_FAILED_JOINS = 10;
export const JOIN_WINDOW_MS = 60 * 60 * 1000;

export interface JoinLimit {
  windowStart: number;
  failures: number;
}

export function isJoinBlocked(limit: JoinLimit | undefined, now: number): boolean {
  return limit !== undefined && now - limit.windowStart < JOIN_WINDOW_MS && limit.failures >= MAX_FAILED_JOINS;
}

export function recordFailedJoin(limit: JoinLimit | undefined, now: number): JoinLimit {
  if (limit === undefined || now - limit.windowStart >= JOIN_WINDOW_MS) return { windowStart: now, failures: 1 };
  return { windowStart: limit.windowStart, failures: limit.failures + 1 };
}

export const MAX_TRIP_NAME = 60;
export const MAX_NICKNAME = 30;
/** Budgets above this (₹1 trillion in paise) are typing mistakes. */
export const MAX_BUDGET_MINOR = 100_000_000_000_000;

export interface NewTrip {
  name: string;
  budgetMinor: number;
  currency: string;
}

/** Checks createTrip input. Returns the cleaned trip or a message for the user. */
export function checkNewTrip(data: unknown): NewTrip | string {
  const d = (data ?? {}) as Record<string, unknown>;
  const name = typeof d.name === 'string' ? d.name.trim().replace(/\s+/g, ' ') : '';
  if (name.length === 0) return 'Give the trip a name.';
  if (name.length > MAX_TRIP_NAME) return `Keep the trip name under ${MAX_TRIP_NAME} characters.`;
  const budget = d.budgetMinor;
  if (typeof budget !== 'number' || !Number.isSafeInteger(budget) || budget <= 0) return 'Enter an estimated budget.';
  if (budget > MAX_BUDGET_MINOR) return 'That budget is too large.';
  const currency = d.currency;
  if (typeof currency !== 'string' || !/^[A-Z]{3}$/.test(currency)) return 'Unknown currency.';
  return { name, budgetMinor: budget, currency };
}

/** Checks a nickname. Empty clears it. Returns the cleaned nickname or null if not allowed. */
export function checkNickname(input: unknown): string | null {
  if (typeof input !== 'string') return null;
  const nickname = input.trim().replace(/\s+/g, ' ');
  return nickname.length <= MAX_NICKNAME ? nickname : null;
}
