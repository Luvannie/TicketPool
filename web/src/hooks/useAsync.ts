import { useEffect, useState } from 'react';

export type AsyncState<T> =
  | { status: 'loading' }
  | { status: 'error'; error: unknown }
  | { status: 'ready'; data: T };

/** `load` must be stable (useCallback): a new identity starts a new request and shows 'loading' until it settles. */
export function useAsync<T>(load: (signal: AbortSignal) => Promise<T>): AsyncState<T> {
  const [settled, setSettled] = useState<{ load: typeof load; result: AsyncState<T> } | null>(null);
  useEffect(() => {
    const controller = new AbortController();
    load(controller.signal).then(
      (data) => setSettled({ load, result: { status: 'ready', data } }),
      (error: unknown) => {
        if (!controller.signal.aborted) setSettled({ load, result: { status: 'error', error } });
      },
    );
    return () => controller.abort();
  }, [load]);
  return settled?.load === load ? settled.result : { status: 'loading' };
}
