import { useCallback, useEffect, useRef, useState } from 'react';
import type { SeatDelta, SeatSnapshot } from '../api/types';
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
/** While the stream is live the snapshot is only a check: it bounds how long a stalled Kafka consumer can hide a change. */
const LIVE_POLL_INTERVAL_MS = 60_000;
/** After the server ended a stream at the token expiry, the next one must be live again within this time. */
const REJOIN_GRACE_MS = 3000;

export type SeatMapMode = 'live' | 'polling';

type Phase = 'polling' | 'live' | 'rejoining';

export interface SeatMap {
  statuses: SeatStatuses | undefined;
  mode: SeatMapMode;
  error: unknown;
  refresh: () => void;
}

/**
 * The seat map of one event. Mount it once per event (the page keys it by event id). Snapshots come from the REST endpoint,
 * every 5 s while the stream is down and every 60 s while it is live; the stream only adds deltas on top (ADR 0012 D2).
 * Sign-out on a 401 stays with the caller, which reads `error`: nothing here ends the session.
 */
export function useSeatMap(eventId: string): SeatMap {
  const { user } = useAuth();
  const token = user?.access_token ?? '';
  const expiresAtSeconds = user?.expires_at;
  const [phase, setPhase] = useState<Phase>('polling');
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
  const polled = usePolling(load, phase === 'polling' ? POLL_INTERVAL_MS : LIVE_POLL_INTERVAL_MS, eventId);
  const { refresh } = polled;

  useSeatStream(
    eventId,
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
    if (phase !== 'rejoining') return;
    const timer = setTimeout(() => setPhase('polling'), REJOIN_GRACE_MS);
    return () => clearTimeout(timer);
  }, [phase]);

  return { statuses, mode: phase === 'polling' ? 'polling' : 'live', error: polled.error, refresh };
}
