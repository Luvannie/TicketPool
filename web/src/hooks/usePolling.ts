import { useEffect, useRef, useState } from 'react';

export interface Polled<T> {
  data: T | undefined;
  error: unknown;
}

interface Stored<T> extends Polled<T> {
  key: string;
}

/**
 * Polls `load` every `intervalMs`. Keeps the last data while a refresh fails, so the UI does not flicker.
 *
 * `key` identifies what is being loaded (for example an event id). When it changes the data is reset
 * and a load is issued at once; responses issued under an older key are never applied. Changing only
 * the `load` function (for example a refreshed token) does not restart polling.
 *
 * A response is dropped when a newer request has already been applied, so a slow old request cannot
 * overwrite newer data.
 */
export function usePolling<T>(load: (signal: AbortSignal) => Promise<T>, intervalMs: number, key = ''): Polled<T> {
  const [stored, setStored] = useState<Stored<T>>({ key, data: undefined, error: undefined });
  const loadRef = useRef(load);
  useEffect(() => {
    loadRef.current = load;
  });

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
    run();
    const timer = setInterval(run, intervalMs);
    return () => {
      controller.abort();
      clearInterval(timer);
    };
  }, [intervalMs, key]);

  return stored.key === key ? { data: stored.data, error: stored.error } : { data: undefined, error: undefined };
}
