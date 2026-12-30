export interface EventSummary {
  id: string;
  title: string;
  startsAt: string;
  venueName: string;
}

export interface Page<T> {
  items: T[];
  page: number;
  size: number;
  total: number;
}

export interface EventDetail {
  id: string;
  title: string;
  startsAt: string;
  venue: { id: string; name: string };
}

export interface RowLayout {
  label: string;
  seatCount: number;
}

export interface SectionLayout {
  code: string;
  name: string;
  rows: RowLayout[];
}

export interface SeatSnapshot {
  eventId: string;
  version: number;
  sections: { code: string; rows: { label: string; seats: string }[] }[];
}

export type SeatDeltaStatus = 'HELD' | 'SOLD' | 'AVAILABLE';

/** One `seats` frame of the realtime stream: seats that changed to one status. `version` is informational (ADR 0012 D3). */
export interface SeatDelta {
  eventId: string;
  status: SeatDeltaStatus;
  seats: string[];
  version: number;
  reason?: 'RELEASED' | 'EXPIRED';
}

export interface EventLayout {
  eventId: string;
  sections: SectionLayout[];
}

export type BookingState =
  | 'PENDING'
  | 'PAYMENT_PENDING'
  | 'CONFIRMING'
  | 'REFUNDING'
  | 'CONFIRMED'
  | 'FAILED'
  | 'EXPIRED'
  | 'CANCELLED';

export type BookingOutcome = 'EXPIRED' | 'CANCELLED' | 'FAILED';

export type PaymentTestToken = 'test_ok' | 'test_declined' | 'test_slow' | 'test_refund_fails' | 'test_random';

export interface BookingView {
  id: string;
  eventId: string;
  seats: string[];
  state: BookingState;
  outcome: BookingOutcome | null;
  failureCode: string | null;
  paymentDeadline: string | null;
  amountMinor: number;
  currency: string;
  createdAt: string;
  updatedAt: string;
}

export interface CreateBookingBody {
  eventId: string;
  seats: string[];
  paymentToken: PaymentTestToken;
}

export interface TicketView {
  bookingId: string;
  eventId: string;
  ticketCode: string;
  seats: string[];
}
