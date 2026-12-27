import { useEffect, useRef } from 'react';
import type { SeatDelta } from '../api/types';
import { afterStream, type StreamToken } from './reconnect';
import { parseSeatDelta } from './seatState';
import { openSeatStream, STALE_AFTER_MS } from './seatStream';

export interface SeatStreamHandlers {
  /** A stream said `ready`: the caller takes a snapshot now, then every delta that follows applies on top of it. */
  onReady: () => void;
  onDelta: (delta: SeatDelta) => void;
  /** A heartbeat or a readable change arrived: the stream works, whatever else is failing. */
  onAlive: () => void;
  /** A `seats` frame that cannot be read: a change may have been missed. */
  onUnreadable: () => void;
  /** The stream ended; `rejoin` means the server ended it at the token expiry and the next stream opens at once. */
  onEnd: (how: 'rejoin' | 'down') => void;
}

interface TokenBox {
  token: StreamToken;
  version: number;
  wake: Set<() => void>;
}

/** What a stream must remember across a pause: the back-off, and the token the server just ended. */
interface LoopMemory {
  eventId: string;
  attempt: number;
  spent: string | null;
}

function untilTokenChanges(box: TokenBox, since: number, signal: AbortSignal): Promise<void> {
  return new Promise((resolve) => {
    if (signal.aborted || box.version !== since) {
      resolve();
      return;
    }
    const wake = () => {
      box.wake.delete(wake);
      signal.removeEventListener('abort', wake);
      resolve();
    };
    box.wake.add(wake);
    signal.addEventListener('abort', wake, { once: true });
  });
}

function sleep(ms: number, signal: AbortSignal): Promise<void> {
  return new Promise((resolve) => {
    if (signal.aborted) {
      resolve();
      return;
    }
    const done = () => {
      clearTimeout(timer);
      signal.removeEventListener('abort', done);
      resolve();
    };
    const timer = setTimeout(done, ms);
    signal.addEventListener('abort', done, { once: true });
  });
}

/**
 * Keeps one stream of `eventId` open for as long as the component is mounted and `open` is true: reconnects with a growing
 * delay, and waits for a different token instead of retrying when the one it has is spent. While `open` is false there is no
 * stream and no request; going back to true starts a new stream at once, with the back-off and the spent token kept. The
 * token is read from a ref, so a silent renewal never restarts a healthy stream.
 */
export function useSeatStream(eventId: string, open: boolean, token: StreamToken, handlers: SeatStreamHandlers): void {
  const handlersRef = useRef(handlers);
  const box = useRef<TokenBox>({ token, version: 0, wake: new Set() });
  const memory = useRef<LoopMemory>({ eventId, attempt: 0, spent: null });
  useEffect(() => {
    handlersRef.current = handlers;
  });
  useEffect(() => {
    const current = box.current;
    current.token = { value: token.value, expiresAtSeconds: token.expiresAtSeconds };
    current.version++;
    for (const wake of [...current.wake]) wake();
  }, [token.value, token.expiresAtSeconds]);

  useEffect(() => {
    if (!open) return;
    const controller = new AbortController();
    const { signal } = controller;
    const tokens = box.current;
    const loop = memory.current;
    if (loop.eventId !== eventId) Object.assign(loop, { eventId, attempt: 0, spent: null });
    const url = '/api/realtime/events/' + encodeURIComponent(eventId) + '/stream';
    const sameEvent = (id: string) => id.toLowerCase() === eventId.toLowerCase();

    const run = async () => {
      // a StrictMode double mount aborts the first effect before this resumes, so only the second one opens a stream
      await Promise.resolve();
      while (!signal.aborted) {
        const used = tokens.token;
        const version = tokens.version;
        let readyAt: number | null = null;
        const end = await openSeatStream({
          url,
          token: used.value,
          expiresAtSeconds: used.expiresAtSeconds,
          spentToken: loop.spent,
          signal,
          staleAfterMs: STALE_AFTER_MS,
          onFrame: (frame) => {
            if (frame.event === 'ready') {
              readyAt = Date.now();
              handlersRef.current.onReady();
            } else if (frame.event === 'ping') {
              handlersRef.current.onAlive();
            } else if (frame.event === 'seats') {
              const delta = parseSeatDelta(frame.data);
              if (delta === null) handlersRef.current.onUnreadable();
              else if (sameEvent(delta.eventId)) {
                handlersRef.current.onDelta(delta);
                handlersRef.current.onAlive();
              }
            }
          },
        });
        if (signal.aborted) return;
        if (end.kind === 'expired') {
          await untilTokenChanges(tokens, version, signal);
          continue;
        }
        const next = afterStream(loop.attempt, readyAt === null ? 0 : Date.now() - readyAt, Math.random);
        loop.attempt = next.attempt;
        const rejoin = end.kind === 'resync' && end.reason === 'TOKEN_EXPIRED';
        if (rejoin) loop.spent = used.value;
        handlersRef.current.onEnd(rejoin ? 'rejoin' : 'down');
        if (!rejoin) await sleep(next.delayMs, signal);
      }
    };
    void run();
    return () => controller.abort();
  }, [eventId, open]);
}
