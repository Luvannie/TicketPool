import type { User } from 'oidc-client-ts';
import type { ReactNode } from 'react';
import { vi } from 'vitest';
import { AuthContext } from '../auth/useAuth';

const encoder = new TextEncoder();

export const frame = (event: string, data: unknown) => 'event: ' + event + '\ndata: ' + JSON.stringify(data) + '\n\n';
export const readyFrame = () => frame('ready', { heartbeatSeconds: 15 });
export const resyncFrame = (reason: string) => frame('resync', { reason });
export const pingFrame = () => frame('ping', {});
export const seatsFrame = (status: 'HELD' | 'SOLD' | 'AVAILABLE', seats: string[], version = 1, eventId = 'e1') =>
  frame('seats', { eventId, status, seats, version });

/** Seats of section A row 1, one letter each: A available, H held, S sold. */
export const snapshotOf = (letters: string, eventId = 'e1') => ({
  eventId,
  version: 1,
  sections: [{ code: 'A', rows: [{ label: '1', seats: letters }] }],
});

export interface FakeStream {
  token: string;
  accept: string;
  signal: AbortSignal;
  /** True once the test ended or failed the stream. */
  closed: boolean;
  send: (text: string) => void;
  end: () => void;
  fail: () => void;
}

export interface FakeSnapshotCall {
  token: string;
  answer: (letters?: string, status?: number) => void;
}

/**
 * Stands in for `fetch`: the realtime stream of event e1 and the seat snapshot. Streams are driven by the test; snapshots
 * are answered at once with `letters`, or held until the test answers when `holdSnapshots` is set.
 */
export function createBackend() {
  const streams: FakeStream[] = [];
  const snapshotCalls: FakeSnapshotCall[] = [];
  const backend = {
    letters: 'AAA',
    holdSnapshots: false,
    /** What an unheld snapshot request answers; a held one is answered by the test. */
    snapshotStatus: 200,
    /** The `code` of the problem body of a snapshot that does not answer 200 (the page tells EVENT_NOT_OPEN by it). */
    snapshotCode: undefined as string | undefined,
    streamStatus: 200,
    streams,
    snapshotCalls,
    fetch: vi.fn((input: string, init?: RequestInit) => {
      const headers = (init?.headers ?? {}) as Record<string, string>;
      const token = (headers.Authorization ?? '').replace('Bearer ', '');
      if (input.includes('/api/realtime/')) {
        if (backend.streamStatus !== 200) return Promise.resolve(new Response('', { status: backend.streamStatus }));
        let controller!: ReadableStreamDefaultController<Uint8Array>;
        const body = new ReadableStream<Uint8Array>({
          start(c) {
            controller = c;
          },
        });
        const stream: FakeStream = {
          token,
          accept: headers.Accept ?? '',
          signal: init?.signal as AbortSignal,
          closed: false,
          send: (text) => controller.enqueue(encoder.encode(text)),
          end: () => {
            stream.closed = true;
            controller.close();
          },
          fail: () => {
            stream.closed = true;
            controller.error(new TypeError('network error'));
          },
        };
        streams.push(stream);
        return Promise.resolve(new Response(body, { status: 200, headers: { 'Content-Type': 'text/event-stream' } }));
      }
      const reply = (letters: string, status: number) =>
        new Response(JSON.stringify(status === 200 ? snapshotOf(letters) : backend.snapshotCode ? { code: backend.snapshotCode } : {}), { status });
      if (!backend.holdSnapshots) {
        snapshotCalls.push({ token, answer: () => {} });
        return Promise.resolve(reply(backend.letters, backend.snapshotStatus));
      }
      return new Promise<Response>((resolve) => {
        snapshotCalls.push({ token, answer: (letters = backend.letters, status = 200) => resolve(reply(letters, status)) });
      });
    }),
  };
  return backend;
}

export interface FakeSession {
  token: string;
  /** Seconds since the epoch, as the oidc user has it. */
  expiresAt: number | undefined;
  signOutLocally: ReturnType<typeof vi.fn>;
}

export const nowSeconds = () => Math.floor(Date.now() / 1000);

export function createSession(token = 't1', lifeSeconds: number | null = 300): FakeSession {
  return {
    token,
    expiresAt: lifeSeconds === null ? undefined : nowSeconds() + lifeSeconds,
    signOutLocally: vi.fn(() => Promise.resolve()),
  };
}

/** Wraps the hook in an AuthContext that reads `session` at every render: change it, then rerender. */
export function sessionWrapper(session: FakeSession) {
  return function Wrapper({ children }: { children: ReactNode }) {
    const user = { access_token: session.token, expires_at: session.expiresAt, expired: false, profile: {} } as unknown as User;
    return (
      <AuthContext.Provider
        value={{ user, login: () => Promise.resolve(), logout: () => Promise.resolve(), signOutLocally: session.signOutLocally as () => Promise<void> }}
      >
        {children}
      </AuthContext.Provider>
    );
  };
}
