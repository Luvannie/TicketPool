import { describe, expect, it } from 'vitest';
import { backoffMs, pollDelayMs, pollIntervalMs } from './pollInterval';

describe('pollIntervalMs', () => {
  it('is 1000 until 60 s, 3000 until 600 s, then 10000', () => {
    expect(pollIntervalMs(0)).toBe(1000);
    expect(pollIntervalMs(59_999)).toBe(1000);
    expect(pollIntervalMs(60_000)).toBe(3000);
    expect(pollIntervalMs(599_999)).toBe(3000);
    expect(pollIntervalMs(600_000)).toBe(10_000);
    expect(pollIntervalMs(86_400_000)).toBe(10_000);
  });

  it('polls fast when the age is negative (a client clock behind the server) or unknown', () => {
    expect(pollIntervalMs(-5000)).toBe(1000);
    expect(pollIntervalMs(Number.NaN)).toBe(1000);
  });
});

describe('backoffMs', () => {
  it('doubles with every failure in a row from 1 s and stops at 10 s', () => {
    expect([0, 1, 2, 3, 4, 5, 50, 5000].map(backoffMs)).toEqual([1000, 2000, 4000, 8000, 10_000, 10_000, 10_000, 10_000]);
  });
});

describe('pollDelayMs', () => {
  it('is the slower of the age tier and the back-off, so a failing server is never asked faster than the tier', () => {
    expect(pollDelayMs(0, 0)).toBe(1000);
    expect(pollDelayMs(0, 2)).toBe(4000);
    expect(pollDelayMs(60_000, 0)).toBe(3000);
    expect(pollDelayMs(60_000, 1)).toBe(3000);
    expect(pollDelayMs(60_000, 2)).toBe(4000);
    expect(pollDelayMs(600_000, 4)).toBe(10_000);
    expect(pollDelayMs(600_000, 0)).toBe(10_000);
  });
});
