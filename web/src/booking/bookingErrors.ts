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

const SAYS_NOTHING_OF_EARLIER_POST: ReadonlySet<number> = new Set([401, 403, 429]);

/** keepKey: the server may have processed the request and its outcome is unknown, so only the same request may follow. */
export function toBookingProblem(error: unknown, operation: BookingOperation): BookingProblem {
  if (!(error instanceof ApiError)) return { kind: 'network', text: problemText.uncertain[operation], keepKey: true };
  const { status } = error;
  if (status >= 500 || status === 408) return { kind: 'server', text: problemText.uncertain[operation], keepKey: true };
  if (status === 401) return { kind: 'session', text: '', keepKey: false };
  if (status === 403) return { kind: 'forbidden', text: problemText.forbidden, keepKey: false };
  if (status === 404) return { kind: 'not-found', text: problemText.notFound, keepKey: false };
  if (status === 409) return { kind: 'not-cancellable', text: problemText.notCancellable, keepKey: false };
  if (status === 422) return { kind: 'key-conflict', text: problemText.generic, keepKey: false };
  if (status === 400) return { kind: 'rejected', text: problemText.rejected, keepKey: false };
  return { kind: 'rejected', text: problemText.generic, keepKey: false };
}

/** A resend that is turned away by the session or a rate limit says nothing about the POST before it. */
export function isOutcomeUnknown(error: unknown, resending: boolean): boolean {
  if (toBookingProblem(error, 'create').keepKey) return true;
  return resending && error instanceof ApiError && SAYS_NOTHING_OF_EARLIER_POST.has(error.status);
}
