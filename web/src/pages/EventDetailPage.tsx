import { useCallback, useEffect, useMemo, useReducer, useState } from 'react';
import { Link, useParams } from 'react-router';
import { ApiError } from '../api/client';
import type { PaymentTestToken } from '../api/types';
import { describeApiError, isUnauthorized } from '../api/errors';
import { eventsApi } from '../api/events';
import { inventoryApi } from '../api/inventory';
import { useAuth } from '../auth/useAuth';
import { BookingPanel } from '../booking/BookingPanel';
import { idempotencyStore } from '../booking/idempotencyKeys';
import { DEFAULT_PAYMENT_TOKEN } from '../booking/paymentModes';
import { emptySelection, selectionReducer } from '../booking/seatSelection';
import { panelText } from '../booking/text';
import { useCreateBooking } from '../booking/useCreateBooking';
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
  return <EventScreen key={id} id={id} />;
}

function EventScreen({ id }: { id: string }) {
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
  const state = useAsync(load, id);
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
  const [paymentToken, setPaymentToken] = useState<PaymentTestToken>(DEFAULT_PAYMENT_TOKEN);
  const create = useCreateBooking(id);
  const { pruningSuspended } = create;
  const [createdBookingId] = useState(() => idempotencyStore.createdFor(id));
  useEffect(() => {
    if (available && !pruningSuspended) dispatch({ type: 'prune', available });
  }, [available, pruningSuspended]);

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
  const seatsFailed = seats.error !== undefined && !isUnauthorized(seats.error);
  const notOpen = seatsFailed && !seats.data && isNotOpen(seats.error);
  const refreshNotice = seatsFailed && !notOpen ? 'Không cập nhật được trạng thái ghế.' : undefined;
  return (
    <>
      <h1>{event.title}</h1>
      <p>{event.venue.name}</p>
      <p>{seatTotal} ghế</p>
      {counts && <p>{counts.available} ghế trống</p>}
      {notOpen && <p role="status">Chưa mở bán.</p>}
      <SeatLegend showUnknown={!counts || counts.unknown > 0} />
      <SeatMap
        layout={layout}
        statuses={statuses}
        selected={selected}
        onToggle={(seat) => dispatch({ type: 'toggle', seat })}
      />
      {!notOpen && createdBookingId !== null && (
        <p>
          {panelText.created} <Link to={'/bookings/' + encodeURIComponent(createdBookingId)}>{panelText.createdLink}</Link>
        </p>
      )}
      {!notOpen && (
        <BookingPanel
          eventId={id}
          selection={selection}
          paymentToken={paymentToken}
          onPaymentTokenChange={setPaymentToken}
          createState={create.state}
          unresolved={create.unresolved}
          onSubmit={(body) => void create.submit(body)}
          extraNotice={refreshNotice}
        />
      )}
    </>
  );
}
