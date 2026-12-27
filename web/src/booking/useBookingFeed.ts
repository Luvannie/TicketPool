import { useCallback, useState } from 'react';
import { bookingApi } from '../api/booking';
import { ApiError, type Timed } from '../api/client';
import type { BookingView } from '../api/types';
import { useAuth } from '../auth/useAuth';
import type { AsyncState } from '../hooks/useAsync';
import { usePolling, type Polled } from '../hooks/usePolling';
import { useSessionGuard } from '../hooks/useSessionGuard';
import { estimateSkewMs } from './countdown';
import { pollIntervalMs } from './pollInterval';
import { isTerminal } from './presentBooking';

export interface BookingFeed {
  booking: BookingView | undefined;
  error: unknown;
  skewMs: number;
  refresh: () => void;
}

const FIRST_POLL_MS = 1000;

function stopPolling({ data, error }: Polled<Timed<BookingView>>): boolean {
  return (data !== undefined && isTerminal(data.value.state)) || (error instanceof ApiError && error.status === 404);
}

export function useBookingFeed(id: string): BookingFeed {
  const { user } = useAuth();
  const token = user?.access_token ?? '';
  const load = useCallback((signal: AbortSignal) => bookingApi.get(token, id, signal), [token, id]);
  const [intervalMs, setIntervalMs] = useState(FIRST_POLL_MS);
  const polled = usePolling(load, intervalMs, id, { stopWhen: stopPolling });

  const skewMs = polled.data ? estimateSkewMs(polled.data.serverTimeMs, polled.data.receivedAtMs) : 0;
  const wantedMs = polled.data
    ? pollIntervalMs(polled.data.receivedAtMs + skewMs - Date.parse(polled.data.value.createdAt))
    : FIRST_POLL_MS;
  if (wantedMs !== intervalMs) setIntervalMs(wantedMs);

  const guarded: AsyncState<unknown> =
    polled.error === undefined ? { status: 'loading' } : { status: 'error', error: polled.error };
  useSessionGuard(guarded);

  return { booking: polled.data?.value, error: polled.error, skewMs, refresh: polled.refresh };
}
