// @vitest-environment node
import { afterEach, describe, expect, it, vi } from 'vitest';
import { goldenFrames, goldenText } from './frames.fixture';
import { openSeatStream, type SeatStreamOptions, type StreamEnd } from './seatStream';
import type { SseFrame } from './sseParser';

const encoder = new TextEncoder();
const STREAM_URL = '/api/realtime/events/e0000000-0000-4000-8000-000000000001/stream';
const NOW = 1_800_000_000_000;
const FRESH_EXPIRY_SECONDS = (NOW + 300_000) / 1000;
const READY = 'event: ready\ndata: {"heartbeatSeconds":15}\n\n';
const PING = 'event: ping\ndata: {}\n\n';

interface Wire {
  body: ReadableStream<Uint8Array>;
  cancelled: ReturnType<typeof vi.fn>;
  push(chunk: string | Uint8Array): void;
  close(): void;
  fail(): void;
}

/** A response body the test feeds by hand; "cancelled" says the reader let go of the connection. */
function wire(): Wire {
  let controller!: ReadableStreamDefaultController<Uint8Array>;
  const cancelled = vi.fn();
  const body = new ReadableStream<Uint8Array>({
    start(c) {
      controller = c;
    },
    cancel(reason) {
      cancelled(reason);
    },
  });
  return {
    body,
    cancelled,
    push: (chunk) => controller.enqueue(typeof chunk === 'string' ? encoder.encode(chunk) : chunk),
    close: () => controller.close(),
    fail: () => controller.error(new Error('connection reset')),
  };
}

function streamOf(chunks: readonly Uint8Array[]): ReadableStream<Uint8Array> {
  return new ReadableStream<Uint8Array>({
    start(c) {
      for (const chunk of chunks) c.enqueue(chunk);
      c.close();
    },
  });
}

const ok = (body: ReadableStream<Uint8Array>) =>
  new Response(body, { status: 200, headers: { 'Content-Type': 'text/event-stream;charset=UTF-8' } });

function open(response: Response | Promise<Response>, overrides: Partial<SeatStreamOptions> = {}) {
  const frames: SseFrame[] = [];
  const controller = new AbortController();
  const fetchImpl = vi.fn<typeof fetch>(async () => response);
  const ended = openSeatStream({
    url: STREAM_URL,
    token: 'tok-1',
    expiresAtSeconds: FRESH_EXPIRY_SECONDS,
    signal: controller.signal,
    fetchImpl,
    now: () => NOW,
    onFrame: (frame) => frames.push(frame),
    staleAfterMs: 40_000,
    ...overrides,
  });
  return { frames, controller, fetchImpl, ended };
}

function watch(ended: Promise<StreamEnd>): { end: StreamEnd | undefined } {
  const seen: { end: StreamEnd | undefined } = { end: undefined };
  void ended.then((end) => {
    seen.end = end;
  });
  return seen;
}

const tick = () => new Promise<void>((resolve) => setTimeout(resolve, 0));

async function run(chunks: readonly Uint8Array[]): Promise<{ frames: SseFrame[]; end: StreamEnd }> {
  const t = open(ok(streamOf(chunks)));
  return { frames: t.frames, end: await t.ended };
}

afterEach(() => vi.useRealTimers());

describe('openSeatStream', () => {
  it('sendsBearerAndTheD12AcceptHeaderAndNoTokenInTheUrl', async () => {
    const w = wire();
    const t = open(ok(w.body));
    w.close();
    await t.ended;

    expect(t.fetchImpl).toHaveBeenCalledTimes(1);
    const [url, init] = t.fetchImpl.mock.calls[0]!;
    const headers = new Headers(init?.headers);
    expect(url).toBe(STREAM_URL);
    expect(headers.get('Authorization')).toBe('Bearer tok-1');
    expect(headers.get('Accept')).toBe('text/event-stream, application/problem+json;q=0.9');
    expect(init?.method).toBe('GET');
    expect(init?.body ?? null).toBeNull();
    expect(JSON.stringify({ url, method: init?.method, body: init?.body ?? null })).not.toContain('tok-1');
  });

  it('deliversFramesAsTheyArrive', async () => {
    const w = wire();
    const t = open(ok(w.body));
    const seen = watch(t.ended);

    w.push(READY);
    await tick();
    expect(t.frames).toEqual([{ event: 'ready', data: '{"heartbeatSeconds":15}' }]);

    w.push('event: seats\ndata: {"n":1}\n\n' + PING);
    await tick();
    expect(t.frames.map((f) => f.event)).toEqual(['ready', 'seats', 'ping']);
    expect(seen.end).toBeUndefined();

    w.close();
    expect(await t.ended).toEqual({ kind: 'closed' });
  });

  it('yieldsExactlyTheGoldenFramesWhenTheBytesAreCutAtEveryPossibleOffset', async () => {
    const bytes = encoder.encode(goldenText);
    const wrong: number[] = [];
    for (let i = 0; i <= bytes.length; i++) {
      const { frames, end } = await run([bytes.slice(0, i), bytes.slice(i)]);
      if (JSON.stringify(frames) !== JSON.stringify(goldenFrames) || end.kind !== 'resync') wrong.push(i);
    }
    expect(wrong).toEqual([]);

    const oneByteAtATime = await run(Array.from(bytes, (b) => Uint8Array.of(b)));
    expect(oneByteAtATime.frames).toEqual(goldenFrames);
    expect(oneByteAtATime.end).toEqual({ kind: 'resync', reason: 'OVERFLOW' });

    const crlf = encoder.encode(goldenText.replace(/\n/g, '\r\n'));
    expect((await run(Array.from(crlf, (b) => Uint8Array.of(b)))).frames).toEqual(goldenFrames);
  });

  it('decodesALetterThatTheNetworkCutInTheMiddleOfItsBytes', async () => {
    const data = JSON.stringify({ seats: ['Ghế Đ:1:ợ', 'Z:9:' + String.fromCodePoint(0x1f600)] });
    const bytes = encoder.encode('event: seats\ndata: ' + data + '\n\n');
    const expected = [{ event: 'seats', data }];

    const wrong: number[] = [];
    for (let i = 0; i <= bytes.length; i++) {
      const { frames } = await run([bytes.slice(0, i), bytes.slice(i)]);
      if (JSON.stringify(frames) !== JSON.stringify(expected)) wrong.push(i);
    }
    expect(wrong).toEqual([]);
    expect((await run(Array.from(bytes, (b) => Uint8Array.of(b)))).frames).toEqual(expected);
  });

  it.each(['OVERFLOW', 'RESTART', 'TOKEN_EXPIRED', 'SHUTDOWN'])('endsWithResyncOnAResyncFrame %s', async (reason) => {
    const w = wire();
    const t = open(ok(w.body));

    w.push(READY + 'event: resync\ndata: {"reason":"' + reason + '"}\n\n');

    expect(await t.ended).toEqual({ kind: 'resync', reason });
    expect(t.frames.map((f) => f.event)).toEqual(['ready', 'resync']);
    expect(w.cancelled).toHaveBeenCalled();
  });

  it('aResyncWithoutAReadableReasonStillEndsTheStream', async () => {
    for (const data of ['not json', '{}', '{"reason":"SOMETHING_NEW"}', '{"reason":7}', 'null']) {
      const w = wire();
      const t = open(ok(w.body));
      w.push('event: resync\ndata: ' + data + '\n\n');

      expect(await t.ended).toEqual({ kind: 'resync', reason: 'UNKNOWN' });
    }
  });

  it('deliversNothingThatSitsBehindTheResyncInTheSameChunk', async () => {
    const w = wire();
    const t = open(ok(w.body));

    w.push(READY + 'event: resync\ndata: {"reason":"RESTART"}\n\nevent: seats\ndata: {"late":true}\n\n');
    await t.ended;
    await tick();

    expect(t.frames.map((f) => f.event)).toEqual(['ready', 'resync']);
  });

  it('endsWithClosedWhenTheServerCloses', async () => {
    const w = wire();
    const t = open(ok(w.body));
    w.push(READY);
    await tick();

    w.close();

    expect(await t.ended).toEqual({ kind: 'closed' });
    expect(t.frames).toHaveLength(1);
  });

  it('endsWithErrorWhenTheStreamErrorsMidway', async () => {
    const w = wire();
    const t = open(ok(w.body));
    w.push(READY);
    await tick();
    expect(t.frames).toHaveLength(1);

    w.fail();

    expect(await t.ended).toEqual({ kind: 'error' });
    expect(t.frames).toHaveLength(1);
  });

  it('neverRejects', async () => {
    const refused = open(Promise.reject(new TypeError('Failed to fetch')));
    expect(await refused.ended).toEqual({ kind: 'error' });

    const noBody = open(new Response(null, { status: 200 }));
    expect(await noBody.ended).toEqual({ kind: 'error' });

    const w = wire();
    const throwing = open(ok(w.body), {
      onFrame: () => {
        throw new Error('consumer bug');
      },
    });
    w.push(READY);
    expect(await throwing.ended).toEqual({ kind: 'error' });
    expect(w.cancelled).toHaveBeenCalled();
  });

  it('endsWithStaleWhenNoByteArrivesForStaleAfterMs', async () => {
    vi.useFakeTimers();
    const w = wire();
    const t = open(ok(w.body), { staleAfterMs: 40_000 });
    const seen = watch(t.ended);
    w.push(READY);

    await vi.advanceTimersByTimeAsync(39_999);
    expect(seen.end).toBeUndefined();
    await vi.advanceTimersByTimeAsync(1);

    expect(seen.end).toEqual({ kind: 'stale' });
    expect(t.frames).toHaveLength(1);
    expect(w.cancelled).toHaveBeenCalled();
  });

  it('aByteBeforeTheDeadlineExtendsIt', async () => {
    vi.useFakeTimers();
    const w = wire();
    const t = open(ok(w.body), { staleAfterMs: 40_000 });
    const seen = watch(t.ended);
    w.push(READY);

    await vi.advanceTimersByTimeAsync(39_000);
    w.push(PING);
    await vi.advanceTimersByTimeAsync(39_999);
    expect(seen.end).toBeUndefined();
    await vi.advanceTimersByTimeAsync(1);

    expect(seen.end).toEqual({ kind: 'stale' });
    expect(t.frames.map((f) => f.event)).toEqual(['ready', 'ping']);
  });

  it('aConnectThatNeverAnswersIsStaleAndIsAbortedOnTheWire', async () => {
    vi.useFakeTimers();
    const t = open(new Promise<Response>(() => {}), { staleAfterMs: 40_000 });
    const seen = watch(t.ended);

    await vi.advanceTimersByTimeAsync(40_000);

    expect(seen.end).toEqual({ kind: 'stale' });
    expect(t.fetchImpl.mock.calls[0]![1]?.signal?.aborted).toBe(true);
  });

  it.each([
    [401, 'a bare 401', null],
    [403, 'a bare 403', null],
    [401, 'a 401 problem', { code: 'UNAUTHORIZED' }],
    [503, 'a 503 NOT_READY problem', { code: 'NOT_READY' }],
    [503, 'a 503 STREAM_CAPACITY problem', { code: 'STREAM_CAPACITY' }],
    [406, 'a 406 problem', { code: 'NOT_ACCEPTABLE' }],
    [500, 'a 500', { code: 'INTERNAL_ERROR' }],
  ])('endsWithHttpStatusFor %i (%s)', async (status, _label, problem) => {
    const w = wire();
    const response =
      problem === null
        ? new Response(null, { status })
        : new Response(w.body, { status, headers: { 'Content-Type': 'application/problem+json', 'Retry-After': '5' } });
    if (problem !== null) w.push(JSON.stringify(problem));
    const t = open(response);

    expect(await t.ended).toEqual({ kind: 'http', status });
    expect(t.frames).toEqual([]);
    expect(problem === null || w.cancelled.mock.calls.length > 0).toBe(true);
  });

  it('abortingTheSignalEndsItWithoutAnError', async () => {
    const w = wire();
    const t = open(ok(w.body));
    w.push(READY);
    await tick();

    t.controller.abort();

    expect(await t.ended).toEqual({ kind: 'closed' });
    expect(w.cancelled).toHaveBeenCalled();
    expect(t.fetchImpl.mock.calls[0]![1]?.signal?.aborted).toBe(true);
  });

  it('aSignalThatIsAlreadyAbortedOpensNothing', async () => {
    const controller = new AbortController();
    controller.abort();
    const t = open(ok(wire().body), { signal: controller.signal });

    expect(await t.ended).toEqual({ kind: 'closed' });
    expect(t.fetchImpl).not.toHaveBeenCalled();
  });

  it('aResponseThatArrivesAfterTheAbortIsLetGo', async () => {
    const w = wire();
    let answer!: (response: Response) => void;
    const t = open(new Promise<Response>((resolve) => (answer = resolve)));

    t.controller.abort();
    expect(await t.ended).toEqual({ kind: 'closed' });
    answer(ok(w.body));
    await tick();

    expect(w.cancelled).toHaveBeenCalled();
    expect(t.frames).toEqual([]);
  });

  it('deliversNothingAfterTheCallerAbortedInsideOnFrame', async () => {
    const w = wire();
    const controller = new AbortController();
    const frames: SseFrame[] = [];
    const ended = openSeatStream({
      url: STREAM_URL,
      token: 'tok-1',
      expiresAtSeconds: FRESH_EXPIRY_SECONDS,
      signal: controller.signal,
      fetchImpl: async () => ok(w.body),
      now: () => NOW,
      onFrame: (frame) => {
        frames.push(frame);
        controller.abort();
      },
      staleAfterMs: 40_000,
    });

    w.push(READY + PING);

    expect(await ended).toEqual({ kind: 'closed' });
    expect(frames.map((f) => f.event)).toEqual(['ready']);
  });

  it('neverSendsATokenThatIsPastItsExpiry', async () => {
    const w = wire();
    const past = open(ok(w.body), { expiresAtSeconds: (NOW - 30_000) / 1000 });
    expect(await past.ended).toEqual({ kind: 'expired' });
    expect(past.fetchImpl).not.toHaveBeenCalled();

    const missing = open(ok(w.body), { expiresAtSeconds: undefined });
    expect(await missing.ended).toEqual({ kind: 'expired' });
    expect(missing.fetchImpl).not.toHaveBeenCalled();
  });

  it('neverSendsTheTokenTheServerJustEndedAStreamWith', async () => {
    const w = wire();
    const again = open(ok(w.body), { spentToken: 'tok-1' });
    expect(await again.ended).toEqual({ kind: 'expired' });
    expect(again.fetchImpl).not.toHaveBeenCalled();

    const renewed = open(ok(w.body), { token: 'tok-2', spentToken: 'tok-1' });
    w.close();
    expect(await renewed.ended).toEqual({ kind: 'closed' });
    expect(renewed.fetchImpl).toHaveBeenCalledTimes(1);
  });
});
