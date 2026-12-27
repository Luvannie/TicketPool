import { act, render, renderHook, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { Link, Route, Routes } from 'react-router';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { ApiError } from '../api/client';
import type { BookingState, CreateBookingBody } from '../api/types';
import { bookingView, BOOKING_ID, CREATE_BODY, EVENT_ID, timed } from './fixtures';
import { idempotencyStore } from './idempotencyKeys';
import { problemText } from './text';
import { createSession, currentPath } from './testing';
import { useCreateBooking } from './useCreateBooking';

const create = vi.hoisted(() => vi.fn());
vi.mock('../api/booking', () => ({ bookingApi: { create, get: vi.fn(), cancel: vi.fn() } }));

const TWO_SEATS: CreateBookingBody = { ...CREATE_BODY, seats: ['C:4:13', 'C:4:14'] };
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

function mount(eventId = EVENT_ID) {
  const { session, Wrapper } = createSession();
  const hook = renderHook(() => useCreateBooking(eventId), { wrapper: Wrapper });
  return { ...hook, session };
}

const keyOfCall = (n: number) => create.mock.calls[n][2] as string;
const bodyOfCall = (n: number) => create.mock.calls[n][1] as CreateBookingBody;
const submit = (hook: ReturnType<typeof mount>, body: CreateBookingBody = CREATE_BODY) =>
  act(async () => { await hook.result.current.submit(body); });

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
    expect(hook.result.current.unresolved).toBeNull();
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

describe('useCreateBooking when the outcome is unknown', () => {
  it('submit() with another draft resends the frozen request: same key, same body, one booking', async () => {
    answers(network(), created('PENDING', 'the-one'));
    const hook = mount();

    await submit(hook, TWO_SEATS);
    await submit(hook, { eventId: EVENT_ID, seats: ['C:4:20'], paymentToken: 'test_declined' });

    expect(create).toHaveBeenCalledTimes(2);
    expect(bodyOfCall(1)).toEqual(TWO_SEATS);
    expect(keyOfCall(1)).toBe(keyOfCall(0));
    expect(currentPath()).toBe('/bookings/the-one');
  });

  it('resends a copy: later changes to the seats the caller passed do not reach the request', async () => {
    answers(network(), created());
    const hook = mount();
    const seats = ['C:4:13', 'C:4:14'];

    await submit(hook, { ...CREATE_BODY, seats });
    seats.push('C:4:99');
    await submit(hook, CREATE_BODY);

    expect(bodyOfCall(1)).toEqual(TWO_SEATS);
  });

  it('keeps the request unresolved while the resend runs, and says so in the state', async () => {
    answers(network());
    const hook = mount();
    await submit(hook, TWO_SEATS);
    let settle: (value: unknown) => void = () => {};
    create.mockImplementationOnce(() => new Promise((resolve) => { settle = resolve; }));

    let done: Promise<void> = Promise.resolve();
    await act(async () => { done = hook.result.current.submit(TWO_SEATS); });
    expect(hook.result.current.state).toEqual({ status: 'submitting' });
    expect(hook.result.current.unresolved).toEqual(TWO_SEATS);

    await act(async () => { settle(created()); await done; });
    expect(hook.result.current.unresolved).toBeNull();
  });

  it('uses the token of the moment on the resend, not the one of the first request', async () => {
    answers(network(), created());
    const hook = mount();

    await submit(hook);
    hook.session.token = 'renewed';
    hook.rerender();
    await submit(hook);

    expect(create.mock.calls[0][0]).toBe('tok');
    expect(create.mock.calls[1][0]).toBe('renewed');
  });

  it.each([408, 500, 502, 503, 504])('a %d on the first attempt freezes the request and keeps the key', async (status) => {
    answers(http(status), created());
    const hook = mount();

    await submit(hook);
    expect(hook.result.current.unresolved).toEqual(CREATE_BODY);
    expect(hook.result.current.state).toMatchObject({ status: 'failed', problem: { kind: 'server', keepKey: true } });
    await submit(hook);

    expect(keyOfCall(1)).toBe(keyOfCall(0));
  });

  it.each([400, 415, 422, 429])('a %d on the first attempt rejects the request: nothing is frozen and the key rotates', async (status) => {
    answers(http(status), created());
    const hook = mount();
    const other: CreateBookingBody = { ...CREATE_BODY, seats: ['C:4:20'] };

    await submit(hook);
    expect(hook.result.current.unresolved).toBeNull();
    expect(hook.result.current.pruningSuspended).toBe(false);
    expect(hook.result.current.state).toMatchObject({ status: 'failed', problem: { keepKey: false } });
    await submit(hook, other);

    expect(bodyOfCall(1)).toEqual(other);
    expect(keyOfCall(1)).not.toBe(keyOfCall(0));
  });

  it.each([401, 403])('a %d on the first attempt freezes nothing, so signing in again shows no false doubt', async (status) => {
    answers(http(status));
    const hook = mount();

    await submit(hook);

    expect(hook.result.current.unresolved).toBeNull();
    expect(idempotencyStore.unresolvedFor(EVENT_ID)).toBeNull();
  });

  it('a 401 on the first attempt signs the session out', async () => {
    answers(http(401));
    const hook = mount();

    await submit(hook);

    expect(hook.session.signOutLocally).toHaveBeenCalled();
  });

  it.each([401, 403, 408, 429, 503])('a %d answering the resend says nothing about the first POST: still frozen, same key', async (status) => {
    answers(network(), http(status), created());
    const hook = mount();

    await submit(hook);
    await submit(hook);
    expect(hook.result.current.unresolved).toEqual(CREATE_BODY);
    await submit(hook);

    expect(create).toHaveBeenCalledTimes(3);
    expect(keyOfCall(2)).toBe(keyOfCall(0));
    expect(currentPath()).toBe('/bookings/' + BOOKING_ID);
  });

  it.each([400, 415, 422])('a %d answering the resend rejects the request itself: the freeze ends and the key rotates', async (status) => {
    answers(network(), http(status), created());
    const hook = mount();
    const other: CreateBookingBody = { ...CREATE_BODY, seats: ['C:4:20'] };

    await submit(hook);
    await submit(hook);
    expect(hook.result.current.unresolved).toBeNull();
    expect(hook.result.current.pruningSuspended).toBe(false);
    await submit(hook, other);

    expect(bodyOfCall(2)).toEqual(other);
    expect(keyOfCall(2)).not.toBe(keyOfCall(0));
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

  it('finds the unresolved request of this event in the store on mount (a reload) and resends exactly that', async () => {
    const key = idempotencyStore.keyFor(TWO_SEATS);
    answers(created('PENDING', 'after-reload'));

    const hook = mount();
    expect(hook.result.current.unresolved).toEqual(TWO_SEATS);
    expect(hook.result.current.pruningSuspended).toBe(true);
    await submit(hook, { ...CREATE_BODY, seats: ['C:4:20'] });

    expect(bodyOfCall(0)).toEqual(TWO_SEATS);
    expect(keyOfCall(0)).toBe(key);
    expect(currentPath()).toBe('/bookings/after-reload');
  });

  it('does not take the unresolved request of another event', async () => {
    idempotencyStore.keyFor({ ...CREATE_BODY, eventId: 'another-event' });

    const hook = mount();

    expect(hook.result.current.unresolved).toBeNull();
    expect(hook.result.current.pruningSuspended).toBe(false);
  });
});

describe('useCreateBooking replays', () => {
  it.each(['FAILED', 'EXPIRED', 'CANCELLED'] as const)(
    'a fresh submit answered with an already %s booking rotates the key and resends once',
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

  it.each(['FAILED', 'EXPIRED', 'CANCELLED'] as const)(
    'a resend of an unresolved request answered with an already %s booking opens that booking and posts nothing more',
    async (state) => {
      answers(network(), created(state, 'dead'));
      const hook = mount();

      await submit(hook);
      await submit(hook);

      expect(create).toHaveBeenCalledTimes(2);
      expect(keyOfCall(1)).toBe(keyOfCall(0));
      expect(currentPath()).toBe('/bookings/dead');
      const key = idempotencyStore.keyFor(CREATE_BODY);
      idempotencyStore.forgetBooking('dead');
      expect(idempotencyStore.keyFor(CREATE_BODY)).not.toBe(key);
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

  it('lets a click through again after the resend with the new key failed: it is frozen under that key', async () => {
    answers(created('FAILED', 'dead'), network(), created('PENDING', 'fresh'));
    const hook = mount();

    await submit(hook);
    expect(hook.result.current.state).toMatchObject({ status: 'failed', problem: { keepKey: true } });
    expect(hook.result.current.unresolved).toEqual(CREATE_BODY);
    await submit(hook);

    expect(keyOfCall(2)).toBe(keyOfCall(1));
    expect(currentPath()).toBe('/bookings/fresh');
  });
});

describe('useCreateBooking pruningSuspended', () => {
  it('is false when idle, true while submitting, true while the outcome is unknown, false once a resend is rejected', async () => {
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
    await submit(hook);
    expect(hook.result.current.state).toMatchObject({ status: 'failed' });
    expect(hook.result.current.pruningSuspended).toBe(false);
  });

  it('stays true once the answer was accepted: the page is on its way to the booking and the held seats are the own seats of the user', async () => {
    answers(created());
    const hook = mount();
    expect(hook.result.current.pruningSuspended).toBe(false);

    await submit(hook);

    expect(currentPath()).toBe('/bookings/' + BOOKING_ID);
    expect(hook.result.current.state).toEqual({ status: 'idle' });
    expect(hook.result.current.unresolved).toBeNull();
    expect(hook.result.current.pruningSuspended).toBe(true);
  });
});

describe('useCreateBooking after the page is left', () => {
  function mountHost() {
    const { Wrapper } = createSession();
    const host: { current: ReturnType<typeof useCreateBooking> | undefined } = { current: undefined };
    function Host() {
      host.current = useCreateBooking(EVENT_ID);
      return <Link to="/elsewhere">away</Link>;
    }
    const view = render(
      <Wrapper>
        <Routes>
          <Route path="/" element={<Host />} />
          <Route path="/elsewhere" element={<p>elsewhere</p>} />
          <Route path="/bookings/:id" element={<p>booking page</p>} />
        </Routes>
      </Wrapper>,
    );
    const start = async () => {
      let done: Promise<void> = Promise.resolve();
      await act(async () => { done = host.current?.submit(CREATE_BODY) ?? Promise.resolve(); });
      await userEvent.click(screen.getByText('away'));
      return { done };
    };
    return { start, view };
  }

  it('a 202 that arrives later does not navigate, but the booking stays attached to the key', async () => {
    let settle: (value: unknown) => void = () => {};
    create.mockImplementation(() => new Promise((resolve) => { settle = resolve; }));
    const { start } = mountHost();
    const { done } = await start();

    await act(async () => { settle(created('PENDING', 'late')); await done; });

    expect(currentPath()).toBe('/elsewhere');
    expect(screen.queryByText('booking page')).not.toBeInTheDocument();
    expect(idempotencyStore.createdFor(EVENT_ID)).toBe('late');
    expect(idempotencyStore.unresolvedFor(EVENT_ID)).toBeNull();
  });

  it('a failure that arrives later leaves the request frozen for the next visit of that event', async () => {
    let settle: (value: unknown) => void = () => {};
    create.mockImplementation(() => new Promise((resolve) => { settle = resolve; }));
    const { start } = mountHost();
    const { done } = await start();

    await act(async () => { settle(Promise.reject(network())); await done; });

    expect(idempotencyStore.unresolvedFor(EVENT_ID)).toEqual(CREATE_BODY);
    expect(idempotencyStore.createdFor(EVENT_ID)).toBeNull();
  });

  it('a dead 202 that arrives later sends no second POST and leaves nothing to show', async () => {
    let settle: (value: unknown) => void = () => {};
    create.mockImplementation(() => new Promise((resolve) => { settle = resolve; }));
    const { start } = mountHost();
    const { done } = await start();

    await act(async () => { settle(created('FAILED', 'dead')); await done; });

    expect(create).toHaveBeenCalledTimes(1);
    expect(idempotencyStore.createdFor(EVENT_ID)).toBeNull();
    expect(idempotencyStore.unresolvedFor(EVENT_ID)).toBeNull();
  });
});
