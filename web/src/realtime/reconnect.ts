const BASE_DELAY_MS = 1000;
const MAX_DELAY_MS = 30_000;
const JITTER = 0.2;

/** A stream that stayed up this long counts as healthy: the next failure starts the back-off again from one second. */
export const STABLE_STREAM_MS = 30_000;

/** A token with less life than this is not worth a connection: the server would end the stream at its expiry. */
export const TOKEN_MIN_LIFE_MS = 5000;

/** 1, 2, 4, 8, 16, then 30 seconds for attempts 0, 1, 2, ..., plus up to 20 percent of jitter (`random` returns 0 to 1). */
export function reconnectDelayMs(attempt: number, random: () => number): number {
  const step = Number.isNaN(attempt) || attempt < 0 ? 0 : Math.floor(attempt);
  const base = Math.min(BASE_DELAY_MS * 2 ** step, MAX_DELAY_MS);
  const draw = random();
  const jitter = Number.isNaN(draw) ? 0 : Math.min(1, Math.max(0, draw));
  return Math.round(base * (1 + JITTER * jitter));
}

/**
 * What to do after a stream ended: how long to wait, and the attempt count to keep for the next end. The server frees the
 * slot of a client that left only about two heartbeats later and a user has 10 slots, so a stream that reaches `ready` and
 * drops again must not reset the back-off: only a stream that stayed up for STABLE_STREAM_MS does.
 */
export function afterStream(attempt: number, livedMs: number, random: () => number): { delayMs: number; attempt: number } {
  const stable = livedMs >= STABLE_STREAM_MS;
  return { delayMs: reconnectDelayMs(stable ? 0 : attempt, random), attempt: stable ? 0 : attempt + 1 };
}

/** `expiresAtSeconds` is `expires_at` of the oidc user: seconds since the epoch, and absent on some users. */
export interface StreamToken {
  value: string;
  expiresAtSeconds: number | undefined;
}

/**
 * Whether a stream may be opened with this token. The server accepts a token up to 60 s past its expiry and then ends the
 * stream at once with TOKEN_EXPIRED, so a token past its expiry must never be sent. `spentToken` is the token the last
 * TOKEN_EXPIRED ended: a client clock that runs behind the server's still calls it valid, and only a different token (the
 * renewed one) may open the next stream.
 */
export function mayOpenStream(token: StreamToken, nowMs: number, spentToken?: string | null): boolean {
  if (token.value === '' || token.value === spentToken) return false;
  const expiresAt = token.expiresAtSeconds;
  return typeof expiresAt === 'number' && expiresAt * 1000 - nowMs > TOKEN_MIN_LIFE_MS;
}
