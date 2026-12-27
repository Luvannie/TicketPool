import { useCallback, useEffect, useRef, useState } from 'react';
import { bookingApi } from '../api/booking';
import { useAuth } from '../auth/useAuth';
import type { AsyncState } from '../hooks/useAsync';
import { useSessionGuard } from '../hooks/useSessionGuard';
import { toBookingProblem, type BookingProblem } from './bookingErrors';

export type CancelState = 'idle' | 'cancelling' | { failed: BookingProblem; cause: unknown };

export interface CancelBooking {
  cancel: () => Promise<void>;
  state: CancelState;
}

export function useCancelBooking(id: string, onDone: () => void): CancelBooking {
  const { user } = useAuth();
  const token = user?.access_token ?? '';
  const [stored, setStored] = useState<{ id: string; state: CancelState }>({ id, state: 'idle' });
  const inFlight = useRef(false);
  const onDoneRef = useRef(onDone);
  useEffect(() => {
    onDoneRef.current = onDone;
  });

  const cancel = useCallback(async (): Promise<void> => {
    if (inFlight.current) return;
    inFlight.current = true;
    setStored({ id, state: 'cancelling' });
    try {
      await bookingApi.cancel(token, id);
    } catch (error) {
      const problem = toBookingProblem(error, 'cancel');
      setStored({ id, state: { failed: problem, cause: error } });
      if (problem.kind === 'not-cancellable') onDoneRef.current();
      return;
    } finally {
      inFlight.current = false;
    }
    setStored({ id, state: 'idle' });
    onDoneRef.current();
  }, [token, id]);

  const state = stored.id === id ? stored.state : 'idle';
  const guarded: AsyncState<unknown> =
    typeof state === 'object' ? { status: 'error', error: state.cause } : { status: 'loading' };
  useSessionGuard(guarded);

  return { cancel, state };
}
