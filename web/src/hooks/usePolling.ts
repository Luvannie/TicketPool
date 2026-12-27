import { useCallback, useEffect, useRef, useState } from 'react';

export interface Polled<T> {
  data: T | undefined;
  error: unknown;
}

export interface PollingOptions<T> {
  /** Once this is true for the current result the timer stops; the data stays and `refresh` still works. */
  stopWhen?: (result: Polled<T>) => boolean;
}

export interface PollState<T> {
  /** Loads that failed in a row. */
  failures: number;
  data: T | undefined;
}

/** A fixed delay, or a function of the polling state, asked again before every tick. */
export type PollInterval<T> = number | ((state: PollState<T>) => number);

interface Stored<T> extends Polled<T> {
  key: string;
}

/**
 * Polls `load` every `intervalMs`. Keeps the last data while a refresh fails, so the UI does not flicker.
 * A function `intervalMs` sees the failures in a row and the data before every tick; the first answer and the
 * first success after failures schedule the next tick again.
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
  intervalMs: PollInterval<T>,
  key = '',
  options?: PollingOptions<T>,
): Polled<T> & { refresh: () => void } {
  const [stored, setStored] = useState<Stored<T>>({ key, data: undefined, error: undefined });
  const loadRef = useRef(load);
  const intervalRef = useRef(intervalMs);
  useEffect(() => {
    loadRef.current = load;
    intervalRef.current = intervalMs;
  });
  const runRef = useRef<() => void>(() => {});
  const failuresRef = useRef(0);
  const dataRef = useRef<T | undefined>(undefined);
  const rearmRef = useRef<() => void>(() => {});

  const result: Polled<T> =
    stored.key === key ? { data: stored.data, error: stored.error } : { data: undefined, error: undefined };
  const stopped = options?.stopWhen?.(result) ?? false;

  useEffect(() => {
    const controller = new AbortController();
    let issued = 0;
    let applied = 0;
    failuresRef.current = 0;
    dataRef.current = undefined;
    const run = () => {
      const seq = ++issued;
      loadRef.current(controller.signal).then(
        (data) => {
          if (controller.signal.aborted || seq < applied) return;
          const reschedule = applied === 0 || failuresRef.current > 0;
          applied = seq;
          failuresRef.current = 0;
          dataRef.current = data;
          setStored({ key, data, error: undefined });
          if (reschedule) rearmRef.current();
        },
        (error: unknown) => {
          if (controller.signal.aborted || seq < applied) return;
          applied = seq;
          failuresRef.current++;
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

  const fixedMs = typeof intervalMs === 'number' ? intervalMs : null;
  useEffect(() => {
    if (stopped) return;
    let timer: ReturnType<typeof setTimeout>;
    const arm = () => {
      clearTimeout(timer);
      const next = intervalRef.current;
      timer = setTimeout(
        () => {
          runRef.current();
          arm();
        },
        typeof next === 'number' ? next : next({ failures: failuresRef.current, data: dataRef.current }),
      );
    };
    rearmRef.current = arm;
    arm();
    return () => {
      clearTimeout(timer);
      rearmRef.current = () => {};
    };
  }, [fixedMs, key, stopped]);

  const refresh = useCallback(() => runRef.current(), []);
  return { ...result, refresh };
}
