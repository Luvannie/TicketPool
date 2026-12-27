import { ApiError } from '../api/client';
import { problemText } from './text';

export type ProblemKind =
  | 'network'
  | 'server'
  | 'rejected'
  | 'session'
  | 'forbidden'
  | 'not-found'
  | 'not-cancellable'
  | 'key-conflict';

export type BookingOperation = 'create' | 'load' | 'cancel';

export interface BookingProblem {
  kind: ProblemKind;
  text: string;
  keepKey: boolean;
}

/** keepKey: the server may have seen the request, so a retry must reuse the Idempotency-Key. */
export function toBookingProblem(error: unknown, operation: BookingOperation): BookingProblem {
  if (!(error instanceof ApiError)) return { kind: 'network', text: problemText.uncertain[operation], keepKey: true };
  const { status } = error;
  if (status >= 500) return { kind: 'server', text: problemText.uncertain[operation], keepKey: true };
  if (status === 401) return { kind: 'session', text: '', keepKey: true };
  if (status === 403) return { kind: 'forbidden', text: problemText.forbidden, keepKey: true };
  if (status === 404) return { kind: 'not-found', text: problemText.notFound, keepKey: true };
  if (status === 409) return { kind: 'not-cancellable', text: problemText.notCancellable, keepKey: true };
  if (status === 422) return { kind: 'key-conflict', text: problemText.generic, keepKey: false };
  if (status === 400) return { kind: 'rejected', text: problemText.rejected, keepKey: false };
  return { kind: 'rejected', text: problemText.generic, keepKey: false };
}
