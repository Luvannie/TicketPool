import type { Timed } from '../api/client';
import type { BookingView, CreateBookingBody } from '../api/types';

export const EVENT_ID = 'e0000000-0000-4000-8000-000000000001';
export const BOOKING_ID = 'a04a11f9-a58f-4f5c-9976-56403dcdfc7e';
export const SLOW_BOOKING_ID = 'ee6949e5-f366-4576-b8f3-4f877af5692b';
export const FAILED_BOOKING_ID = '3aedf436-4ba3-4074-8d61-a16c84f96c77';
export const IDEMPOTENCY_KEY = '5b0f4d1e-0f6f-4a53-8a2c-7f3a2b9c1d10';
export const CREATED_AT = '2026-12-27T03:58:16.896531Z';
export const CONFIRMED_HOLD_EXPIRES_AT = '2026-12-27T04:08:17.042113Z';
export const SLOW_HOLD_EXPIRES_AT = '2026-12-27T04:08:19.612345Z';

export const CREATE_BODY: CreateBookingBody = { eventId: EVENT_ID, seats: ['C:4:13'], paymentToken: 'test_ok' };

// Wire lines measured through the gateway while the plan was written (F7 to F10). holdExpiresAt did not exist
// then: it is added by hand (null before the hold succeeded, an instant after), as the Task 1 notes of ADR 0011 describe.
export const PENDING_WIRE =
  '{"id":"a04a11f9-a58f-4f5c-9976-56403dcdfc7e","eventId":"e0000000-0000-4000-8000-000000000001","seats":["C:4:13"],"state":"PENDING","outcome":null,"failureCode":null,"holdExpiresAt":null,"amountMinor":2500,"currency":"USD","createdAt":"2026-12-27T03:58:16.896531Z","updatedAt":"2026-12-27T03:58:16.896531Z"}';
export const CONFIRMED_WIRE =
  '{"id":"a04a11f9-a58f-4f5c-9976-56403dcdfc7e","eventId":"e0000000-0000-4000-8000-000000000001","seats":["C:4:13"],"state":"CONFIRMED","outcome":null,"failureCode":null,"holdExpiresAt":"2026-12-27T04:08:17.042113Z","amountMinor":2500,"currency":"USD","createdAt":"2026-12-27T03:58:16.896531Z","updatedAt":"2026-12-27T03:58:18.236753Z"}';
export const PAYMENT_PENDING_WIRE =
  '{"id":"ee6949e5-f366-4576-b8f3-4f877af5692b","eventId":"e0000000-0000-4000-8000-000000000001","seats":["C:4:14"],"state":"PAYMENT_PENDING","outcome":null,"failureCode":null,"holdExpiresAt":"2026-12-27T04:08:19.612345Z","amountMinor":2500,"currency":"USD","createdAt":"2026-12-27T03:58:19.451165Z","updatedAt":"2026-12-27T03:58:19.751640Z"}';
export const CANCEL_WIRE =
  '{"id":"ee6949e5-f366-4576-b8f3-4f877af5692b","eventId":"e0000000-0000-4000-8000-000000000001","seats":["C:4:14"],"state":"REFUNDING","outcome":"CANCELLED","failureCode":null,"holdExpiresAt":"2026-12-27T04:08:19.612345Z","amountMinor":2500,"currency":"USD","createdAt":"2026-12-27T03:58:19.451165Z","updatedAt":"2026-12-27T03:58:21.745845Z"}';
export const CANCELLED_WIRE =
  '{"id":"ee6949e5-f366-4576-b8f3-4f877af5692b","eventId":"e0000000-0000-4000-8000-000000000001","seats":["C:4:14"],"state":"CANCELLED","outcome":null,"failureCode":null,"holdExpiresAt":"2026-12-27T04:08:19.612345Z","amountMinor":2500,"currency":"USD","createdAt":"2026-12-27T03:58:19.451165Z","updatedAt":"2026-12-27T03:58:22.082761Z"}';
export const FAILED_WIRE =
  '{"id":"3aedf436-4ba3-4074-8d61-a16c84f96c77","eventId":"e0000000-0000-4000-8000-000000000001","seats":["C:4:14"],"state":"FAILED","outcome":null,"failureCode":"SEAT_ALREADY_HELD","holdExpiresAt":null,"amountMinor":2500,"currency":"USD","createdAt":"2026-12-27T03:58:20.670670Z","updatedAt":"2026-12-27T03:58:20.963412Z"}';

export const PROBLEM_400 =
  '{"detail":"The Idempotency-Key header is required","status":400,"title":"Bad Request","code":"INVALID_BOOKING_REQUEST"}';
export const PROBLEM_404 = '{"detail":"No such booking","status":404,"title":"Not Found","code":"BOOKING_NOT_FOUND"}';
export const PROBLEM_409 =
  '{"detail":"This booking can no longer be cancelled","status":409,"title":"Conflict","code":"BOOKING_NOT_CANCELLABLE"}';
export const PROBLEM_422 =
  '{"detail":"This Idempotency-Key was already used with a different request body","status":422,"title":"Unprocessable Content","code":"IDEMPOTENCY_KEY_REUSED"}';

export function bookingView(overrides: Partial<BookingView> = {}): BookingView {
  return {
    id: BOOKING_ID,
    eventId: EVENT_ID,
    seats: ['C:4:13'],
    state: 'PENDING',
    outcome: null,
    failureCode: null,
    holdExpiresAt: null,
    amountMinor: 2500,
    currency: 'USD',
    createdAt: CREATED_AT,
    updatedAt: CREATED_AT,
    ...overrides,
  };
}

export function timed(value: BookingView, serverTimeMs: number | null = null, receivedAtMs = Date.now()): Timed<BookingView> {
  return { value, serverTimeMs, receivedAtMs };
}
