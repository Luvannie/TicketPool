import type { BookingOutcome, BookingState, BookingView } from '../api/types';
import { failureFallback, failureText, nextText, stateText } from './text';

export const DELAY_NOTICE_AFTER_MS = 180_000;

export interface Presentation {
  headline: string;
  detail: string;
  live: 'status' | 'alert';
  tone: 'progress' | 'success' | 'failure';
  terminal: boolean;
  canCancel: boolean;
  next: { label: string; to: 'event' | 'events' } | null;
  delayed: boolean;
}

type StatePresentation = Omit<Presentation, 'terminal' | 'delayed'>;

function assertNever(value: never): never {
  throw new Error('Unhandled value ' + String(value));
}

export function isTerminal(state: BookingState): boolean {
  switch (state) {
    case 'CONFIRMED':
    case 'FAILED':
    case 'EXPIRED':
    case 'CANCELLED':
      return true;
    case 'PENDING':
    case 'PAYMENT_PENDING':
    case 'CONFIRMING':
    case 'REFUNDING':
      return false;
    default:
      return assertNever(state);
  }
}

export function formatMoney(amountMinor: number, currency: string): string {
  try {
    const format = new Intl.NumberFormat('en-US', { style: 'currency', currency });
    return format.format(amountMinor / 10 ** (format.resolvedOptions().maximumFractionDigits ?? 2));
  } catch {
    return amountMinor + ' ' + currency;
  }
}

function failureDetail(code: string | null): string {
  if (code === null) return failureFallback.withoutCode;
  return Object.hasOwn(failureText, code) ? failureText[code as keyof typeof failureText] : failureFallback.withCode(code);
}

function progress(headline: string, detail: string, canCancel = false): StatePresentation {
  return { headline, detail, live: 'status', tone: 'progress', canCancel, next: null };
}

function refundingFailureDetail(code: string | null): string {
  if (code === 'PAYMENT_TIMEOUT') return stateText.REFUNDING.FAILED.paymentTimeout;
  return failureDetail(code) + ' ' + stateText.REFUNDING.FAILED.progress;
}

function refunding(view: BookingView): StatePresentation {
  const outcome: BookingOutcome = view.outcome ?? 'FAILED';
  switch (outcome) {
    case 'CANCELLED':
      return progress(stateText.REFUNDING.CANCELLED.headline, stateText.REFUNDING.CANCELLED.detail);
    case 'EXPIRED':
      return progress(stateText.REFUNDING.EXPIRED.headline, stateText.REFUNDING.EXPIRED.detail);
    case 'FAILED':
      return progress(stateText.REFUNDING.FAILED.headline, refundingFailureDetail(view.failureCode));
    default:
      return assertNever(outcome);
  }
}

function presentState(view: BookingView): StatePresentation {
  switch (view.state) {
    case 'PENDING':
      return progress(stateText.PENDING.headline, stateText.PENDING.detail(view.seats.length), true);
    case 'PAYMENT_PENDING':
      return progress(stateText.PAYMENT_PENDING.headline, stateText.PAYMENT_PENDING.detail, true);
    case 'CONFIRMING':
      return progress(stateText.CONFIRMING.headline, stateText.CONFIRMING.detail);
    case 'REFUNDING':
      return refunding(view);
    case 'CONFIRMED':
      return {
        headline: stateText.CONFIRMED.headline,
        detail: stateText.CONFIRMED.detail(view.seats.join(', '), formatMoney(view.amountMinor, view.currency), view.id),
        live: 'status',
        tone: 'success',
        canCancel: false,
        next: { label: nextText.backToEvents, to: 'events' },
      };
    case 'FAILED':
      return {
        headline: stateText.FAILED.headline,
        detail: failureDetail(view.failureCode),
        live: 'alert',
        tone: 'failure',
        canCancel: false,
        next: { label: nextText.chooseOtherSeats, to: 'event' },
      };
    case 'EXPIRED':
      return {
        headline: stateText.EXPIRED.headline,
        detail: stateText.EXPIRED.detail,
        live: 'alert',
        tone: 'failure',
        canCancel: false,
        next: { label: nextText.chooseSeatsAgain, to: 'event' },
      };
    case 'CANCELLED':
      return {
        headline: stateText.CANCELLED.headline,
        detail: stateText.CANCELLED.detail,
        live: 'status',
        tone: 'failure',
        canCancel: false,
        next: { label: nextText.backToEvent, to: 'event' },
      };
    default:
      return assertNever(view.state);
  }
}

function isDelayed(view: BookingView, serverNowMs: number): boolean {
  return (
    (view.state === 'CONFIRMING' || view.state === 'REFUNDING') &&
    serverNowMs - Date.parse(view.createdAt) > DELAY_NOTICE_AFTER_MS
  );
}

export function presentBooking(view: BookingView, serverNowMs: number): Presentation {
  const shown = presentState(view);
  const delayed = isDelayed(view, serverNowMs);
  return {
    ...shown,
    detail: delayed ? shown.detail + ' ' + stateText.delayed(view.id) : shown.detail,
    terminal: isTerminal(view.state),
    delayed,
  };
}
