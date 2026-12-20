import { act, renderHook } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { usePolling } from './usePolling';

describe('usePolling', () => {
  beforeEach(() => vi.useFakeTimers());
  afterEach(() => vi.useRealTimers());

  it('loads immediately and again on every interval', async () => {
    const load = vi.fn().mockResolvedValueOnce('one').mockResolvedValueOnce('two');
    const { result } = renderHook(() => usePolling(load, 1000));

    await act(async () => {});
    expect(result.current.data).toBe('one');

    await act(async () => { await vi.advanceTimersByTimeAsync(1000); });
    expect(result.current.data).toBe('two');
    expect(load).toHaveBeenCalledTimes(2);
  });

  it('keeps the last data while a refresh fails and reports the error', async () => {
    const load = vi.fn().mockResolvedValueOnce('one').mockRejectedValueOnce(new Error('boom'));
    const { result } = renderHook(() => usePolling(load, 1000));
    await act(async () => {});

    await act(async () => { await vi.advanceTimersByTimeAsync(1000); });

    expect(result.current.data).toBe('one');
    expect(result.current.error).toBeInstanceOf(Error);
  });

  it('stops polling after unmount', async () => {
    const load = vi.fn().mockResolvedValue('x');
    const { unmount } = renderHook(() => usePolling(load, 1000));
    await act(async () => {});

    unmount();
    await vi.advanceTimersByTimeAsync(5000);

    expect(load).toHaveBeenCalledTimes(1);
  });
});
