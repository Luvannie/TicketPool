import { useCallback, useEffect, useRef, useState } from 'react';
import { useNavigate } from 'react-router';
import { bookingApi } from '../api/booking';
import type { BookingState, BookingView, CreateBookingBody } from '../api/types';
import { useAuth } from '../auth/useAuth';
import type { AsyncState } from '../hooks/useAsync';
import { useSessionGuard } from '../hooks/useSessionGuard';
import { isOutcomeUnknown, toBookingProblem, type BookingProblem } from './bookingErrors';
import { idempotencyStore } from './idempotencyKeys';

export type CreateState =
  | { status: 'idle' }
  | { status: 'submitting' }
  | { status: 'failed'; problem: BookingProblem; cause: unknown };

export interface CreateBooking {
  /** While `unresolved` is set the argument is ignored and the unresolved request is sent again. */
  submit: (body: CreateBookingBody) => Promise<void>;
  state: CreateState;
  /** The request of this event that was sent and has no known result: the only request that can be sent. */
  unresolved: CreateBookingBody | null;
  /**
   * True while the seats the request names must stay selected: a request is running, its outcome is unknown, or it was
   * accepted and the page is on its way to the booking (the hold of those seats is the user's own, not a loss).
   */
  pruningSuspended: boolean;
}

const IDLE: CreateState = { status: 'idle' };
const SUBMITTING: CreateState = { status: 'submitting' };
const DEAD_ON_ARRIVAL: ReadonlySet<BookingState> = new Set(['FAILED', 'EXPIRED', 'CANCELLED']);

export function useCreateBooking(eventId: string): CreateBooking {
  const { user } = useAuth();
  const token = user?.access_token ?? '';
  const navigate = useNavigate();
  const [state, setState] = useState<CreateState>(IDLE);
  const [unresolved, setUnresolved] = useState(() => idempotencyStore.unresolvedFor(eventId));
  const [leaving, setLeaving] = useState(false);
  const inFlight = useRef(false);
  const mounted = useRef(true);
  useEffect(() => {
    mounted.current = true;
    return () => {
      mounted.current = false;
    };
  }, []);

  const submit = useCallback(
    async (requested: CreateBookingBody): Promise<void> => {
      if (inFlight.current) return;
      const frozen = idempotencyStore.unresolvedFor(eventId);
      const body = frozen ?? { eventId: requested.eventId, seats: [...requested.seats], paymentToken: requested.paymentToken };
      inFlight.current = true;
      setState(SUBMITTING);
      let booking: BookingView;
      try {
        booking = (await bookingApi.create(token, body, idempotencyStore.keyFor(body))).value;
        if (frozen === null && DEAD_ON_ARRIVAL.has(booking.state)) {
          idempotencyStore.forget(body);
          if (!mounted.current) return;
          booking = (await bookingApi.create(token, body, idempotencyStore.keyFor(body))).value;
        }
      } catch (error) {
        if (!isOutcomeUnknown(error, frozen !== null)) idempotencyStore.forget(body);
        if (mounted.current) {
          setUnresolved(idempotencyStore.unresolvedFor(eventId));
          setState({ status: 'failed', problem: toBookingProblem(error, 'create'), cause: error });
        }
        return;
      } finally {
        inFlight.current = false;
      }
      idempotencyStore.attach(body, booking.id);
      if (!mounted.current) return;
      setLeaving(true);
      setUnresolved(null);
      setState(IDLE);
      void navigate('/bookings/' + encodeURIComponent(booking.id));
    },
    [eventId, token, navigate],
  );

  const guarded: AsyncState<unknown> =
    state.status === 'failed' ? { status: 'error', error: state.cause } : { status: 'loading' };
  useSessionGuard(guarded);

  const pruningSuspended = state.status === 'submitting' || unresolved !== null || leaving;
  return { submit, state, unresolved, pruningSuspended };
}
