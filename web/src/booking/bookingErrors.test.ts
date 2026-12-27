import { describe, expect, it } from 'vitest';
import { ApiError } from '../api/client';
import { toBookingProblem, type BookingOperation, type ProblemKind } from './bookingErrors';
import { problemText } from './text';

const http = (status: number, code?: string) => new ApiError(status, code === undefined ? null : { code, status });
const network = () => new TypeError('Failed to fetch');

type Row = [name: string, error: unknown, operation: BookingOperation, kind: ProblemKind, text: string, keepKey: boolean];

const rows: Row[] = [
  ['network error on create', network(), 'create', 'network', problemText.uncertain.create, true],
  ['network error on load', network(), 'load', 'network', problemText.uncertain.load, true],
  ['network error on cancel', network(), 'cancel', 'network', problemText.uncertain.cancel, true],
  ['unparseable success body on create', new SyntaxError('Unexpected end of JSON input'), 'create', 'network', problemText.uncertain.create, true],
  ['503 on create', http(503), 'create', 'server', problemText.uncertain.create, true],
  ['503 on load', http(503), 'load', 'server', problemText.uncertain.load, true],
  ['503 on cancel', http(503), 'cancel', 'server', problemText.uncertain.cancel, true],
  ['500 on create', http(500), 'create', 'server', problemText.uncertain.create, true],
  ['502 from the gateway on create', http(502), 'create', 'server', problemText.uncertain.create, true],
  ['504 from the gateway on create', http(504), 'create', 'server', problemText.uncertain.create, true],
  ['400 INVALID_BOOKING_REQUEST', http(400, 'INVALID_BOOKING_REQUEST'), 'create', 'rejected', problemText.rejected, false],
  ['401 with an empty body', http(401), 'create', 'session', '', true],
  ['403 with an empty body', http(403), 'create', 'forbidden', problemText.forbidden, true],
  ['404 BOOKING_NOT_FOUND on load', http(404, 'BOOKING_NOT_FOUND'), 'load', 'not-found', problemText.notFound, true],
  ['409 BOOKING_NOT_CANCELLABLE on cancel', http(409, 'BOOKING_NOT_CANCELLABLE'), 'cancel', 'not-cancellable', problemText.notCancellable, true],
  ['415 UNSUPPORTED_MEDIA_TYPE', http(415, 'UNSUPPORTED_MEDIA_TYPE'), 'create', 'rejected', problemText.generic, false],
  ['422 IDEMPOTENCY_KEY_REUSED', http(422, 'IDEMPOTENCY_KEY_REUSED'), 'create', 'key-conflict', problemText.generic, false],
  ['another 4xx (429)', http(429), 'create', 'rejected', problemText.generic, false],
];

describe('toBookingProblem', () => {
  it.each(rows)('%s', (_name, error, operation, kind, text, keepKey) => {
    expect(toBookingProblem(error, operation)).toStrictEqual({ kind, text, keepKey });
  });

  it('says something different for create, load and cancel when the outcome is unknown', () => {
    const texts = (['create', 'load', 'cancel'] as const).map((operation) => toBookingProblem(network(), operation).text);

    expect(new Set(texts).size).toBe(3);
    expect(texts.every((text) => text.length > 0)).toBe(true);
  });

  it('a network error on create never claims that nothing was charged', () => {
    const { text } = toBookingProblem(network(), 'create');

    expect(text).not.toMatch(/tiền|phí|thanh toán/i);
  });

  it('keeps the key for every outcome in which the server may have seen the request', () => {
    const unknown = [network(), http(500), http(502), http(503), http(504)];

    for (const error of unknown) expect(toBookingProblem(error, 'create').keepKey).toBe(true);
  });
});
