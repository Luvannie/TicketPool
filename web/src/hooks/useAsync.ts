import { useEffect, useState } from 'react';

export type AsyncState<T> =
  | { status: 'loading' }
  | { status: 'error'; error: unknown }
  | { status: 'ready'; data: T };

/**
 * `load` must be stable (useCallback): a new identity starts a new request and shows 'loading' until it settles.
 * With a `keep` key, data already loaded under the same key stays shown while the new request runs.
 */
export function useAsync<T>(load: (signal: AbortSignal) => Promise<T>, keep?: string): AsyncState<T> {
  const [settled, setSettled] = useState<{ load: typeof load; keep: string | undefined; result: AsyncState<T> } | null>(null);
  useEffect(() => {
    const controller = new AbortController();
    load(controller.signal).then(
      (data) => setSettled({ load, keep, result: { status: 'ready', data } }),
      (error: unknown) => {
        if (!controller.signal.aborted) setSettled({ load, keep, result: { status: 'error', error } });
      },
    );
    return () => controller.abort();
  }, [load, keep]);
  if (settled?.load === load) return settled.result;
  if (keep !== undefined && settled?.keep === keep && settled.result.status === 'ready') return settled.result;
  return { status: 'loading' };
}
