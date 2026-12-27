import { apiRequest, type Timed } from './client';
import type { BookingView, CreateBookingBody } from './types';

export function createBookingApi(baseUrl = '') {
  const bookingUrl = (id: string) => baseUrl + '/api/bookings/' + encodeURIComponent(id);
  return {
    create: (
      token: string,
      body: CreateBookingBody,
      idempotencyKey: string,
      signal?: AbortSignal,
    ): Promise<Timed<BookingView>> =>
      apiRequest<BookingView>('POST', baseUrl + '/api/bookings', token, {
        body: { eventId: body.eventId, seats: body.seats, paymentToken: body.paymentToken },
        headers: { 'Idempotency-Key': idempotencyKey },
        signal,
      }),
    get: (token: string, id: string, signal?: AbortSignal): Promise<Timed<BookingView>> =>
      apiRequest<BookingView>('GET', bookingUrl(id), token, { signal }),
    cancel: (token: string, id: string, signal?: AbortSignal): Promise<Timed<BookingView>> =>
      apiRequest<BookingView>('POST', bookingUrl(id) + '/cancel', token, { signal }),
  };
}

export const bookingApi = createBookingApi();
