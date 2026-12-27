import type { SeatDelta, SeatDeltaStatus } from '../api/types';
import type { SeatStatus } from '../components/seatStatus';

/** Deltas kept for the snapshot requests in flight; one more means the replay can no longer be trusted. */
export const BUFFER_LIMIT = 500;

export type SeatStatuses = Record<string, SeatStatus>;

interface Buffered {
  n: number;
  delta: SeatDelta;
}

interface Request {
  id: number;
  /** How many deltas had arrived when the request was issued. */
  at: number;
  /** Asked for because a frame was lost: if it fails the loss is still there. */
  repair: boolean;
}

/**
 * The seat map of one event: the last snapshot with the deltas applied on top. A delta that arrives while a snapshot
 * request is in flight is kept, because the snapshot may have been read before the change it describes; it is replayed
 * on the answer, in arrival order, so the last write per seat wins. `version` plays no part (ADR 0012 D3).
 */
export interface SeatState {
  statuses: SeatStatuses | undefined;
  received: number;
  issued: number;
  buffer: readonly Buffered[];
  requests: readonly Request[];
  /** The buffer overflowed or a frame was unreadable: the next snapshot request replaces what is known. */
  stale: boolean;
}

export const emptySeatState: SeatState = { statuses: undefined, received: 0, issued: 0, buffer: [], requests: [], stale: false };

const FROM_WIRE: Record<SeatDeltaStatus, SeatStatus> = { HELD: 'held', SOLD: 'sold', AVAILABLE: 'available' };

function withDelta(statuses: SeatStatuses, delta: SeatDelta): SeatStatuses {
  const status = FROM_WIRE[delta.status];
  let next: SeatStatuses | undefined;
  for (const seat of delta.seats) {
    if (!Object.hasOwn(statuses, seat) || (next ?? statuses)[seat] === status) continue;
    next ??= { ...statuses };
    next[seat] = status;
  }
  return next ?? statuses;
}

function without(state: SeatState, requests: readonly Request[]): SeatState {
  const buffer = requests.length === 0 ? [] : state.buffer.filter((b) => b.n > requests[0].at);
  return { ...state, requests, buffer };
}

/** Call when a snapshot request is issued; `mark` identifies it in applySnapshot and abandonSnapshot. */
export function beginSnapshot(state: SeatState): { state: SeatState; mark: number } {
  const mark = state.issued + 1;
  const repair = state.stale || state.requests.some((r) => r.repair);
  return {
    state: { ...state, issued: mark, requests: [...state.requests, { id: mark, at: state.received, repair }], stale: false },
    mark,
  };
}

/**
 * Takes the answer of request `mark` as the base and replays the deltas that arrived since it was issued. An answer
 * that nobody waits for any more (an older request after a newer one was applied, or one issued before an overflow) is
 * ignored and the same state object comes back.
 */
export function applySnapshot(state: SeatState, snapshot: SeatStatuses, mark: number): SeatState {
  const index = state.requests.findIndex((r) => r.id === mark);
  if (index < 0) return state;
  const at = state.requests[index].at;
  let statuses = snapshot;
  for (const b of state.buffer) if (b.n > at) statuses = withDelta(statuses, b.delta);
  return { ...without(state, state.requests.slice(index + 1)), statuses };
}

/**
 * The request failed: it no longer holds deltas back. A repair that fails leaves the lost frame lost, so `stale` comes
 * back unless another repair is still in flight (or a newer answer already replaced this one).
 */
export function abandonSnapshot(state: SeatState, mark: number): SeatState {
  const failed = state.requests.find((r) => r.id === mark);
  const rest = state.requests.filter((r) => r.id !== mark);
  const next = without(state, rest);
  return failed?.repair && !rest.some((r) => r.repair) ? { ...next, stale: true } : next;
}

/** Applies a delta to the known map at once and keeps it for the requests in flight. */
export function applyDelta(state: SeatState, delta: SeatDelta): SeatState {
  const n = state.received + 1;
  const next = { ...state, received: n, statuses: state.statuses && withDelta(state.statuses, delta) };
  if (state.requests.length === 0) return next;
  if (state.buffer.length >= BUFFER_LIMIT) return markStale(next);
  return { ...next, buffer: [...state.buffer, { n, delta }] };
}

/** Gives up the replay: every request in flight is forgotten and `stale` asks for a new one. */
export function markStale(state: SeatState): SeatState {
  return { ...state, buffer: [], requests: [], stale: true };
}

const WIRE_STATUSES: ReadonlySet<string> = new Set(['HELD', 'SOLD', 'AVAILABLE']);
const WIRE_REASONS: ReadonlySet<string> = new Set(['RELEASED', 'EXPIRED']);

/** The data of a `seats` frame, or null when it is not what the contract says. */
export function parseSeatDelta(data: string): SeatDelta | null {
  let raw: unknown;
  try {
    raw = JSON.parse(data);
  } catch {
    return null;
  }
  if (typeof raw !== 'object' || raw === null) return null;
  const { eventId, status, seats, version, reason } = raw as Record<string, unknown>;
  if (typeof eventId !== 'string' || typeof status !== 'string' || !WIRE_STATUSES.has(status)) return null;
  if (!Array.isArray(seats) || !seats.every((seat) => typeof seat === 'string')) return null;
  if (typeof version !== 'number' || !Number.isFinite(version)) return null;
  const delta: SeatDelta = { eventId, status: status as SeatDeltaStatus, seats: seats as string[], version };
  if (typeof reason === 'string' && WIRE_REASONS.has(reason)) delta.reason = reason as 'RELEASED' | 'EXPIRED';
  return delta;
}
