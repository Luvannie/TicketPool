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

  it('ignores a slow old response that arrives after a newer one', async () => {
    const pending: Array<(v: string) => void> = [];
    const load = vi.fn(() => new Promise<string>((resolve) => pending.push(resolve)));
    const { result } = renderHook(() => usePolling(load, 1000));
    await act(async () => {});
    await act(async () => { await vi.advanceTimersByTimeAsync(1000); });
    expect(pending).toHaveLength(2);

    await act(async () => { pending[1]('NEW'); });
    await act(async () => { pending[0]('OLD'); });

    expect(result.current.data).toBe('NEW');
  });

  it('ignores the error of a slow old request after a newer success', async () => {
    const pending: Array<{ resolve: (v: string) => void; reject: (e: unknown) => void }> = [];
    const load = vi.fn(() => new Promise<string>((resolve, reject) => pending.push({ resolve, reject })));
    const { result } = renderHook(() => usePolling(load, 1000));
    await act(async () => {});
    await act(async () => { await vi.advanceTimersByTimeAsync(1000); });

    await act(async () => { pending[1].resolve('NEW'); });
    await act(async () => { pending[0].reject(new Error('late')); });

    expect(result.current.data).toBe('NEW');
    expect(result.current.error).toBeUndefined();
  });

  it('resets the data and loads at once when the key changes', async () => {
    const load = vi.fn((_signal: AbortSignal) => Promise.resolve('x'));
    load.mockResolvedValueOnce('seats-of-a').mockImplementationOnce(() => new Promise<string>(() => {}));
    const { result, rerender } = renderHook(({ key }) => usePolling(load, 60_000, key), { initialProps: { key: 'a' } });
    await act(async () => {});
    expect(result.current.data).toBe('seats-of-a');

    rerender({ key: 'b' });

    expect(result.current.data).toBeUndefined();
    expect(load).toHaveBeenCalledTimes(2);
  });

  it('never applies a response of the previous key', async () => {
    const pending: Array<(v: string) => void> = [];
    const load = vi.fn(() => new Promise<string>((resolve) => pending.push(resolve)));
    const { result, rerender } = renderHook(({ key }) => usePolling(load, 60_000, key), { initialProps: { key: 'a' } });
    await act(async () => {});

    rerender({ key: 'b' });
    await act(async () => { pending[0]('seats-of-a'); });

    expect(result.current.data).toBeUndefined();
    await act(async () => { pending[1]('seats-of-b'); });
    expect(result.current.data).toBe('seats-of-b');
  });
});
