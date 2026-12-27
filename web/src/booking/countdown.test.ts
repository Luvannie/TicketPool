import { describe, expect, it } from 'vitest';
import { estimateSkewMs, formatClock, secondsLeft } from './countdown';

const NOW = Date.parse('2026-12-27T04:00:00Z');
const iso = (offsetMs: number) => new Date(NOW + offsetMs).toISOString();

describe('estimateSkewMs', () => {
  it('is the server time minus the client time at arrival', () => {
    expect(estimateSkewMs(NOW + 30_000, NOW)).toBe(30_000);
    expect(estimateSkewMs(NOW - 2000, NOW)).toBe(-2000);
  });

  it('is 0 when the server time is unknown', () => {
    expect(estimateSkewMs(null, NOW)).toBe(0);
  });
});

describe('secondsLeft', () => {
  it('uses the server clock: a server 30 s ahead turns 100 s into 70 s', () => {
    expect(secondsLeft(iso(100_000), NOW, 0)).toBe(100);
    expect(secondsLeft(iso(100_000), NOW, 30_000)).toBe(70);
  });

  it('rounds up, so the clock shows 0:00 only at expiry', () => {
    expect(secondsLeft(iso(1), NOW, 0)).toBe(1);
    expect(secondsLeft(iso(69_200), NOW, 0)).toBe(70);
  });

  it('is never negative and is 0 at expiry', () => {
    expect(secondsLeft(iso(0), NOW, 0)).toBe(0);
    expect(secondsLeft(iso(-5000), NOW, 0)).toBe(0);
    expect(secondsLeft(iso(10_000), NOW, 60_000)).toBe(0);
  });

  it('reads the microsecond instants the server sends', () => {
    expect(secondsLeft('2026-12-27T04:08:19.612345Z', Date.parse('2026-12-27T04:08:09.612Z'), 0)).toBe(10);
  });

  it('is 0 for a deadline that cannot be read', () => {
    expect(secondsLeft('garbage', NOW, 0)).toBe(0);
  });
});

describe('formatClock', () => {
  it.each([
    [61, '1:01'],
    [0, '0:00'],
    [9, '0:09'],
    [59, '0:59'],
    [60, '1:00'],
    [600, '10:00'],
    [-5, '0:00'],
  ])('formatClock(%d) is %s', (seconds, text) => {
    expect(formatClock(seconds)).toBe(text);
  });
});
