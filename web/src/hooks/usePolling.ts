import { useCallback, useEffect, useRef, useState } from 'react';

export interface Polled<T> {
  data: T | undefined;
  error: unknown;
}

export interface PollingOptions<T> {
  /** Once this is true for the current result the timer stops; the data stays and `refresh` still works. */
  stopWhen?: (result: Polled<T>) => boolean;
}

interface Stored<T> extends Polled<T> {
  key: string;
}

/**
 * Polls `load` every `intervalMs`. Keeps the last data while a refresh fails, so the UI does not flicker.
 *
 * `key` identifies what is being loaded (for example an event id). When it changes the data is reset
 * and a load is issued at once; responses issued under an older key are never applied. Changing only
 * the `load` function (for example a refreshed token) does not restart polling, and changing only the
 * interval reschedules the timer without loading.
 *
 * A response is dropped when a newer request has already been applied, so a slow old request cannot
 * overwrite newer data. `refresh` issues one extra load under the same rule.
 */
export function usePolling<T>(
  load: (signal: AbortSignal) => Promise<T>,
  intervalMs: number,
  key = '',
  options?: PollingOptions<T>,
): Polled<T> & { refresh: () => void } {
  const [stored, setStored] = useState<Stored<T>>({ key, data: undefined, error: undefined });
  const loadRef = useRef(load);
  useEffect(() => {
    loadRef.current = load;
  });
  const runRef = useRef<() => void>(() => {});

  const result: Polled<T> =
    stored.key === key ? { data: stored.data, error: stored.error } : { data: undefined, error: undefined };
  const stopped = options?.stopWhen?.(result) ?? false;

  useEffect(() => {
    const controller = new AbortController();
    let issued = 0;
    let applied = 0;
    const run = () => {
      const seq = ++issued;
      loadRef.current(controller.signal).then(
        (data) => {
          if (controller.signal.aborted || seq < applied) return;
          applied = seq;
          setStored({ key, data, error: undefined });
        },
        (error: unknown) => {
          if (controller.signal.aborted || seq < applied) return;
          applied = seq;
          setStored((prev) => ({ key, data: prev.key === key ? prev.data : undefined, error }));
        },
      );
    };
    runRef.current = run;
    run();
    return () => {
      controller.abort();
      runRef.current = () => {};
    };
  }, [key]);

  useEffect(() => {
    if (stopped) return;
    const timer = setInterval(() => runRef.current(), intervalMs);
    return () => clearInterval(timer);
  }, [intervalMs, key, stopped]);

  const refresh = useCallback(() => runRef.current(), []);
  return { ...result, refresh };
}
