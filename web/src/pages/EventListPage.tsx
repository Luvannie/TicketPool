import { Link } from 'react-router';
import { eventsApi } from '../api/events';
import type { EventSummary } from '../api/types';
import { useAuth } from '../auth/useAuth';
import { describeApiError } from '../api/errors';
import { useCallback } from 'react';
import { useAsync } from '../hooks/useAsync';
import { useSessionGuard } from '../hooks/useSessionGuard';

const dateFormat = new Intl.DateTimeFormat('vi-VN', { dateStyle: 'long', timeStyle: 'short' });

function formatStart(startsAt: string): string {
  const date = new Date(startsAt);
  return Number.isNaN(date.getTime()) ? 'Không rõ thời gian' : dateFormat.format(date);
}

export function EventListView({ events }: { events: EventSummary[] }) {
  if (events.length === 0) return <p>Chưa có sự kiện nào.</p>;
  return (
    <ul className="event-list">
      {events.map((e) => (
        <li key={e.id}>
          <Link to={'/events/' + e.id}>{e.title}</Link>
          <div>{formatStart(e.startsAt)}</div>
          <div>{e.venueName}</div>
        </li>
      ))}
    </ul>
  );
}

export function EventListPage() {
  const { user } = useAuth();
  const token = user?.access_token ?? '';
  const load = useCallback((signal: AbortSignal) => eventsApi.list(token, 0, 20, signal), [token]);
  const state = useAsync(load);
  useSessionGuard(state);

  return (
    <>
      <h1>Sự kiện</h1>
      {state.status === 'loading' && <p>Đang tải…</p>}
      {state.status === 'error' && <p role="alert">{describeApiError(state.error, { notFound: 'Không tìm thấy dữ liệu.', fallback: 'Không tải được danh sách sự kiện.' })}</p>}
      {state.status === 'ready' && <EventListView events={state.data.items} />}
    </>
  );
}
