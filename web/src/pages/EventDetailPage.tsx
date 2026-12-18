import { useParams } from 'react-router';
import { eventsApi } from '../api/events';
import { ApiError } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import { SeatMap } from '../components/SeatMap';
import { useAsync } from '../hooks/useAsync';

export function EventDetailPage() {
  const { id = '' } = useParams();
  const { user } = useAuth();
  const token = user?.access_token ?? '';
  const state = useAsync(
    async (signal) => {
      const [event, layout] = await Promise.all([
        eventsApi.get(token, id, signal),
        eventsApi.layout(token, id, signal),
      ]);
      return { event, layout };
    },
    [token, id],
  );

  if (state.status === 'loading') return <p>Đang tải…</p>;
  if (state.status === 'error') {
    const notFound = state.error instanceof ApiError && state.error.status === 404;
    return <p role="alert">{notFound ? 'Không tìm thấy sự kiện.' : 'Không tải được sự kiện.'}</p>;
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
