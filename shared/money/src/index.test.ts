import { describe, expect, it } from 'vitest';
import { isMinorUnits } from './index';

describe('isMinorUnits', () => {
  it('accepts safe integers', () => {
    expect(isMinorUnits(0)).toBe(true);
    expect(isMinorUnits(10000)).toBe(true);
    expect(isMinorUnits(-250)).toBe(true);
  });

  it('rejects floats and non-numbers', () => {
    expect(isMinorUnits(10.5)).toBe(false);
    expect(isMinorUnits(NaN)).toBe(false);
    expect(isMinorUnits('100')).toBe(false);
    expect(isMinorUnits(Number.MAX_SAFE_INTEGER + 2)).toBe(false);
  });
});
