import { useCallback } from 'react';
import { useParams } from 'react-router';
import { eventsApi } from '../api/events';
import { describeApiError } from '../api/errors';
import { useAuth } from '../auth/useAuth';
import { SeatMap } from '../components/SeatMap';
import { useAsync } from '../hooks/useAsync';
import { useSessionGuard } from '../hooks/useSessionGuard';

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
  return (
    <>
      <h1>{event.title}</h1>
      <p>{event.venue.name}</p>
      <p>{seatTotal} ghế</p>
      <SeatMap layout={layout} />
    </>
  );
}
