import { act, renderHook } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { ApiError } from '../api/client';
import type { BookingView } from '../api/types';
import { BOOKING_ID, bookingView, CREATED_AT, timed } from './fixtures';
import { createSession } from './testing';
import { useBookingFeed } from './useBookingFeed';

const get = vi.hoisted(() => vi.fn());
vi.mock('../api/booking', () => ({ bookingApi: { get, create: vi.fn(), cancel: vi.fn() } }));

const CREATED_MS = Date.parse(CREATED_AT);
const pending = bookingView({ state: 'PENDING' });
const paying = bookingView({ state: 'PAYMENT_PENDING' });
const confirmed = bookingView({ state: 'CONFIRMED' });

function answers(...replies: unknown[]) {
  let next = 0;
  get.mockImplementation(() => {
    const chosen = replies[Math.min(next++, replies.length - 1)];
    const reply = typeof chosen === 'function' ? (chosen as () => unknown)() : chosen;
    return reply instanceof Error ? Promise.reject(reply) : Promise.resolve(reply);
  });
}

const view = (booking: BookingView, serverTimeMs: number | null = null) => timed(booking, serverTimeMs, Date.now());

function mount(id = BOOKING_ID) {
  const { session, Wrapper } = createSession();
  const hook = renderHook(({ id: current }) => useBookingFeed(current), { wrapper: Wrapper, initialProps: { id } });
  return { ...hook, session };
}

const tick = (ms: number) => act(async () => { await vi.advanceTimersByTimeAsync(ms); });
const flush = () => act(async () => {});

beforeEach(() => {
  get.mockReset();
  vi.useFakeTimers({ now: CREATED_MS + 1000 });
});
afterEach(() => vi.useRealTimers());

describe('useBookingFeed polling', () => {
  it('polls every second and stops after CONFIRMED (no further fetch)', async () => {
    answers(view(pending), view(paying), view(confirmed));
    const { result } = mount();
    await flush();
    expect(result.current.booking?.state).toBe('PENDING');

    await tick(1000);
    expect(result.current.booking?.state).toBe('PAYMENT_PENDING');
    await tick(1000);
    expect(result.current.booking?.state).toBe('CONFIRMED');
    await tick(120_000);

    expect(get).toHaveBeenCalledTimes(3);
    expect(get).toHaveBeenLastCalledWith('tok', BOOKING_ID, expect.any(AbortSignal));
  });

  it.each(['FAILED', 'EXPIRED', 'CANCELLED'] as const)('stops after %s too', async (state) => {
    answers(view(bookingView({ state })));
    mount();
    await flush();

    await tick(120_000);

    expect(get).toHaveBeenCalledTimes(1);
  });

  it('keeps polling while REFUNDING and CONFIRMING', async () => {
    answers(view(bookingView({ state: 'CONFIRMING' })), view(bookingView({ state: 'REFUNDING', outcome: 'CANCELLED' })));
    mount();
    await flush();

    await tick(2000);

    expect(get).toHaveBeenCalledTimes(3);
  });

  it('does not fetch twice when it opens a booking that is old and already terminal', async () => {
    vi.setSystemTime(CREATED_MS + 5 * 60_000);
    answers(view(confirmed));
    mount();
    await flush();

    await tick(120_000);

    expect(get).toHaveBeenCalledTimes(1);
  });

  it('keeps the last booking when a poll fails', async () => {
    answers(view(pending), new TypeError('Failed to fetch'));
    const { result } = mount();
    await flush();

    await tick(1000);

    expect(result.current.booking?.state).toBe('PENDING');
    expect(result.current.error).toBeInstanceOf(TypeError);
  });

  it('a 404 stops polling and reports the error', async () => {
    answers(new ApiError(404, { code: 'BOOKING_NOT_FOUND' }));
    const { result } = mount();
    await flush();

    await tick(120_000);

    expect(get).toHaveBeenCalledTimes(1);
    expect(result.current.booking).toBeUndefined();
    expect(result.current.error).toMatchObject({ status: 404 });
  });

  it('keeps polling after a 5xx', async () => {
    answers(new ApiError(503, null), view(pending));
    const { result } = mount();
    await flush();

    await tick(1000);

    expect(get).toHaveBeenCalledTimes(2);
    expect(result.current.booking?.state).toBe('PENDING');
    expect(result.current.error).toBeUndefined();
  });

  it('a 401 drops the session', async () => {
    answers(new ApiError(401, null));
    const { session } = mount();
    await flush();

    expect(session.signOutLocally).toHaveBeenCalled();
  });

  it('a new id resets the data and loads the new booking at once', async () => {
    const other = bookingView({ id: 'other-id', state: 'PAYMENT_PENDING' });
    get.mockImplementation((_token: string, id: string) =>
      id === BOOKING_ID ? Promise.resolve(view(pending)) : new Promise(() => {}),
    );
    const { result, rerender } = mount();
    await flush();
    expect(result.current.booking?.id).toBe(BOOKING_ID);

    rerender({ id: other.id });

    expect(result.current.booking).toBeUndefined();
    expect(get).toHaveBeenLastCalledWith('tok', 'other-id', expect.any(AbortSignal));
  });

  it('refresh() loads again, also after the feed has stopped', async () => {
    answers(view(confirmed));
    const { result } = mount();
    await flush();
    await tick(10_000);
    expect(get).toHaveBeenCalledTimes(1);

    await act(async () => { result.current.refresh(); });

    expect(get).toHaveBeenCalledTimes(2);
  });
});

describe('useBookingFeed polling speed', () => {
  it('polls every 3 s once the booking is a minute old', async () => {
    vi.setSystemTime(CREATED_MS + 61_000);
    answers(view(pending));
    mount();
    await flush();

    await tick(2999);
    expect(get).toHaveBeenCalledTimes(1);
    await tick(1);

    expect(get).toHaveBeenCalledTimes(2);
  });

  it('polls every 10 s once the booking is ten minutes old', async () => {
    vi.setSystemTime(CREATED_MS + 11 * 60_000);
    answers(view(pending));
    mount();
    await flush();

    await tick(9999);
    expect(get).toHaveBeenCalledTimes(1);
    await tick(1);

    expect(get).toHaveBeenCalledTimes(2);
  });

  it('measures the age on the server clock: a client 60 s behind makes a 30 s old booking 90 s old', async () => {
    vi.setSystemTime(CREATED_MS + 30_000);
    answers(view(pending, CREATED_MS + 90_000));
    mount();
    await flush();

    await tick(2999);
    expect(get).toHaveBeenCalledTimes(1);
    await tick(1);

    expect(get).toHaveBeenCalledTimes(2);
  });

  it('goes back to every second for a different, new booking', async () => {
    vi.setSystemTime(CREATED_MS + 5 * 60_000);
    const fresh = bookingView({ id: 'fresh', createdAt: new Date(CREATED_MS + 5 * 60_000).toISOString() });
    get.mockImplementation((_token: string, id: string) => Promise.resolve(view(id === BOOKING_ID ? pending : fresh)));
    const { rerender } = mount();
    await flush();
    rerender({ id: 'fresh' });
    await flush();
    get.mockClear();

    await tick(1000);

    expect(get).toHaveBeenCalledTimes(1);
  });
});

describe('useBookingFeed skew', () => {
  it('is 0 before the first answer and when the server time is unknown', async () => {
    answers(view(pending, null));
    const { result } = mount();
    expect(result.current.skewMs).toBe(0);

    await flush();

    expect(result.current.skewMs).toBe(0);
  });

  it('follows the Date header of the latest response', async () => {
    answers(
      () => view(pending, Date.now() + 30_000),
      () => view(paying, Date.now() - 4000),
    );
    const { result } = mount();
    await flush();
    expect(result.current.skewMs).toBe(30_000);

    await tick(1000);

    expect(result.current.skewMs).toBe(-4000);
  });
});

describe('useBookingFeed errors', () => {
  const http = (status: number) => new ApiError(status, null);

  function recordCalls(reply: (n: number) => unknown) {
    const at: number[] = [];
    get.mockImplementation(() => {
      at.push(Date.now());
      const value = reply(at.length);
      return value instanceof Error ? Promise.reject(value) : Promise.resolve(value);
    });
    return at;
  }
  const gaps = (at: number[]) => at.slice(1).map((time, i) => time - at[i]);

  it.each([400, 401, 403, 406, 413])('a %d is permanent: one GET and then no more for two minutes', async (status) => {
    answers(http(status));
    const { result } = mount();
    await flush();

    await tick(120_000);

    expect(get).toHaveBeenCalledTimes(1);
    expect(result.current.error).toMatchObject({ status });
  });

  it.each([408, 429, 500, 502, 503, 504])('a %d keeps polling, 1, 2, 4 and 8 s apart and then every 10 s', async (status) => {
    const at = recordCalls(() => http(status));
    mount();
    await flush();

    await tick(40_000);

    expect(gaps(at)).toEqual([1000, 2000, 4000, 8000, 10_000, 10_000]);
  });

  it('a network error backs off the same way', async () => {
    const at = recordCalls(() => new TypeError('Failed to fetch'));
    mount();
    await flush();

    await tick(40_000);

    expect(gaps(at)).toEqual([1000, 2000, 4000, 8000, 10_000, 10_000]);
  });

  it('a success resets the back-off at once', async () => {
    const at = recordCalls((n) => (n <= 3 || n > 4 ? http(503) : view(pending)));
    mount();
    await flush();

    await tick(12_000);

    expect(gaps(at).slice(0, 5)).toEqual([1000, 2000, 4000, 1000, 1000]);
  });

  it('chooses the tier from the age of the booking when the next poll is scheduled, not from the last answer', async () => {
    vi.setSystemTime(CREATED_MS + 59_000);
    const at = recordCalls((n) => (n === 2 ? http(500) : view(pending)));
    mount();
    await flush();

    await tick(4000);

    expect(gaps(at)).toEqual([1000, 3000]);
  });

  it('keeps asking every 3 s once the booking is a minute old while the server fails now and then', async () => {
    vi.setSystemTime(CREATED_MS + 61_000);
    const at = recordCalls((n) => (n % 2 === 0 ? http(500) : view(pending)));
    mount();
    await flush();

    await tick(20_000);

    expect(gaps(at).slice(0, 5)).toEqual([3000, 3000, 3000, 3000, 3000]);
  });
});
