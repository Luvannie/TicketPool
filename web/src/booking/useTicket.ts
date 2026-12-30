import { useCallback, useEffect, useState } from 'react';
import { ApiError } from '../api/client';
import { notificationApi } from '../api/notifications';
import type { TicketView } from '../api/types';
import { useAuth } from '../auth/useAuth';
import { usePolling } from '../hooks/usePolling';
import { useSessionGuard } from '../hooks/useSessionGuard';

const TICKET_POLL_MS = 2_000;
const TICKET_WAIT_MS = 30_000;

/** The ticket appears shortly after the booking is confirmed, so a 404 is "not yet" here, not an end. */
const isFinal = (error: unknown) => error instanceof ApiError && error.status < 500 && error.status !== 404;

export function useTicket(bookingId: string): { ticket: TicketView | undefined; gaveUp: boolean } {
  const { user } = useAuth();
  const token = user?.access_token ?? '';
  const [timedOut, setTimedOut] = useState(false);
  useEffect(() => {
    const timer = setTimeout(() => setTimedOut(true), TICKET_WAIT_MS);
    return () => clearTimeout(timer);
  }, []);

  const load = useCallback((signal: AbortSignal) => notificationApi.ticket(token, bookingId, signal), [token, bookingId]);
  const { data, error } = usePolling(load, TICKET_POLL_MS, bookingId, {
    stopWhen: (polled) => polled.data !== undefined || timedOut || isFinal(polled.error),
  });
  useSessionGuard(error === undefined ? { status: 'loading' } : { status: 'error', error });

  return { ticket: data, gaveUp: data === undefined && (timedOut || isFinal(error)) };
}
