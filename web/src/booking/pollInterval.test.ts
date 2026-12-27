import { describe, expect, it } from 'vitest';
import { pollIntervalMs } from './pollInterval';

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
