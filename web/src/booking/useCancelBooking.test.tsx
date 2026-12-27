import { act, renderHook } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { ApiError } from '../api/client';
import { BOOKING_ID, bookingView, timed } from './fixtures';
import { problemText } from './text';
import { createSession } from './testing';
import { useCancelBooking } from './useCancelBooking';

const cancelCall = vi.hoisted(() => vi.fn());
vi.mock('../api/booking', () => ({ bookingApi: { cancel: cancelCall, create: vi.fn(), get: vi.fn() } }));

const refunding = timed(bookingView({ state: 'REFUNDING', outcome: 'CANCELLED' }));

function mount(onDone = vi.fn(), id = BOOKING_ID) {
  const { session, Wrapper } = createSession();
  const hook = renderHook(({ id: current }) => useCancelBooking(current, onDone), { wrapper: Wrapper, initialProps: { id } });
  return { ...hook, session, onDone };
}

beforeEach(() => {
  cancelCall.mockReset();
});

describe('useCancelBooking', () => {
  it('posts cancel once, even for two calls in the same tick, then refreshes the feed', async () => {
    cancelCall.mockResolvedValue(refunding);
    const hook = mount();

    await act(async () => {
      await Promise.all([hook.result.current.cancel(), hook.result.current.cancel()]);
    });

    expect(cancelCall).toHaveBeenCalledTimes(1);
    expect(cancelCall).toHaveBeenCalledWith('tok', BOOKING_ID);
    expect(hook.onDone).toHaveBeenCalledTimes(1);
    expect(hook.result.current.state).toBe('idle');
  });

  it('says cancelling while the request runs', async () => {
    let settle: (value: unknown) => void = () => {};
    cancelCall.mockImplementation(() => new Promise((resolve) => { settle = resolve; }));
    const hook = mount();

    let done: Promise<void> = Promise.resolve();
    await act(async () => { done = hook.result.current.cancel(); });
    expect(hook.result.current.state).toBe('cancelling');

    await act(async () => { settle(refunding); await done; });
    expect(hook.result.current.state).toBe('idle');
  });

  it('409 refreshes the feed and reports not-cancellable', async () => {
    const error = new ApiError(409, { code: 'BOOKING_NOT_CANCELLABLE' });
    cancelCall.mockRejectedValue(error);
    const hook = mount();

    await act(async () => { await hook.result.current.cancel(); });

    expect(hook.onDone).toHaveBeenCalledTimes(1);
    expect(hook.result.current.state).toEqual({
      failed: { kind: 'not-cancellable', text: problemText.notCancellable, keepKey: false },
      cause: error,
    });
  });

  it('a network failure says the outcome is unknown, keeps the cause and does not refresh', async () => {
    const error = new TypeError('Failed to fetch');
    cancelCall.mockRejectedValue(error);
    const hook = mount();

    await act(async () => { await hook.result.current.cancel(); });

    expect(hook.onDone).not.toHaveBeenCalled();
    expect(hook.result.current.state).toMatchObject({ failed: { kind: 'network', text: problemText.uncertain.cancel }, cause: error });
  });

  it('can be tried again after a failure', async () => {
    cancelCall.mockRejectedValueOnce(new TypeError('Failed to fetch')).mockResolvedValueOnce(refunding);
    const hook = mount();

    await act(async () => { await hook.result.current.cancel(); });
    await act(async () => { await hook.result.current.cancel(); });

    expect(cancelCall).toHaveBeenCalledTimes(2);
    expect(hook.result.current.state).toBe('idle');
    expect(hook.onDone).toHaveBeenCalledTimes(1);
  });

  it('a 401 signs the session out and carries the raw cause', async () => {
    const error = new ApiError(401, null);
    cancelCall.mockRejectedValue(error);
    const hook = mount();

    await act(async () => { await hook.result.current.cancel(); });

    expect(hook.session.signOutLocally).toHaveBeenCalled();
    expect(hook.result.current.state).toMatchObject({ cause: error });
  });

  it('forgets a failure that belongs to another booking', async () => {
    cancelCall.mockRejectedValue(new TypeError('Failed to fetch'));
    const hook = mount();
    await act(async () => { await hook.result.current.cancel(); });
    expect(hook.result.current.state).not.toBe('idle');

    hook.rerender({ id: 'another-booking' });

    expect(hook.result.current.state).toBe('idle');
  });
});
