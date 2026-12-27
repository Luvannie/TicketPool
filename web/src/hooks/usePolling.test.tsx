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

describe('usePolling with stopWhen and refresh', () => {
  beforeEach(() => vi.useFakeTimers());
  afterEach(() => vi.useRealTimers());

  const done = (r: { data: string | undefined }) => r.data === 'done';

  it('stopWhen stops the timer and keeps the data', async () => {
    const load = vi.fn().mockResolvedValueOnce('one').mockResolvedValueOnce('done').mockResolvedValue('after');
    const { result } = renderHook(() => usePolling(load, 1000, '', { stopWhen: done }));
    await act(async () => {});

    await act(async () => { await vi.advanceTimersByTimeAsync(1000); });
    await act(async () => { await vi.advanceTimersByTimeAsync(30_000); });

    expect(result.current.data).toBe('done');
    expect(load).toHaveBeenCalledTimes(2);
  });

  it('stopWhen also sees the latest error next to the kept data', async () => {
    const load = vi.fn().mockResolvedValueOnce('one').mockRejectedValueOnce(new Error('gone')).mockResolvedValue('after');
    const { result } = renderHook(() =>
      usePolling(load, 1000, '', { stopWhen: (r) => r.error instanceof Error && r.data === 'one' }),
    );
    await act(async () => {});

    await act(async () => { await vi.advanceTimersByTimeAsync(1000); });
    await act(async () => { await vi.advanceTimersByTimeAsync(30_000); });

    expect(result.current.data).toBe('one');
    expect(load).toHaveBeenCalledTimes(2);
  });

  it('refresh() loads once more after a stop, and polling stays stopped while the result still says stop', async () => {
    const load = vi.fn().mockResolvedValueOnce('done').mockResolvedValueOnce('done').mockResolvedValue('more');
    const { result } = renderHook(() => usePolling(load, 1000, '', { stopWhen: done }));
    await act(async () => {});
    expect(load).toHaveBeenCalledTimes(1);

    await act(async () => { result.current.refresh(); });
    await act(async () => { await vi.advanceTimersByTimeAsync(30_000); });

    expect(load).toHaveBeenCalledTimes(2);
    expect(result.current.data).toBe('done');
  });

  it('resumes polling when a refresh brings a result that no longer says stop', async () => {
    const load = vi.fn().mockResolvedValueOnce('done').mockResolvedValue('running');
    const { result } = renderHook(() => usePolling(load, 1000, '', { stopWhen: done }));
    await act(async () => {});

    await act(async () => { result.current.refresh(); });
    await act(async () => { await vi.advanceTimersByTimeAsync(2000); });

    expect(result.current.data).toBe('running');
    expect(load.mock.calls.length).toBeGreaterThanOrEqual(3);
  });

  it('refresh() works before any stop and keeps one identity', async () => {
    const load = vi.fn().mockResolvedValue('x');
    const { result, rerender } = renderHook(() => usePolling(load, 60_000));
    await act(async () => {});
    const first = result.current.refresh;

    await act(async () => { result.current.refresh(); });
    rerender();

    expect(load).toHaveBeenCalledTimes(2);
    expect(result.current.refresh).toBe(first);
  });

  it('a refresh response never overwrites a newer one', async () => {
    const pending: Array<(v: string) => void> = [];
    const load = vi.fn(() => new Promise<string>((resolve) => pending.push(resolve)));
    const { result } = renderHook(() => usePolling(load, 60_000));
    await act(async () => {});
    await act(async () => { result.current.refresh(); });
    expect(pending).toHaveLength(2);

    await act(async () => { pending[1]('NEWER'); });
    await act(async () => { pending[0]('OLDER'); });

    expect(result.current.data).toBe('NEWER');
  });

  it('a changed interval reschedules without reloading at once', async () => {
    const load = vi.fn().mockResolvedValue('x');
    const { rerender } = renderHook(({ interval }) => usePolling(load, interval), { initialProps: { interval: 1000 } });
    await act(async () => {});
    expect(load).toHaveBeenCalledTimes(1);

    rerender({ interval: 3000 });
    await act(async () => { await vi.advanceTimersByTimeAsync(2999); });
    expect(load).toHaveBeenCalledTimes(1);

    await act(async () => { await vi.advanceTimersByTimeAsync(1); });
    expect(load).toHaveBeenCalledTimes(2);
  });

  it('a changed interval after a stop causes no fetch and no new timer', async () => {
    const load = vi.fn().mockResolvedValue('done');
    const { rerender } = renderHook(({ interval }) => usePolling(load, interval, '', { stopWhen: done }), {
      initialProps: { interval: 1000 },
    });
    await act(async () => {});
    expect(load).toHaveBeenCalledTimes(1);

    rerender({ interval: 3000 });
    rerender({ interval: 10_000 });
    await act(async () => { await vi.advanceTimersByTimeAsync(60_000); });

    expect(load).toHaveBeenCalledTimes(1);
  });

  it('a new key resumes polling after a stop', async () => {
    const load = vi.fn((_signal: AbortSignal) => Promise.resolve('done'));
    load.mockResolvedValueOnce('done').mockResolvedValueOnce('first-of-b').mockResolvedValue('later-of-b');
    const { result, rerender } = renderHook(({ key }) => usePolling(load, 1000, key, { stopWhen: done }), {
      initialProps: { key: 'a' },
    });
    await act(async () => {});
    expect(result.current.data).toBe('done');

    rerender({ key: 'b' });
    await act(async () => {});
    expect(result.current.data).toBe('first-of-b');
    await act(async () => { await vi.advanceTimersByTimeAsync(1000); });

    expect(result.current.data).toBe('later-of-b');
  });
});

describe('usePolling with an interval function', () => {
  beforeEach(() => vi.useFakeTimers());
  afterEach(() => vi.useRealTimers());

  function recordCalls(load: ReturnType<typeof vi.fn>) {
    const at: number[] = [];
    load.mockImplementation(() => {
      at.push(Date.now());
      return Promise.reject(new Error('down'));
    });
    return at;
  }
  const gaps = (at: number[]) => at.slice(1).map((time, i) => time - at[i]);
  const doubling = ({ failures }: { failures: number }) => 1000 * 2 ** failures;

  it('asks the function again before every tick, with the loads that failed in a row', async () => {
    const load = vi.fn();
    const at = recordCalls(load);
    renderHook(() => usePolling(load, doubling));

    await act(async () => { await vi.advanceTimersByTimeAsync(40_000); });

    expect(gaps(at).slice(0, 4)).toEqual([1000, 2000, 4000, 8000]);
  });

  it('starts again from the failure count 0 after one load succeeds', async () => {
    const load = vi.fn();
    const at = recordCalls(load);
    renderHook(() => usePolling(load, doubling));
    await act(async () => { await vi.advanceTimersByTimeAsync(3500); });
    load.mockImplementation(() => {
      at.push(Date.now());
      return Promise.resolve('up');
    });

    await act(async () => { await vi.advanceTimersByTimeAsync(10_000); });

    expect(gaps(at).slice(0, 6)).toEqual([1000, 2000, 4000, 1000, 1000, 1000]);
  });

  it('a new key starts again from the failure count 0', async () => {
    const load = vi.fn();
    const at = recordCalls(load);
    const { rerender } = renderHook(({ key }) => usePolling(load, doubling, key), { initialProps: { key: 'a' } });
    await act(async () => { await vi.advanceTimersByTimeAsync(3500); });

    rerender({ key: 'b' });
    await act(async () => { await vi.advanceTimersByTimeAsync(1500); });

    expect(at.map((time) => time - at[0])).toEqual([0, 1000, 3000, 3500, 4500]);
  });
});
