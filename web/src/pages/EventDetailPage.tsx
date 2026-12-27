import { useCallback, useEffect, useMemo, useReducer } from 'react';
import { useParams } from 'react-router';
import { ApiError } from '../api/client';
import { describeApiError, isUnauthorized } from '../api/errors';
import { eventsApi } from '../api/events';
import { inventoryApi } from '../api/inventory';
import { useAuth } from '../auth/useAuth';
import { emptySelection, selectionReducer } from '../booking/seatSelection';
import { SelectionSummary } from '../booking/SelectionSummary';
import { SeatLegend } from '../components/SeatLegend';
import { SeatMap } from '../components/SeatMap';
import { countStatuses, statusesFromSnapshot } from '../components/seatStatus';
import { useAsync, type AsyncState } from '../hooks/useAsync';
import { usePolling } from '../hooks/usePolling';
import { useSessionGuard } from '../hooks/useSessionGuard';

const POLL_INTERVAL_MS = 5000;

function isNotOpen(error: unknown): boolean {
  return error instanceof ApiError && error.status === 404 && error.body?.code === 'EVENT_NOT_OPEN';
}

export function EventDetailPage() {
  const { id = '' } = useParams();
  const { user } = useAuth();
  const token = user?.access_token ?? '';
  const load = useCallback(
    async (signal: AbortSignal) => {
      const [event, layout] = await Promise.all([
        eventsApi.get(token, id, signal),
        eventsApi.layout(token, id, signal),
      ]);
      return { event, layout };
    },
    [token, id],
  );
  const state = useAsync(load);
  useSessionGuard(state);

  const loadSeats = useCallback((signal: AbortSignal) => inventoryApi.snapshot(token, id, signal), [token, id]);
  const seats = usePolling(loadSeats, POLL_INTERVAL_MS, id);
  const seatsState: AsyncState<unknown> =
    seats.error === undefined ? { status: 'loading' } : { status: 'error', error: seats.error };
  useSessionGuard(seatsState);
  const statuses = useMemo(() => (seats.data ? statusesFromSnapshot(seats.data) : undefined), [seats.data]);

  const [selection, dispatch] = useReducer(selectionReducer, emptySelection);
  const selected = useMemo(() => new Set(selection.seats), [selection.seats]);
  const available = useMemo(
    () => (statuses ? new Set(Object.keys(statuses).filter((key) => statuses[key] === 'available')) : undefined),
    [statuses],
  );
  useEffect(() => {
    dispatch({ type: 'clear' });
  }, [id]);
  useEffect(() => {
    if (available) dispatch({ type: 'prune', available });
  }, [available]);

  if (state.status === 'loading') return <p>Đang tải…</p>;
  if (state.status === 'error') {
    return (
      <p role="alert">
        {describeApiError(state.error, { notFound: 'Không tìm thấy sự kiện.', fallback: 'Không tải được sự kiện.' })}
      </p>
    );
  }

  const { event, layout } = state.data;
  const seatTotal = layout.sections.reduce((n, s) => n + s.rows.reduce((m, r) => m + r.seatCount, 0), 0);
  const counts = statuses ? countStatuses(statuses) : undefined;
  let seatNotice: string | undefined;
  if (seats.error !== undefined && !isUnauthorized(seats.error)) {
    seatNotice =
      !seats.data && isNotOpen(seats.error) ? 'Chưa mở bán.' : 'Không cập nhật được trạng thái ghế.';
  }
  return (
    <>
      <h1>{event.title}</h1>
      <p>{event.venue.name}</p>
      <p>{seatTotal} ghế</p>
      {counts && <p>{counts.available} ghế trống</p>}
      {seatNotice && <p role="status">{seatNotice}</p>}
      <SeatLegend showUnknown={!counts || counts.unknown > 0} />
      <SelectionSummary selection={selection} />
      <SeatMap
        layout={layout}
        statuses={statuses}
        selected={selected}
        onToggle={(seat) => dispatch({ type: 'toggle', seat })}
      />
    </>
  );
}
