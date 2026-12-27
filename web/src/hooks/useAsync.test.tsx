import { act, renderHook } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { useAsync } from './useAsync';

function controlled() {
  const settle: Array<{ resolve: (value: string) => void; reject: (error: unknown) => void }> = [];
  const load = () =>
    new Promise<string>((resolve, reject) => {
      settle.push({ resolve, reject });
    });
  return { settle, load };
}

describe('useAsync', () => {
  it('shows loading, then the data', async () => {
    const { settle, load } = controlled();
    const { result } = renderHook(() => useAsync(load));
    expect(result.current).toEqual({ status: 'loading' });

    await act(async () => { settle[0].resolve('one'); });

    expect(result.current).toEqual({ status: 'ready', data: 'one' });
  });

  it('shows loading again when a new load starts, if no key is given', async () => {
    const first = controlled();
    const second = controlled();
    const { result, rerender } = renderHook(({ load }) => useAsync(load), { initialProps: { load: first.load } });
    await act(async () => { first.settle[0].resolve('one'); });

    rerender({ load: second.load });

    expect(result.current).toEqual({ status: 'loading' });
  });

  describe('with a key', () => {
    it('keeps showing the ready data while a new load of the same key runs, then shows the new data', async () => {
      const first = controlled();
      const second = controlled();
      const { result, rerender } = renderHook(({ load }) => useAsync(load, 'event-1'), { initialProps: { load: first.load } });
      await act(async () => { first.settle[0].resolve('one'); });

      rerender({ load: second.load });
      expect(result.current).toEqual({ status: 'ready', data: 'one' });

      await act(async () => { second.settle[0].resolve('two'); });
      expect(result.current).toEqual({ status: 'ready', data: 'two' });
    });

    it('shows loading for another key: the data of one thing is never shown for another', async () => {
      const first = controlled();
      const second = controlled();
      const { result, rerender } = renderHook(({ load, key }) => useAsync(load, key), {
        initialProps: { load: first.load, key: 'event-1' },
      });
      await act(async () => { first.settle[0].resolve('one'); });

      rerender({ load: second.load, key: 'event-2' });

      expect(result.current).toEqual({ status: 'loading' });
    });

    it('shows the error of the new load, so a 401 still reaches the session guard', async () => {
      const first = controlled();
      const second = controlled();
      const { result, rerender } = renderHook(({ load }) => useAsync(load, 'event-1'), { initialProps: { load: first.load } });
      await act(async () => { first.settle[0].resolve('one'); });
      rerender({ load: second.load });
      const failure = new Error('401');

      await act(async () => { second.settle[0].reject(failure); });

      expect(result.current).toEqual({ status: 'error', error: failure });
    });

    it('does not keep an error while the next load runs', async () => {
      const first = controlled();
      const second = controlled();
      const { result, rerender } = renderHook(({ load }) => useAsync(load, 'event-1'), { initialProps: { load: first.load } });
      await act(async () => { first.settle[0].reject(new Error('down')); });

      rerender({ load: second.load });

      expect(result.current).toEqual({ status: 'loading' });
    });
  });
});
