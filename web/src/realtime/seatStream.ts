import { mayOpenStream } from './reconnect';
import { createSseParser, type SseFrame } from './sseParser';

/** Lets the server answer a refusal with a problem body (the 406 lesson of ADR 0010). */
export const STREAM_ACCEPT = 'text/event-stream, application/problem+json;q=0.9';

/** No byte for this long means the stream is dead: 2.5 heartbeats of 15 s (D3). */
export const STALE_AFTER_MS = 40_000;

export type ResyncReason = 'OVERFLOW' | 'RESTART' | 'TOKEN_EXPIRED' | 'SHUTDOWN' | 'UNKNOWN';

/**
 * How a stream ended. `http` is any answer that is not a 200, read off the status alone: the stream endpoint answers
 * 401 and 403 bare or as problem+json, 503 NOT_READY or STREAM_CAPACITY and 406, and all of them mean "not live, poll"
 * and none of them is a sign-out. `closed` is the server closing or the caller aborting; a caller that aborted must check
 * its own signal before it reconnects. `expired` means nothing was sent: see mayOpenStream.
 */
export type StreamEnd =
  | { kind: 'closed' }
  | { kind: 'resync'; reason: ResyncReason }
  | { kind: 'stale' }
  | { kind: 'http'; status: number }
  | { kind: 'error' }
  | { kind: 'expired' };

export interface SeatStreamOptions {
  url: string;
  token: string;
  /** `expires_at` of the oidc user, in seconds. */
  expiresAtSeconds: number | undefined;
  /** The token the last TOKEN_EXPIRED ended; it is never sent again. */
  spentToken?: string | null;
  signal: AbortSignal;
  fetchImpl?: typeof fetch;
  now?: () => number;
  /** Every frame in arrival order, the resync frame included; none after the stream ended. */
  onFrame: (frame: SseFrame) => void;
  staleAfterMs: number;
}

const REASONS: ReadonlySet<string> = new Set(['OVERFLOW', 'RESTART', 'TOKEN_EXPIRED', 'SHUTDOWN']);

function resyncReason(data: string): ResyncReason {
  try {
    const reason: unknown = (JSON.parse(data) as { reason?: unknown } | null)?.reason;
    return typeof reason === 'string' && REASONS.has(reason) ? (reason as ResyncReason) : 'UNKNOWN';
  } catch {
    return 'UNKNOWN';
  }
}

/** Reads one stream until it ends. The promise never rejects; the first outcome wins and every outcome lets go of the connection. */
export function openSeatStream(opts: SeatStreamOptions): Promise<StreamEnd> {
  const { signal } = opts;
  if (signal.aborted) return Promise.resolve({ kind: 'closed' });
  if (!mayOpenStream({ value: opts.token, expiresAtSeconds: opts.expiresAtSeconds }, (opts.now ?? Date.now)(), opts.spentToken)) {
    return Promise.resolve({ kind: 'expired' });
  }

  return new Promise<StreamEnd>((resolve) => {
    const wire = new AbortController();
    let settled = false;
    let watchdog: ReturnType<typeof setTimeout> | undefined;
    let body: ReadableStream<Uint8Array> | null | undefined;
    let reader: ReadableStreamDefaultReader<Uint8Array> | undefined;

    const finish = (end: StreamEnd) => {
      if (settled) return;
      settled = true;
      clearTimeout(watchdog);
      signal.removeEventListener('abort', onAbort);
      wire.abort();
      try {
        (reader ? reader.cancel() : body?.cancel())?.catch(() => {});
      } catch {
        // the body is locked or already gone: nothing is left to release
      }
      resolve(end);
    };
    const onAbort = () => finish({ kind: 'closed' });
    const arm = () => {
      clearTimeout(watchdog);
      watchdog = setTimeout(() => finish({ kind: 'stale' }), opts.staleAfterMs);
    };

    const read = async () => {
      arm();
      let response: Response;
      try {
        response = await (opts.fetchImpl ?? fetch)(opts.url, {
          method: 'GET',
          headers: { Accept: STREAM_ACCEPT, Authorization: 'Bearer ' + opts.token },
          signal: wire.signal,
        });
      } catch {
        finish({ kind: 'error' });
        return;
      }
      body = response.body;
      if (settled) {
        body?.cancel().catch(() => {});
        return;
      }
      if (!response.ok) {
        finish({ kind: 'http', status: response.status });
        return;
      }
      if (!body) {
        finish({ kind: 'error' });
        return;
      }
      reader = body.getReader();
      const decoder = new TextDecoder();
      const parser = createSseParser((frame) => {
        if (settled) return;
        opts.onFrame(frame);
        if (!settled && frame.event === 'resync') finish({ kind: 'resync', reason: resyncReason(frame.data) });
      });
      try {
        for (;;) {
          const { done, value } = await reader.read();
          if (settled) return;
          if (done) {
            finish({ kind: 'closed' });
            return;
          }
          arm();
          parser.push(decoder.decode(value, { stream: true }));
        }
      } catch {
        finish({ kind: 'error' });
      }
    };

    signal.addEventListener('abort', onAbort, { once: true });
    void read();
  });
}
