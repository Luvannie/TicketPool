// @vitest-environment node
import { describe, expect, it } from 'vitest';
import { afterStream, mayOpenStream, reconnectDelayMs, STABLE_STREAM_MS, TOKEN_MIN_LIFE_MS } from './reconnect';

describe('reconnectDelayMs', () => {
  it('doublesFromOneSecondAndStopsAtThirty', () => {
    const delays = [0, 1, 2, 3, 4, 5, 6].map((attempt) => reconnectDelayMs(attempt, () => 0));

    expect(delays).toEqual([1000, 2000, 4000, 8000, 16_000, 30_000, 30_000]);
  });

  it('addsAtMostTwentyPercentOfJitter', () => {
    expect([0, 1, 2, 3, 4, 5, 6].map((attempt) => reconnectDelayMs(attempt, () => 1))).toEqual([
      1200, 2400, 4800, 9600, 19_200, 36_000, 36_000,
    ]);
    expect(reconnectDelayMs(2, () => 0.5)).toBe(4400);
  });

  it('isNeverBelowOneSecondNorAboveTheCapPlusJitterWhateverTheInput', () => {
    const attempts = [-5, -1, 0, 0.5, 1, 7, 50, 1024, 100_000, Number.NaN, Number.POSITIVE_INFINITY];
    const randoms = [-3, 0, 0.3, 1, 7, Number.NaN];
    for (const attempt of attempts) {
      for (const random of randoms) {
        const delay = reconnectDelayMs(attempt, () => random);
        expect(delay).toBeGreaterThanOrEqual(1000);
        expect(delay).toBeLessThanOrEqual(36_000);
      }
    }
  });
});

describe('afterStream', () => {
  const zero = () => 0;

  it('waitsOneTwoFourEightSixteenThirtyThirtySecondsAfterStreamsThatKeepDropping', () => {
    const delays: number[] = [];
    let attempt = 0;
    for (let i = 0; i < 7; i++) {
      const step = afterStream(attempt, 1000, zero);
      delays.push(step.delayMs);
      attempt = step.attempt;
    }

    expect(delays).toEqual([1000, 2000, 4000, 8000, 16_000, 30_000, 30_000]);
  });

  it('startsOverFromOneSecondAfterAStreamThatStayedUpLongEnough', () => {
    expect(afterStream(5, STABLE_STREAM_MS - 1, zero)).toEqual({ delayMs: 30_000, attempt: 6 });
    expect(afterStream(5, STABLE_STREAM_MS, zero)).toEqual({ delayMs: 1000, attempt: 0 });
    expect(afterStream(9, 300_000, zero)).toEqual({ delayMs: 1000, attempt: 0 });
    expect(afterStream(0, 0, () => 1)).toEqual({ delayMs: 1200, attempt: 1 });
  });

  /**
   * The server frees the slot of a client that left only about two heartbeats later (measured 21.5 s with a 15 s heartbeat,
   * and the per-user cap is 10): a client that connects, reaches ready and drops again must not come back every second.
   */
  it('aStreamThatKeepsDroppingNeverHoldsMoreServerSlotsThanThePerUserCap', () => {
    const CAP = 10;
    const SLOT_HELD_AFTER_DROP_MS = 30_000;
    const HOUR_MS = 3_600_000;
    type Step = (attempt: number, livedMs: number, random: () => number) => { delayMs: number; attempt: number };

    function mostSlotsHeld(step: Step, livedMs: number, random: () => number): number {
      const freeAt: number[] = [];
      let most = 0;
      let attempt = 0;
      for (let opened = 0; opened < HOUR_MS; ) {
        const dropped = opened + livedMs;
        freeAt.push(dropped + SLOT_HELD_AFTER_DROP_MS);
        most = Math.max(most, freeAt.filter((t) => t > opened).length);
        const next = step(attempt, livedMs, random);
        attempt = next.attempt;
        opened = dropped + next.delayMs;
      }
      return most;
    }
    const resetOnEveryReady: Step = (_attempt, _livedMs, random) => ({ delayMs: reconnectDelayMs(0, random), attempt: 0 });

    for (const livedMs of [200, 2000, 10_000, 29_000]) {
      for (const random of [() => 0, () => 1]) {
        expect(mostSlotsHeld(afterStream, livedMs, random)).toBeLessThan(CAP);
      }
    }
    expect(mostSlotsHeld(resetOnEveryReady, 2000, () => 0)).toBeGreaterThanOrEqual(CAP);
  });
});

describe('mayOpenStream', () => {
  const NOW = 1_800_000_000_000;
  const at = (offsetMs: number) => (NOW + offsetMs) / 1000;

  it('opensOnlyWithATokenThatIsStillAheadOfItsExpiry', () => {
    expect(mayOpenStream({ value: 't1', expiresAtSeconds: at(TOKEN_MIN_LIFE_MS + 1) }, NOW)).toBe(true);
    expect(mayOpenStream({ value: 't1', expiresAtSeconds: at(TOKEN_MIN_LIFE_MS) }, NOW)).toBe(false);
    expect(mayOpenStream({ value: 't1', expiresAtSeconds: at(0) }, NOW)).toBe(false);
    expect(mayOpenStream({ value: 't1', expiresAtSeconds: at(-30_000) }, NOW)).toBe(false);
  });

  it('readsExpiresAtAsSecondsNotMilliseconds', () => {
    expect(mayOpenStream({ value: 't1', expiresAtSeconds: NOW + 300_000 }, NOW)).toBe(true);
    expect(mayOpenStream({ value: 't1', expiresAtSeconds: NOW / 1000 + 300 }, NOW)).toBe(true);
    expect(mayOpenStream({ value: 't1', expiresAtSeconds: NOW / 1000 - 300 }, NOW)).toBe(false);
  });

  it('doesNotOpenWithoutAnExpiryOrAToken', () => {
    expect(mayOpenStream({ value: 't1', expiresAtSeconds: undefined }, NOW)).toBe(false);
    expect(mayOpenStream({ value: 't1', expiresAtSeconds: Number.NaN }, NOW)).toBe(false);
    expect(mayOpenStream({ value: '', expiresAtSeconds: at(60_000) }, NOW)).toBe(false);
  });

  it('doesNotOpenAgainWithTheTokenTheServerJustEndedEvenIfTheLocalClockStillCallsItValid', () => {
    const lagging = { value: 'old', expiresAtSeconds: at(120_000) };

    expect(mayOpenStream(lagging, NOW, null)).toBe(true);
    expect(mayOpenStream(lagging, NOW, 'old')).toBe(false);
    expect(mayOpenStream({ value: 'renewed', expiresAtSeconds: at(300_000) }, NOW, 'old')).toBe(true);
  });
});
