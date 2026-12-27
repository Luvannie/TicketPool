import { useCallback, useEffect, useRef, useState } from 'react';
import { useNavigate } from 'react-router';
import { bookingApi } from '../api/booking';
import type { BookingState, BookingView, CreateBookingBody } from '../api/types';
import { useAuth } from '../auth/useAuth';
import type { AsyncState } from '../hooks/useAsync';
import { useSessionGuard } from '../hooks/useSessionGuard';
import { toBookingProblem, type BookingProblem } from './bookingErrors';
import { idempotencyStore } from './idempotencyKeys';

export type CreateState =
  | { status: 'idle' }
  | { status: 'submitting' }
  | { status: 'failed'; problem: BookingProblem; cause: unknown };

export interface CreateBooking {
  submit: (body: CreateBookingBody) => Promise<void>;
  retry: () => Promise<void>;
  reset: () => void;
  state: CreateState;
  /** True while the seats the request names must stay selected: a request is running or its outcome is unknown. */
  pruningSuspended: boolean;
}

const IDLE: CreateState = { status: 'idle' };
const SUBMITTING: CreateState = { status: 'submitting' };
const DEAD_ON_ARRIVAL: ReadonlySet<BookingState> = new Set(['FAILED', 'EXPIRED', 'CANCELLED']);

export function useCreateBooking(): CreateBooking {
  const { user } = useAuth();
  const token = user?.access_token ?? '';
  const navigate = useNavigate();
  const [state, setState] = useState<CreateState>(IDLE);
  const inFlight = useRef(false);
  const frozen = useRef<CreateBookingBody | null>(null);
  const mounted = useRef(true);
  const generation = useRef(0);
  useEffect(() => {
    mounted.current = true;
    return () => {
      mounted.current = false;
    };
  }, []);

  const send = useCallback(
    async (next: CreateBookingBody | null): Promise<void> => {
      if (inFlight.current) return;
      if (next !== null) frozen.current = { eventId: next.eventId, seats: [...next.seats], paymentToken: next.paymentToken };
      const body = frozen.current;
      if (body === null) return;
      inFlight.current = true;
      const mine = ++generation.current;
      const current = () => mounted.current && generation.current === mine;
      setState(SUBMITTING);
      let booking: BookingView;
      try {
        booking = (await bookingApi.create(token, body, idempotencyStore.keyFor(body))).value;
        if (DEAD_ON_ARRIVAL.has(booking.state)) {
          idempotencyStore.forget(body);
          if (!current()) return;
          booking = (await bookingApi.create(token, body, idempotencyStore.keyFor(body))).value;
        }
      } catch (error) {
        const problem = toBookingProblem(error, 'create');
        if (!problem.keepKey) idempotencyStore.forget(body);
        if (current()) setState({ status: 'failed', problem, cause: error });
        return;
      } finally {
        if (generation.current === mine) inFlight.current = false;
      }
      idempotencyStore.attach(body, booking.id);
      if (!current()) return;
      setState(IDLE);
      void navigate('/bookings/' + encodeURIComponent(booking.id));
    },
    [token, navigate],
  );

  const submit = useCallback((body: CreateBookingBody) => send(body), [send]);
  const retry = useCallback(() => send(null), [send]);
  const reset = useCallback(() => {
    generation.current++;
    inFlight.current = false;
    frozen.current = null;
    setState(IDLE);
  }, []);

  const guarded: AsyncState<unknown> =
    state.status === 'failed' ? { status: 'error', error: state.cause } : { status: 'loading' };
  useSessionGuard(guarded);

  const pruningSuspended = state.status === 'submitting' || (state.status === 'failed' && state.problem.keepKey);
  return { submit, retry, reset, state, pruningSuspended };
}
