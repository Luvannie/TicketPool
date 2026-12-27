import { useCallback, useEffect, useRef, useState } from 'react';
import type { SeatDelta, SeatSnapshot } from '../api/types';
import { ApiError } from '../api/client';
import { isUnauthorized } from '../api/errors';
import { inventoryApi } from '../api/inventory';
import { useAuth } from '../auth/useAuth';
import { statusesFromSnapshot } from '../components/seatStatus';
import { usePolling } from '../hooks/usePolling';
import {
  abandonSnapshot,
  applyDelta,
  applySnapshot,
  beginSnapshot,
  emptySeatState,
  markStale,
  type SeatState,
  type SeatStatuses,
} from './seatState';
import { useSeatStream } from './useSeatStream';

const POLL_INTERVAL_MS = 5000;
/** While the stream is live, or the page is hidden and has no stream, the snapshot is only a check: 60 s bounds how stale it gets. */
const SLOW_POLL_INTERVAL_MS = 60_000;
/** After the server ended a stream at the token expiry, the next one must be live again within this time. */
const REJOIN_GRACE_MS = 3000;
/** A stream that has not said `ready` after this long is not coming up soon: from then on the page says it is polling. */
export const CONNECT_GRACE_MS = 4000;

/**
 * `connecting` claims nothing: the stream is being opened, the event is not open for sale so there is nothing to follow, or
 * the page is hidden and holds no stream.
 */
export type SeatMapMode = 'connecting' | 'live' | 'polling';

type Phase = 'connecting' | 'polling' | 'live' | 'rejoining' | 'paused';

const pageIsVisible = () => document.visibilityState === 'visible';

const isNotFound = (error: unknown) => error instanceof ApiError && error.status === 404;

export interface SeatMap {
  statuses: SeatStatuses | undefined;
  mode: SeatMapMode;
  error: unknown;
  refresh: () => void;
}

/**
 * The seat map of one event. Mount it once per event (the page keys it by event id). Snapshots come from the REST endpoint,
 * every 5 s while the stream is down and every 60 s while it is live; the stream only adds deltas on top (ADR 0012 D2).
 * The stream is open only while the page is visible: every open stream holds one of the browser's six connections per
 * origin, so a hidden tab gives its connection back and polls every 60 s, and a tab that comes back takes a snapshot at once
 * and opens a new stream. Sign-out on a 401 stays with the caller, which reads `error`: nothing here ends the session.
 */
export function useSeatMap(eventId: string): SeatMap {
  const { user } = useAuth();
  const token = user?.access_token ?? '';
  const expiresAtSeconds = user?.expires_at;
  const [visible, setVisible] = useState(pageIsVisible);
  const [stored, setPhase] = useState<Phase>('connecting');
  const phase: Phase = visible ? stored : 'paused';
  /** The check-poll error that a frame has already answered; a later failure is another object and shows again. */
  const [answered, setAnswered] = useState<unknown>(undefined);
  const [statuses, setStatuses] = useState<SeatStatuses | undefined>(undefined);
  const state = useRef<SeatState>(emptySeatState);
  /** 0 while no stream is ready; otherwise the number of the ready stream, so a snapshot knows which one it followed. */
  const session = useRef(0);
  const sessions = useRef(0);

  const publish = useCallback((next: SeatState) => {
    const previous = state.current;
    state.current = next;
    if (next.statuses !== previous.statuses) setStatuses(next.statuses);
  }, []);

  const load = useCallback(
    async (signal: AbortSignal) => {
      const begun = beginSnapshot(state.current);
      publish(begun.state);
      const followedReady = session.current;
      let snapshot: SeatSnapshot;
      try {
        snapshot = await inventoryApi.snapshot(token, eventId, signal);
      } catch (error) {
        publish(abandonSnapshot(state.current, begun.mark));
        throw error;
      }
      if (signal.aborted) {
        publish(abandonSnapshot(state.current, begun.mark));
        return snapshot;
      }
      const next = applySnapshot(state.current, statusesFromSnapshot(snapshot), begun.mark);
      if (next !== state.current) {
        publish(next);
        if (followedReady !== 0 && followedReady === session.current) setPhase('live');
      }
      return snapshot;
    },
    [token, eventId, publish],
  );
  const streamUp = phase === 'live' || phase === 'rejoining';
  const polled = usePolling(load, streamUp || phase === 'paused' ? SLOW_POLL_INTERVAL_MS : POLL_INTERVAL_MS, eventId);
  const { refresh } = polled;

  const shown = useRef(visible);
  useEffect(() => {
    const onChange = () => {
      const now = pageIsVisible();
      if (now === shown.current) return;
      shown.current = now;
      setVisible(now);
      if (now) {
        setPhase('connecting');
        refresh();
      } else {
        session.current = 0;
      }
    };
    document.addEventListener('visibilitychange', onChange);
    return () => document.removeEventListener('visibilitychange', onChange);
  }, [refresh]);

  useSeatStream(
    eventId,
    visible,
    { value: token, expiresAtSeconds },
    {
      onReady: () => {
        session.current = ++sessions.current;
        refresh();
      },
      onDelta: (delta: SeatDelta) => {
        const next = applyDelta(state.current, delta);
        publish(next);
        if (next.stale) refresh();
      },
      onAlive: () => {
        if (state.current.stale) {
          refresh();
          return;
        }
        if (phase === 'live' && !isUnauthorized(polled.error)) setAnswered(polled.error);
      },
      onUnreadable: () => {
        publish(markStale(state.current));
        refresh();
      },
      onEnd: (how) => {
        session.current = 0;
        setPhase((current) => (how === 'rejoin' && current === 'live' ? 'rejoining' : 'polling'));
      },
    },
  );

  useEffect(() => {
    const grace = phase === 'connecting' ? CONNECT_GRACE_MS : phase === 'rejoining' ? REJOIN_GRACE_MS : undefined;
    if (grace === undefined) return;
    const timer = setTimeout(() => {
      if (phase === 'connecting' && session.current !== 0) return;
      setPhase('polling');
    }, grace);
    return () => clearTimeout(timer);
  }, [phase]);

  const mode: SeatMapMode =
    streamUp ? 'live' : phase === 'connecting' || phase === 'paused' || isNotFound(polled.error) ? 'connecting' : 'polling';
  return { statuses, mode, error: polled.error === answered ? undefined : polled.error, refresh };
}
