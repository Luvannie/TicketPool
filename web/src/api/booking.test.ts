import { afterEach, describe, expect, it, vi } from 'vitest';
import { PAYMENT_TEST_MODES, DEFAULT_PAYMENT_TOKEN } from '../booking/paymentModes';
import { paymentModeLabels } from '../booking/text';
import { createBookingApi } from './booking';
import { ApiError } from './client';
import type { CreateBookingBody } from './types';

const ID = 'a04a11f9-a58f-4f5c-9976-56403dcdfc7e';
const SLOW_ID = 'ee6949e5-f366-4576-b8f3-4f877af5692b';
const KEY = '5b0f4d1e-0f6f-4a53-8a2c-7f3a2b9c1d10';
const BODY: CreateBookingBody = {
  eventId: 'e0000000-0000-4000-8000-000000000001',
  seats: ['C:4:13'],
  paymentToken: 'test_ok',
};

// Wire lines of the plan (F7, F8, F10) with the key holdExpiresAt added by hand after Task 1.
const PENDING_WIRE =
  '{"id":"a04a11f9-a58f-4f5c-9976-56403dcdfc7e","eventId":"e0000000-0000-4000-8000-000000000001","seats":["C:4:13"],"state":"PENDING","outcome":null,"failureCode":null,"holdExpiresAt":null,"amountMinor":2500,"currency":"USD","createdAt":"2026-12-27T03:58:16.896531Z","updatedAt":"2026-12-27T03:58:16.896531Z"}';
const PAYMENT_PENDING_WIRE =
  '{"id":"ee6949e5-f366-4576-b8f3-4f877af5692b","eventId":"e0000000-0000-4000-8000-000000000001","seats":["C:4:14"],"state":"PAYMENT_PENDING","outcome":null,"failureCode":null,"holdExpiresAt":"2026-12-27T04:08:19.612345Z","amountMinor":2500,"currency":"USD","createdAt":"2026-12-27T03:58:19.451165Z","updatedAt":"2026-12-27T03:58:19.751640Z"}';
const CANCEL_WIRE =
  '{"id":"ee6949e5-f366-4576-b8f3-4f877af5692b","eventId":"e0000000-0000-4000-8000-000000000001","seats":["C:4:14"],"state":"REFUNDING","outcome":"CANCELLED","failureCode":null,"holdExpiresAt":"2026-12-27T04:08:19.612345Z","amountMinor":2500,"currency":"USD","createdAt":"2026-12-27T03:58:19.451165Z","updatedAt":"2026-12-27T03:58:21.745845Z"}';
const PROBLEM_400 =
  '{"detail":"The Idempotency-Key header is required","status":400,"title":"Bad Request","code":"INVALID_BOOKING_REQUEST"}';
const PROBLEM_404 = '{"detail":"No such booking","status":404,"title":"Not Found","code":"BOOKING_NOT_FOUND"}';
const PROBLEM_409 =
  '{"detail":"This booking can no longer be cancelled","status":409,"title":"Conflict","code":"BOOKING_NOT_CANCELLABLE"}';
const PROBLEM_422 =
  '{"detail":"This Idempotency-Key was already used with a different request body","status":422,"title":"Unprocessable Content","code":"IDEMPOTENCY_KEY_REUSED"}';

const SERVER_DATE = 'Sun, 27 Dec 2026 03:58:16 GMT';

function reply(body: string | null, status: number, headers: Record<string, string> = {}) {
  return () => Promise.resolve(new Response(body, { status, headers }));
}

function stubFetch(answer: () => Promise<Response>) {
  const fetchMock = vi.fn<typeof fetch>(answer);
  vi.stubGlobal('fetch', fetchMock);
  return fetchMock;
}

function lastRequest(fetchMock: ReturnType<typeof stubFetch>) {
  const [url, init] = fetchMock.mock.calls.at(-1) ?? [];
  const headers = (init?.headers ?? {}) as Record<string, string>;
  return { url, method: init?.method, body: init?.body, headers };
}

afterEach(() => {
  vi.useRealTimers();
  vi.unstubAllGlobals();
});

describe('bookingApi.create', () => {
  it('sends POST /api/bookings with Authorization, Content-Type, the Idempotency-Key and exactly the body {eventId, seats, paymentToken}', async () => {
    const fetchMock = stubFetch(reply(PENDING_WIRE, 202, { 'Content-Type': 'application/json' }));

    await createBookingApi().create('alice-token', BODY, KEY);

    const sent = lastRequest(fetchMock);
    expect(sent.url).toBe('/api/bookings');
    expect(sent.method).toBe('POST');
    expect(sent.headers).toEqual({
      Authorization: 'Bearer alice-token',
      Accept: 'application/json',
      'Content-Type': 'application/json',
      'Idempotency-Key': KEY,
    });
    expect(JSON.parse(sent.body as string)).toStrictEqual(BODY);
  });

  it('never sends a field beyond the three of the wire contract', async () => {
    const fetchMock = stubFetch(reply(PENDING_WIRE, 202));
    const wider = { ...BODY, cardNumber: '4242' } as CreateBookingBody;

    await createBookingApi().create('t', wider, KEY);

    expect(Object.keys(JSON.parse(lastRequest(fetchMock).body as string) as object).sort()).toEqual([
      'eventId',
      'paymentToken',
      'seats',
    ]);
  });

  it('returns the 202 view and takes the server time from the Date header', async () => {
    vi.useFakeTimers();
    vi.setSystemTime(new Date('2026-12-27T03:58:17.250Z'));
    stubFetch(reply(PENDING_WIRE, 202, { 'Content-Type': 'application/json', Date: SERVER_DATE }));

    const timed = await createBookingApi().create('t', BODY, KEY);

    expect(timed.value).toStrictEqual(JSON.parse(PENDING_WIRE));
    expect(timed.serverTimeMs).toBe(Date.parse(SERVER_DATE));
    expect(timed.receivedAtMs).toBe(Date.parse('2026-12-27T03:58:17.250Z'));
  });

  it('gives a null server time when the Date header is missing or unreadable', async () => {
    stubFetch(reply(PENDING_WIRE, 202));
    expect((await createBookingApi().create('t', BODY, KEY)).serverTimeMs).toBeNull();

    stubFetch(reply(PENDING_WIRE, 202, { Date: 'not a date' }));
    expect((await createBookingApi().create('t', BODY, KEY)).serverTimeMs).toBeNull();
  });

  it('honours a base URL', async () => {
    const fetchMock = stubFetch(reply(PENDING_WIRE, 202));

    await createBookingApi('http://gateway').create('t', BODY, KEY);

    expect(lastRequest(fetchMock).url).toBe('http://gateway/api/bookings');
  });
});

describe('bookingApi.get', () => {
  it('parses all eleven view fields and keeps outcome, failureCode and holdExpiresAt as null', async () => {
    const fetchMock = stubFetch(reply(PENDING_WIRE, 200));

    const { value } = await createBookingApi().get('t', ID);

    expect(Object.keys(value)).toHaveLength(11);
    expect(value).toStrictEqual(JSON.parse(PENDING_WIRE));
    expect(value.outcome).toBeNull();
    expect(value.failureCode).toBeNull();
    expect(value.holdExpiresAt).toBeNull();
    const sent = lastRequest(fetchMock);
    expect(sent.url).toBe('/api/bookings/' + ID);
    expect(sent.method).toBe('GET');
    expect(sent.body).toBeUndefined();
    expect(Object.keys(sent.headers).map((k) => k.toLowerCase())).not.toContain('content-type');
  });

  it('keeps the hold deadline as the ISO string of the server', async () => {
    stubFetch(reply(PAYMENT_PENDING_WIRE, 200));

    const { value } = await createBookingApi().get('t', SLOW_ID);

    expect(value.state).toBe('PAYMENT_PENDING');
    expect(value.holdExpiresAt).toBe('2026-12-27T04:08:19.612345Z');
  });
});

describe('bookingApi.cancel', () => {
  it('sends POST /api/bookings/{id}/cancel with no body and no Content-Type', async () => {
    const fetchMock = stubFetch(reply(CANCEL_WIRE, 200));

    const { value } = await createBookingApi().cancel('alice-token', SLOW_ID);

    const sent = lastRequest(fetchMock);
    expect(sent.url).toBe('/api/bookings/' + SLOW_ID + '/cancel');
    expect(sent.method).toBe('POST');
    expect(sent.body).toBeUndefined();
    expect(Object.keys(sent.headers).map((k) => k.toLowerCase())).not.toContain('content-type');
    expect(sent.headers.Authorization).toBe('Bearer alice-token');
    expect(value.state).toBe('REFUNDING');
    expect(value.outcome).toBe('CANCELLED');
  });

  it('URL-encodes the id for cancel and for get', async () => {
    const fetchMock = stubFetch(reply(CANCEL_WIRE, 200));
    const api = createBookingApi();

    await api.cancel('t', 'a/b c?d');
    expect(lastRequest(fetchMock).url).toBe('/api/bookings/a%2Fb%20c%3Fd/cancel');

    await api.get('t', 'a/b c?d');
    expect(lastRequest(fetchMock).url).toBe('/api/bookings/a%2Fb%20c%3Fd');
  });
});

describe('bookingApi errors', () => {
  async function failure(call: Promise<unknown>) {
    return call.then(
      () => {
        throw new Error('expected the call to fail');
      },
      (error: unknown) => error,
    );
  }

  it('turns an empty 401 and an empty 403 into an ApiError with body null', async () => {
    const api = createBookingApi();

    stubFetch(reply(null, 401, { 'WWW-Authenticate': 'Bearer' }));
    const unauthorized = await failure(api.get('t', ID));
    expect(unauthorized).toBeInstanceOf(ApiError);
    expect(unauthorized).toMatchObject({ status: 401, body: null });

    stubFetch(reply(null, 403));
    const forbidden = await failure(api.create('t', BODY, KEY));
    expect(forbidden).toBeInstanceOf(ApiError);
    expect(forbidden).toMatchObject({ status: 403, body: null });
  });

  it.each([
    ['400 on create', 400, PROBLEM_400, 'INVALID_BOOKING_REQUEST', (api: ReturnType<typeof createBookingApi>) => api.create('t', BODY, KEY)],
    ['404 on get', 404, PROBLEM_404, 'BOOKING_NOT_FOUND', (api: ReturnType<typeof createBookingApi>) => api.get('t', ID)],
    ['409 on cancel', 409, PROBLEM_409, 'BOOKING_NOT_CANCELLABLE', (api: ReturnType<typeof createBookingApi>) => api.cancel('t', ID)],
    ['422 on create', 422, PROBLEM_422, 'IDEMPOTENCY_KEY_REUSED', (api: ReturnType<typeof createBookingApi>) => api.create('t', BODY, KEY)],
  ])('turns problem+json into ApiError.body with its code: %s', async (_name, status, wire, code, call) => {
    stubFetch(reply(wire, status, { 'Content-Type': 'application/problem+json' }));

    const error = await failure(call(createBookingApi()));

    expect(error).toBeInstanceOf(ApiError);
    expect(error).toMatchObject({ status, body: { code, status } });
    expect((error as ApiError).body).toStrictEqual(JSON.parse(wire));
  });

  it('turns a 5xx whose body is not JSON into an ApiError with body null', async () => {
    stubFetch(reply('<html>Bad Gateway</html>', 502, { 'Content-Type': 'text/html' }));

    const error = await failure(createBookingApi().get('t', ID));

    expect(error).toMatchObject({ status: 502, body: null });
  });
});

describe('payment test modes', () => {
  it('lists the five tokens the payment service knows, test_ok first and by default', () => {
    expect(PAYMENT_TEST_MODES.map((mode) => mode.token)).toEqual([
      'test_ok',
      'test_declined',
      'test_slow',
      'test_refund_fails',
      'test_random',
    ]);
    expect(DEFAULT_PAYMENT_TOKEN).toBe('test_ok');
    for (const mode of PAYMENT_TEST_MODES) expect(mode.label).toBe(paymentModeLabels[mode.token]);
    expect(new Set(PAYMENT_TEST_MODES.map((mode) => mode.label)).size).toBe(5);
  });
});
