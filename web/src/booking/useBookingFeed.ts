import { useCallback } from 'react';
import { bookingApi } from '../api/booking';
import type { Timed } from '../api/client';
import type { BookingView } from '../api/types';
import { useAuth } from '../auth/useAuth';
import type { AsyncState } from '../hooks/useAsync';
import { usePolling, type PollState, type Polled } from '../hooks/usePolling';
import { useSessionGuard } from '../hooks/useSessionGuard';
import { isPermanentLoadError } from './bookingErrors';
import { estimateSkewMs } from './countdown';
import { pollDelayMs } from './pollInterval';
import { isTerminal } from './presentBooking';

export interface BookingFeed {
  booking: BookingView | undefined;
  error: unknown;
  skewMs: number;
  refresh: () => void;
}

function stopPolling({ data, error }: Polled<Timed<BookingView>>): boolean {
  return (data !== undefined && isTerminal(data.value.state)) || isPermanentLoadError(error);
}

function delayMs({ failures, data }: PollState<Timed<BookingView>>): number {
  if (data === undefined) return pollDelayMs(0, failures);
  const serverNowMs = Date.now() + estimateSkewMs(data.serverTimeMs, data.receivedAtMs);
  return pollDelayMs(serverNowMs - Date.parse(data.value.createdAt), failures);
}

export function useBookingFeed(id: string): BookingFeed {
  const { user } = useAuth();
  const token = user?.access_token ?? '';
  const load = useCallback((signal: AbortSignal) => bookingApi.get(token, id, signal), [token, id]);
  const polled = usePolling(load, delayMs, id, { stopWhen: stopPolling });

  const skewMs = polled.data ? estimateSkewMs(polled.data.serverTimeMs, polled.data.receivedAtMs) : 0;

  const guarded: AsyncState<unknown> =
    polled.error === undefined ? { status: 'loading' } : { status: 'error', error: polled.error };
  useSessionGuard(guarded);

  return { booking: polled.data?.value, error: polled.error, skewMs, refresh: polled.refresh };
}
