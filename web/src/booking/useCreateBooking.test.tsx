import { act, render, renderHook, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Link, Route, Routes } from 'react-router';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { ApiError } from '../api/client';
import type { BookingState, CreateBookingBody } from '../api/types';
import { bookingView, BOOKING_ID, CREATE_BODY, timed } from './fixtures';
import { idempotencyStore } from './idempotencyKeys';
import { problemText } from './text';
import { createSession, currentPath } from './testing';
import { useCreateBooking } from './useCreateBooking';

const create = vi.hoisted(() => vi.fn());
vi.mock('../api/booking', () => ({ bookingApi: { create, get: vi.fn(), cancel: vi.fn() } }));

const created = (state: BookingState = 'PENDING', id = BOOKING_ID) => timed(bookingView({ id, state }));
const network = () => new TypeError('Failed to fetch');
const http = (status: number) => new ApiError(status, null);

function answers(...replies: unknown[]) {
  let next = 0;
  create.mockImplementation(() => {
    const reply = replies[Math.min(next++, replies.length - 1)];
    return reply instanceof Error ? Promise.reject(reply) : Promise.resolve(reply);
  });
}

function mount() {
  const { session, Wrapper } = createSession();
  const hook = renderHook(() => useCreateBooking(), { wrapper: Wrapper });
  return { ...hook, session };
}

const keyOfCall = (n: number) => create.mock.calls[n][2] as string;
const bodyOfCall = (n: number) => create.mock.calls[n][1] as CreateBookingBody;
const submit = (hook: ReturnType<typeof mount>, body: CreateBookingBody = CREATE_BODY) =>
  act(async () => { await hook.result.current.submit(body); });
const retry = (hook: ReturnType<typeof mount>) => act(async () => { await hook.result.current.retry(); });

beforeEach(() => {
  create.mockReset();
  sessionStorage.clear();
});

describe('useCreateBooking submit', () => {
  it('two clicks in the same tick send one POST', async () => {
    answers(created());
    const hook = mount();

    await act(async () => {
      const first = hook.result.current.submit(CREATE_BODY);
      const second = hook.result.current.submit(CREATE_BODY);
      await Promise.all([first, second]);
    });

    expect(create).toHaveBeenCalledTimes(1);
  });

  it('sends the token, the body and a UUID key', async () => {
    answers(created());
    const hook = mount();

    await submit(hook);

    expect(create).toHaveBeenCalledWith('tok', CREATE_BODY, expect.stringMatching(/^[0-9a-f-]{36}$/));
  });

  it('a 202 navigates to /bookings/{id} and leaves the form idle', async () => {
    answers(created('PENDING', 'new-booking'));
    const hook = mount();

    await submit(hook);

    expect(currentPath()).toBe('/bookings/new-booking');
    expect(hook.result.current.state).toEqual({ status: 'idle' });
  });

  it('shows submitting while the request runs', async () => {
    let settle: (value: unknown) => void = () => {};
    create.mockImplementation(() => new Promise((resolve) => { settle = resolve; }));
    const hook = mount();

    let done: Promise<void> = Promise.resolve();
    await act(async () => { done = hook.result.current.submit(CREATE_BODY); });
    expect(hook.result.current.state).toEqual({ status: 'submitting' });

    await act(async () => { settle(created()); await done; });
    expect(hook.result.current.state).toEqual({ status: 'idle' });
  });

  it('the same seats and token reuse the key (a second click after the first request finished)', async () => {
    answers(created(), created());
    const hook = mount();

    await submit(hook);
    await submit(hook);

    expect(keyOfCall(1)).toBe(keyOfCall(0));
  });

  it('after the booking ended FAILED and was forgotten, the same seats and token send a new key', async () => {
    answers(created('PENDING', 'first'), created('PENDING', 'second'));
    const hook = mount();

    await submit(hook);
    idempotencyStore.forgetBooking('first');
    await submit(hook);

    expect(keyOfCall(1)).not.toBe(keyOfCall(0));
    expect(bodyOfCall(1)).toEqual(bodyOfCall(0));
  });

  it('different seats send a different key', async () => {
    answers(created(), created());
    const hook = mount();

    await submit(hook);
    await submit(hook, { ...CREATE_BODY, seats: ['C:4:14'] });

    expect(keyOfCall(1)).not.toBe(keyOfCall(0));
  });
});

describe('useCreateBooking failures', () => {
  it('after a network failure retry() sends the same Idempotency-Key and the same body', async () => {
    answers(network(), created());
    const hook = mount();
    const seats = ['C:4:13', 'C:4:14'];

    await submit(hook, { ...CREATE_BODY, seats });
    seats.push('C:4:99');
    expect(hook.result.current.state).toMatchObject({ status: 'failed', problem: { kind: 'network', keepKey: true } });
    await retry(hook);

    expect(create).toHaveBeenCalledTimes(2);
    expect(keyOfCall(1)).toBe(keyOfCall(0));
    expect(bodyOfCall(1)).toEqual({ ...CREATE_BODY, seats: ['C:4:13', 'C:4:14'] });
    expect(currentPath()).toBe('/bookings/' + BOOKING_ID);
  });

  it('retry() uses the token of the moment, not the one of the first request', async () => {
    answers(network(), created());
    const hook = mount();

    await submit(hook);
    hook.session.token = 'renewed';
    hook.rerender();
    await retry(hook);

    expect(create.mock.calls[0][0]).toBe('tok');
    expect(create.mock.calls[1][0]).toBe('renewed');
  });

  it.each([500, 502, 503, 504])('a %d keeps the key', async (status) => {
    answers(http(status), created());
    const hook = mount();

    await submit(hook);
    await retry(hook);

    expect(keyOfCall(1)).toBe(keyOfCall(0));
  });

  it.each([400, 415, 422, 429])('a %d rotates the key', async (status) => {
    answers(http(status), created());
    const hook = mount();

    await submit(hook);
    expect(hook.result.current.state).toMatchObject({ status: 'failed', problem: { keepKey: false } });
    await retry(hook);

    expect(keyOfCall(1)).not.toBe(keyOfCall(0));
    expect(bodyOfCall(1)).toEqual(bodyOfCall(0));
  });

  it('a failure carries its cause (the ApiError) and the problem text', async () => {
    const error = new ApiError(400, { code: 'INVALID_BOOKING_REQUEST' });
    answers(error);
    const hook = mount();

    await submit(hook);

    const { state } = hook.result.current;
    expect(state.status).toBe('failed');
    if (state.status === 'failed') {
      expect(state.cause).toBe(error);
      expect(state.problem.text).toBe(problemText.rejected);
    }
  });

  it('a 401 signs the session out and keeps the key', async () => {
    answers(http(401), created());
    const hook = mount();

    await submit(hook);
    await retry(hook);

    expect(hook.session.signOutLocally).toHaveBeenCalled();
    expect(keyOfCall(1)).toBe(keyOfCall(0));
  });

  it('a new submit after a failure replaces the frozen body', async () => {
    answers(network(), created());
    const hook = mount();

    await submit(hook);
    await submit(hook, { ...CREATE_BODY, seats: ['C:4:20'] });
    await retry(hook);

    expect(bodyOfCall(1).seats).toEqual(['C:4:20']);
  });

  it('retry() without a submit does nothing', async () => {
    const hook = mount();

    await retry(hook);

    expect(create).not.toHaveBeenCalled();
    expect(hook.result.current.state).toEqual({ status: 'idle' });
  });
});

describe('useCreateBooking replays', () => {
  it.each(['FAILED', 'EXPIRED', 'CANCELLED'] as const)(
    'a 202 that is already %s rotates the key and resends once',
    async (state) => {
      answers(created(state, 'dead'), created('PENDING', 'fresh'));
      const hook = mount();

      await submit(hook);

      expect(create).toHaveBeenCalledTimes(2);
      expect(keyOfCall(1)).not.toBe(keyOfCall(0));
      expect(bodyOfCall(1)).toEqual(bodyOfCall(0));
      expect(currentPath()).toBe('/bookings/fresh');
    },
  );

  it.each(['PENDING', 'PAYMENT_PENDING', 'CONFIRMING', 'REFUNDING', 'CONFIRMED'] as const)(
    'a replayed %s is shown, not bought again',
    async (state) => {
      answers(created(state, 'replayed'));
      const hook = mount();

      await submit(hook);

      expect(create).toHaveBeenCalledTimes(1);
      expect(currentPath()).toBe('/bookings/replayed');
    },
  );

  it('resends at most once: a second dead answer is shown', async () => {
    answers(created('FAILED', 'dead-1'), created('FAILED', 'dead-2'));
    const hook = mount();

    await submit(hook);

    expect(create).toHaveBeenCalledTimes(2);
    expect(currentPath()).toBe('/bookings/dead-2');
  });

  it('remembers which booking the new key made, so that booking can be forgotten', async () => {
    answers(created('FAILED', 'dead'), created('PENDING', 'fresh'), created('PENDING', 'again'));
    const hook = mount();

    await submit(hook);
    idempotencyStore.forgetBooking('fresh');
    await submit(hook);

    expect(keyOfCall(2)).not.toBe(keyOfCall(1));
  });

  it('lets a click through again after a failed resend', async () => {
    answers(created('FAILED', 'dead'), network(), created('PENDING', 'fresh'));
    const hook = mount();

    await submit(hook);
    expect(hook.result.current.state).toMatchObject({ status: 'failed', problem: { keepKey: true } });
    await retry(hook);

    expect(keyOfCall(2)).toBe(keyOfCall(1));
    expect(currentPath()).toBe('/bookings/fresh');
  });
});

describe('useCreateBooking pruningSuspended', () => {
  it('is false when idle, true while submitting, true after a failure that kept the key, false after one that rotated it', async () => {
    let settle: (value: unknown) => void = () => {};
    create.mockImplementationOnce(() => new Promise((resolve) => { settle = resolve; }));
    const hook = mount();
    expect(hook.result.current.pruningSuspended).toBe(false);

    let done: Promise<void> = Promise.resolve();
    await act(async () => { done = hook.result.current.submit(CREATE_BODY); });
    expect(hook.result.current.pruningSuspended).toBe(true);

    await act(async () => { settle(Promise.reject(network())); await done; });
    expect(hook.result.current.pruningSuspended).toBe(true);

    create.mockImplementationOnce(() => Promise.reject(http(400)));
    await retry(hook);
    expect(hook.result.current.state).toMatchObject({ status: 'failed' });
    expect(hook.result.current.pruningSuspended).toBe(false);

    create.mockImplementationOnce(() => Promise.resolve(created()));
    await retry(hook);
    expect(hook.result.current.pruningSuspended).toBe(false);
  });
});

describe('useCreateBooking reset', () => {
  it('forgets the failure and the frozen body', async () => {
    answers(network());
    const hook = mount();
    await submit(hook);
    expect(hook.result.current.pruningSuspended).toBe(true);

    act(() => hook.result.current.reset());
    await retry(hook);

    expect(hook.result.current.state).toEqual({ status: 'idle' });
    expect(hook.result.current.pruningSuspended).toBe(false);
    expect(create).toHaveBeenCalledTimes(1);
  });

  describe('while a request is running', () => {
    function pendingCreates() {
      const settle: Array<(value: unknown) => void> = [];
      create.mockImplementation(() => new Promise((resolve) => { settle.push(resolve); }));
      return settle;
    }
    const startSubmit = async (hook: ReturnType<typeof mount>, body: CreateBookingBody = CREATE_BODY) => {
      let done: Promise<void> = Promise.resolve();
      await act(async () => { done = hook.result.current.submit(body); });
      return { done };
    };

    it('returns to idle and lifts the pruning suspension', async () => {
      pendingCreates();
      const hook = mount();
      await startSubmit(hook);
      expect(hook.result.current.pruningSuspended).toBe(true);

      act(() => hook.result.current.reset());

      expect(hook.result.current.state).toEqual({ status: 'idle' });
      expect(hook.result.current.pruningSuspended).toBe(false);
    });

    it('a late 202 does not navigate, but the booking is still attached to the key', async () => {
      const settle = pendingCreates();
      const hook = mount();
      const { done } = await startSubmit(hook);
      act(() => hook.result.current.reset());

      await act(async () => { settle[0](created('PENDING', 'late')); await done; });

      expect(currentPath()).toBe('/');
      const key = idempotencyStore.keyFor(CREATE_BODY);
      idempotencyStore.forgetBooking('late');
      expect(idempotencyStore.keyFor(CREATE_BODY)).not.toBe(key);
    });

    it('a late failure leaves the state idle and the pruning free', async () => {
      const settle = pendingCreates();
      const hook = mount();
      const { done } = await startSubmit(hook);
      act(() => hook.result.current.reset());

      await act(async () => { settle[0](Promise.reject(network())); await done; });

      expect(hook.result.current.state).toEqual({ status: 'idle' });
      expect(hook.result.current.pruningSuspended).toBe(false);
    });

    it('a late dead 202 sends no second POST', async () => {
      const settle = pendingCreates();
      const hook = mount();
      const { done } = await startSubmit(hook);
      act(() => hook.result.current.reset());

      await act(async () => { settle[0](created('FAILED', 'dead')); await done; });

      expect(create).toHaveBeenCalledTimes(1);
      expect(currentPath()).toBe('/');
    });

    it('a new submit goes out, and the old request settling does not release the guard of the new one', async () => {
      const settle = pendingCreates();
      const hook = mount();
      const other: CreateBookingBody = { ...CREATE_BODY, seats: ['C:4:20'] };
      const { done: first } = await startSubmit(hook);
      act(() => hook.result.current.reset());
      const { done: second } = await startSubmit(hook, other);
      expect(create).toHaveBeenCalledTimes(2);

      await act(async () => { settle[0](created('PENDING', 'old')); await first; });
      await act(async () => { await hook.result.current.submit(other); });
      expect(create).toHaveBeenCalledTimes(2);
      expect(currentPath()).toBe('/');

      await act(async () => { settle[1](created('PENDING', 'new')); await second; });
      expect(currentPath()).toBe('/bookings/new');
    });
  });
});

describe('useCreateBooking after the page is left', () => {
  it('does not navigate away from where the user went, but still remembers the booking', async () => {
    let settle: (value: unknown) => void = () => {};
    create.mockImplementation(() => new Promise((resolve) => { settle = resolve; }));
    const { Wrapper } = createSession();
    let hook: ReturnType<typeof useCreateBooking> | undefined;
    function Host() {
      hook = useCreateBooking();
      return <Link to="/elsewhere">away</Link>;
    }
    render(
      <Wrapper>
        <Routes>
          <Route path="/" element={<Host />} />
          <Route path="/elsewhere" element={<p>elsewhere</p>} />
          <Route path="/bookings/:id" element={<p>booking page</p>} />
        </Routes>
      </Wrapper>,
    );
    let done: Promise<void> = Promise.resolve();
    await act(async () => { done = hook?.submit(CREATE_BODY) ?? Promise.resolve(); });
    await userEvent.click(screen.getByText('away'));

    await act(async () => { settle(created('PENDING', 'late')); await done; });

    expect(currentPath()).toBe('/elsewhere');
    expect(screen.queryByText('booking page')).not.toBeInTheDocument();
    const key = idempotencyStore.keyFor(CREATE_BODY);
    idempotencyStore.forgetBooking('late');
    expect(idempotencyStore.keyFor(CREATE_BODY)).not.toBe(key);
  });
});
