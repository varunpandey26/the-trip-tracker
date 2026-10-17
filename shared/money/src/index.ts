// Money engine entry point. Implemented in Phase 1 (see docs/development-plan.md).
// All amounts are integers in minor units (paise/cents). Never floats.

export type MinorUnits = number;

export function isMinorUnits(value: unknown): value is MinorUnits {
  return typeof value === 'number' && Number.isSafeInteger(value);
}
