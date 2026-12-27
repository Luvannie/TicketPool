import path from 'node:path';
import { MatchersV3, PactV4 } from '@pact-foundation/pact';
import { describe, expect, it } from 'vitest';
import {
  BOOKING_ID,
  CREATED_AT,
  CREATE_BODY,
  EVENT_ID,
  FAILED_BOOKING_ID,
  IDEMPOTENCY_KEY,
  SLOW_BOOKING_ID,
  SLOW_PAYMENT_DEADLINE,
} from '../booking/fixtures';
import { createBookingApi } from './booking';
import { ApiError } from './client';

const { eachLike, integer, like, regex, string } = MatchersV3;

const UUID = '[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}';
const INSTANT = '\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(\\.\\d+)?Z';
const MISSING_ID = '00000000-0000-4000-8000-000000000000';
const OTHER_SEATS = ['C:4:14'];
const TOKEN = 'alice';
const HEADERS = { Authorization: 'Bearer ' + TOKEN, Accept: 'application/json' };

const STATES = {
  paymentPending: 'booking ' + SLOW_BOOKING_ID + ' is PAYMENT_PENDING',
  confirmed: 'booking ' + BOOKING_ID + ' is CONFIRMED',
  failed: 'booking ' + FAILED_BOOKING_ID + ' is FAILED with SEAT_ALREADY_HELD',
  missing: 'booking ' + MISSING_ID + ' does not exist',
  keyUsed: 'Idempotency-Key ' + IDEMPOTENCY_KEY + ' was used to book seat C:4:13',
};

const pact = new PactV4({
  consumer: 'ticketpool-web',
  provider: 'booking-rest',
  dir: path.resolve(import.meta.dirname, '../../../pacts'),
});

const id = (example: string) => regex('^' + UUID + '$', example);
const instant = (example: string) => regex('^' + INSTANT + '$', example);

function bookingBody(fields: {
  id: string;
  state: string;
  outcome: string | null;
  failureCode: unknown;
  paymentDeadline: unknown;
}) {
  return {
    id: id(fields.id),
    eventId: id(EVENT_ID),
    seats: eachLike(string('C:4:13')),
    state: fields.state,
    outcome: fields.outcome,
    failureCode: fields.failureCode,
    paymentDeadline: fields.paymentDeadline,
    amountMinor: integer(2500),
    currency: string('USD'),
    createdAt: instant(CREATED_AT),
  };
}

function problemBody(code: string) {
  return { code };
}

const api = (url: string) => createBookingApi(url);
const rejection = async (call: Promise<unknown>) => (await call.catch((e: unknown) => e)) as ApiError;

describe('booking contract', () => {
  it('creates a booking and answers 202 with the new booking and its location', async () => {
    await pact
      .addInteraction()
      .uponReceiving('a request to create a booking')
      .withRequest('POST', '/api/bookings', (b) => {
        b.headers({ ...HEADERS, 'Idempotency-Key': IDEMPOTENCY_KEY });
        b.jsonBody(CREATE_BODY);
      })
      .willRespondWith(202, (b) => {
        b.headers({ Location: regex('^/api/bookings/' + UUID + '$', '/api/bookings/' + BOOKING_ID) });
        b.jsonBody(bookingBody({ id: BOOKING_ID, state: 'PENDING', outcome: null, failureCode: null, paymentDeadline: null }));
      })
      .executeTest(async (mockServer) => {
        const created = await api(mockServer.url).create(TOKEN, CREATE_BODY, IDEMPOTENCY_KEY);
        expect(created.value.state).toBe('PENDING');
        expect(created.value.id).toBe(BOOKING_ID);
        expect(created.value.paymentDeadline).toBeNull();
      });
  });

  it('reads a booking that is waiting for payment, with the instant its payment window ends', async () => {
    await pact
      .addInteraction()
      .given(STATES.paymentPending)
      .uponReceiving('a request for a booking waiting for payment')
      .withRequest('GET', '/api/bookings/' + SLOW_BOOKING_ID, (b) => {
        b.headers(HEADERS);
      })
      .willRespondWith(200, (b) => {
        b.jsonBody(
          bookingBody({
            id: SLOW_BOOKING_ID,
            state: 'PAYMENT_PENDING',
            outcome: null,
            failureCode: null,
            paymentDeadline: instant(SLOW_PAYMENT_DEADLINE),
          }),
        );
      })
      .executeTest(async (mockServer) => {
        const read = await api(mockServer.url).get(TOKEN, SLOW_BOOKING_ID);
        expect(read.value.state).toBe('PAYMENT_PENDING');
        expect(read.value.paymentDeadline).toBe(SLOW_PAYMENT_DEADLINE);
      });
  });

  it('reads a confirmed booking', async () => {
    await pact
      .addInteraction()
      .given(STATES.confirmed)
      .uponReceiving('a request for a confirmed booking')
      .withRequest('GET', '/api/bookings/' + BOOKING_ID, (b) => {
        b.headers(HEADERS);
      })
      .willRespondWith(200, (b) => {
        b.jsonBody(
          bookingBody({ id: BOOKING_ID, state: 'CONFIRMED', outcome: null, failureCode: null, paymentDeadline: null }),
        );
      })
      .executeTest(async (mockServer) => {
        const read = await api(mockServer.url).get(TOKEN, BOOKING_ID);
        expect(read.value.state).toBe('CONFIRMED');
        expect(read.value.seats.length).toBeGreaterThan(0);
        expect(read.value.amountMinor).toBeGreaterThan(0);
      });
  });

  it('reads a failed booking with its failure code', async () => {
    await pact
      .addInteraction()
      .given(STATES.failed)
      .uponReceiving('a request for a failed booking')
      .withRequest('GET', '/api/bookings/' + FAILED_BOOKING_ID, (b) => {
        b.headers(HEADERS);
      })
      .willRespondWith(200, (b) => {
        b.jsonBody(
          bookingBody({
            id: FAILED_BOOKING_ID,
            state: 'FAILED',
            outcome: null,
            failureCode: like('SEAT_ALREADY_HELD'),
            paymentDeadline: null,
          }),
        );
      })
      .executeTest(async (mockServer) => {
        const read = await api(mockServer.url).get(TOKEN, FAILED_BOOKING_ID);
        expect(read.value.state).toBe('FAILED');
        expect(read.value.failureCode).toBe('SEAT_ALREADY_HELD');
      });
  });

  it('reports a booking that does not exist with a business code', async () => {
    await pact
      .addInteraction()
      .given(STATES.missing)
      .uponReceiving('a request for a booking that does not exist')
      .withRequest('GET', '/api/bookings/' + MISSING_ID, (b) => {
        b.headers(HEADERS);
      })
      .willRespondWith(404, (b) => {
        b.headers({ 'Content-Type': 'application/problem+json' });
        b.jsonBody(problemBody('BOOKING_NOT_FOUND'));
      })
      .executeTest(async (mockServer) => {
        const error = await rejection(api(mockServer.url).get(TOKEN, MISSING_ID));
        expect(error).toBeInstanceOf(ApiError);
        expect(error.status).toBe(404);
        expect(error.body?.code).toBe('BOOKING_NOT_FOUND');
      });
  });

  it('cancels a booking that is waiting for payment and answers 200 while the refund runs', async () => {
    await pact
      .addInteraction()
      .given(STATES.paymentPending)
      .uponReceiving('a request to cancel a booking waiting for payment')
      .withRequest('POST', '/api/bookings/' + SLOW_BOOKING_ID + '/cancel', (b) => {
        b.headers(HEADERS);
      })
      .willRespondWith(200, (b) => {
        b.jsonBody(
          bookingBody({ id: SLOW_BOOKING_ID, state: 'REFUNDING', outcome: 'CANCELLED', failureCode: null, paymentDeadline: null }),
        );
      })
      .executeTest(async (mockServer) => {
        const cancelled = await api(mockServer.url).cancel(TOKEN, SLOW_BOOKING_ID);
        expect(cancelled.value.state).toBe('REFUNDING');
        expect(cancelled.value.outcome).toBe('CANCELLED');
      });
  });

  it('refuses to cancel a confirmed booking with a business code', async () => {
    await pact
      .addInteraction()
      .given(STATES.confirmed)
      .uponReceiving('a request to cancel a confirmed booking')
      .withRequest('POST', '/api/bookings/' + BOOKING_ID + '/cancel', (b) => {
        b.headers(HEADERS);
      })
      .willRespondWith(409, (b) => {
        b.headers({ 'Content-Type': 'application/problem+json' });
        b.jsonBody(problemBody('BOOKING_NOT_CANCELLABLE'));
      })
      .executeTest(async (mockServer) => {
        const error = await rejection(api(mockServer.url).cancel(TOKEN, BOOKING_ID));
        expect(error).toBeInstanceOf(ApiError);
        expect(error.status).toBe(409);
        expect(error.body?.code).toBe('BOOKING_NOT_CANCELLABLE');
      });
  });

  it('refuses an Idempotency-Key that was already used with other seats', async () => {
    const other = { ...CREATE_BODY, seats: OTHER_SEATS };
    await pact
      .addInteraction()
      .given(STATES.keyUsed)
      .uponReceiving('a request to create a booking with a reused Idempotency-Key and other seats')
      .withRequest('POST', '/api/bookings', (b) => {
        b.headers({ ...HEADERS, 'Idempotency-Key': IDEMPOTENCY_KEY });
        b.jsonBody(other);
      })
      .willRespondWith(422, (b) => {
        b.headers({ 'Content-Type': 'application/problem+json' });
        b.jsonBody(problemBody('IDEMPOTENCY_KEY_REUSED'));
      })
      .executeTest(async (mockServer) => {
        const error = await rejection(api(mockServer.url).create(TOKEN, other, IDEMPOTENCY_KEY));
        expect(error).toBeInstanceOf(ApiError);
        expect(error.status).toBe(422);
        expect(error.body?.code).toBe('IDEMPOTENCY_KEY_REUSED');
      });
  });
});
