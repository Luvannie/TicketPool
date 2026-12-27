import { act, render } from '@testing-library/react';
import { StrictMode } from 'react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import {
  createBackend,
  createSession,
  nowSeconds,
  pingFrame,
  readyFrame,
  resyncFrame,
  seatsFrame,
  sessionWrapper,
  type FakeSession,
} from './streamHarness.fixture';
import { CONNECT_GRACE_MS, useSeatMap, type SeatMap, type SeatMapMode } from './useSeatMap';

const flush = (ms = 0) =>
  act(async () => {
    await vi.advanceTimersByTimeAsync(ms);
  });

/** Lets time pass the way a live server does: every open stream hears a heartbeat every 10 s, or the watchdog ends it. */
async function elapse(ms: number) {
  for (let left = ms; left > 0; left -= 10_000) {
    for (const stream of backend.streams) if (!stream.closed && !stream.signal.aborted) stream.send(pingFrame());
    await flush(Math.min(10_000, left));
  }
}

let backend: ReturnType<typeof createBackend>;
let session: FakeSession;

beforeEach(() => {
  vi.useFakeTimers();
  vi.setSystemTime(new Date('2027-01-01T00:00:00Z'));
  vi.spyOn(Math, 'random').mockReturnValue(0);
  backend = createBackend();
  session = createSession('t1');
  vi.stubGlobal('fetch', backend.fetch);
});

afterEach(() => {
  vi.useRealTimers();
  vi.unstubAllGlobals();
  vi.restoreAllMocks();
});

/** Renders a component, not renderHook: renderHook does not double the effects of a StrictMode wrapper (measured). */
function mount(options: { strict?: boolean } = {}) {
  const modes: SeatMapMode[] = [];
  const result = {} as { current: SeatMap };
  function Probe() {
    const seats = useSeatMap('e1');
    modes.push(seats.mode);
    result.current = seats;
    return null;
  }
  const Session = sessionWrapper(session);
  const tree = () => {
    const page = (
      <Session>
        <Probe />
      </Session>
    );
    return options.strict ? <StrictMode>{page}</StrictMode> : page;
  };
  const view = render(tree());
  return { result, modes, rerender: () => view.rerender(tree()), unmount: view.unmount };
}

/** Mounts, lets the stream connect and answers its first snapshot, so the hook is live. */
async function mountLive() {
  const view = mount();
  await flush();
  backend.streams[0].send(readyFrame());
  await flush();
  expect(view.result.current.mode).toBe('live');
  return view;
}

const statusesOf = (statuses: Record<string, string> | undefined) => Object.values(statuses ?? {}).join(',');

describe('useSeatMap: polling and going live', () => {
  it('pollsEveryFiveSecondsWhileTheStreamIsDown', async () => {
    backend.streamStatus = 503;
    const { result } = mount();
    await flush();
    expect(backend.snapshotCalls).toHaveLength(1);

    await flush(5000);
    expect(backend.snapshotCalls).toHaveLength(2);
    await flush(5000);

    expect(backend.snapshotCalls).toHaveLength(3);
    expect(result.current.mode).toBe('polling');
    expect(statusesOf(result.current.statuses)).toBe('available,available,available');
  });

  it('becomesLiveAfterReadyAndTheFirstSnapshot', async () => {
    const { result } = mount();
    await flush();
    expect(backend.streams).toHaveLength(1);
    expect(result.current.mode).toBe('connecting');

    backend.streams[0].send(readyFrame());
    await flush();

    expect(result.current.mode).toBe('live');
    expect(backend.snapshotCalls).toHaveLength(2);
    await elapse(5000);
    expect(backend.snapshotCalls).toHaveLength(2);
    await elapse(50_000);
    expect(backend.snapshotCalls).toHaveLength(2);
    await elapse(4999);
    expect(backend.snapshotCalls).toHaveLength(2);
    await flush(1);
    expect(backend.snapshotCalls).toHaveLength(3);
    expect(result.current.mode).toBe('live');
  });

  it('aSnapshotIssuedBeforeReadyDoesNotMakeItLive', async () => {
    backend.holdSnapshots = true;
    const { result } = mount();
    await flush();
    backend.streams[0].send(readyFrame());
    await flush();
    expect(backend.snapshotCalls).toHaveLength(2);

    await act(async () => backend.snapshotCalls[0].answer('AAA'));
    expect(result.current.mode).toBe('connecting');
    expect(statusesOf(result.current.statuses)).toBe('available,available,available');

    await act(async () => backend.snapshotCalls[1].answer('AAA'));
    expect(result.current.mode).toBe('live');
  });

  it('anOlderAnswerThatArrivesAfterANewerOneIsIgnored', async () => {
    backend.holdSnapshots = true;
    const { result } = mount();
    await flush();
    backend.streams[0].send(readyFrame());
    await flush();
    expect(backend.snapshotCalls).toHaveLength(2);

    await act(async () => backend.snapshotCalls[1].answer('HAA'));
    expect(statusesOf(result.current.statuses)).toBe('held,available,available');
    expect(result.current.mode).toBe('live');
    await act(async () => backend.snapshotCalls[0].answer('SSS'));

    expect(statusesOf(result.current.statuses)).toBe('held,available,available');
  });

  it('aSnapshotThatFailsAfterReadyLeavesItNotLiveUntilAnAnswerComes', async () => {
    backend.holdSnapshots = true;
    const { result } = mount();
    await flush();
    await act(async () => backend.snapshotCalls[0].answer('AAA'));
    backend.streams[0].send(readyFrame());
    await flush();

    await act(async () => backend.snapshotCalls[1].answer('AAA', 500));
    expect(result.current.mode).toBe('connecting');
    expect(result.current.error).toBeDefined();

    await flush(5000);
    expect(backend.snapshotCalls).toHaveLength(3);
    await act(async () => backend.snapshotCalls[2].answer('AAA'));
    expect(result.current.mode).toBe('live');
  });

  it('doesNotOpenAStreamWithoutAnExpiryAndOpensAtOnceWhenOneArrives', async () => {
    session = createSession('t1', null);
    const { result, rerender } = mount();
    await flush(20_000);
    expect(backend.streams).toHaveLength(0);
    expect(backend.fetch.mock.calls.filter(([url]) => String(url).includes('/api/realtime/'))).toHaveLength(0);
    expect(result.current.mode).toBe('polling');

    session.expiresAt = nowSeconds() + 300;
    rerender();
    await flush();

    expect(backend.streams).toHaveLength(1);
  });

  it('sendsTheTokenInTheHeaderAndAsksForProblemBodiesToo', async () => {
    mount();
    await flush();

    expect(backend.streams[0].token).toBe('t1');
    expect(backend.streams[0].accept).toBe('text/event-stream, application/problem+json;q=0.9');
    expect(String(backend.fetch.mock.calls.find(([url]) => String(url).includes('/api/realtime/'))?.[0])).toBe(
      '/api/realtime/events/e1/stream',
    );
  });
});

describe('useSeatMap: deltas', () => {
  it('appliesADeltaToTheMapAsItArrives', async () => {
    const { result } = await mountLive();

    backend.streams[0].send(seatsFrame('HELD', ['A:1:2']));
    await flush();

    expect(statusesOf(result.current.statuses)).toBe('available,held,available');
    expect(backend.snapshotCalls).toHaveLength(2);
  });

  it('ignoresADeltaOfAnotherEvent', async () => {
    const { result } = await mountLive();

    backend.streams[0].send(seatsFrame('SOLD', ['A:1:1'], 1, 'e2'));
    await flush();

    expect(statusesOf(result.current.statuses)).toBe('available,available,available');
  });

  it('aDeltaThatArrivesWhileTheSnapshotIsInFlightIsReplayedOnIt', async () => {
    backend.holdSnapshots = true;
    const { result } = mount();
    await flush();
    await act(async () => backend.snapshotCalls[0].answer('AAA'));
    backend.streams[0].send(readyFrame());
    await flush();

    backend.streams[0].send(seatsFrame('HELD', ['A:1:1']));
    await flush();
    await act(async () => backend.snapshotCalls[1].answer('AAA'));

    expect(statusesOf(result.current.statuses)).toBe('held,available,available');
    expect(result.current.mode).toBe('live');
  });

  it('anUnreadableSeatsFrameAsksForANewSnapshot', async () => {
    await mountLive();

    backend.streams[0].send('event: seats\ndata: nope\n\n');
    await flush();

    expect(backend.snapshotCalls).toHaveLength(3);
  });

  it('aFloodOfDeltasWhileASnapshotIsInFlightAsksForANewOneAndKeepsTheLastWrites', async () => {
    backend.holdSnapshots = true;
    const { result } = mount();
    await flush();
    await act(async () => backend.snapshotCalls[0].answer('AAA'));
    backend.streams[0].send(readyFrame());
    await flush();
    expect(backend.snapshotCalls).toHaveLength(2);

    const flood = Array.from({ length: 501 }, (_, i) => seatsFrame(i % 2 === 0 ? 'HELD' : 'AVAILABLE', ['A:1:1'])).join('');
    backend.streams[0].send(flood + seatsFrame('SOLD', ['A:1:3']));
    await flush();
    expect(backend.snapshotCalls).toHaveLength(3);

    await act(async () => backend.snapshotCalls[1].answer('SSS'));
    expect(statusesOf(result.current.statuses)).not.toContain('sold,sold');
    await act(async () => backend.snapshotCalls[2].answer('AAS'));

    expect(statusesOf(result.current.statuses)).toBe('available,available,sold');
    expect(result.current.mode).toBe('live');
  });
});

describe('useSeatMap: a repair that fails', () => {
  const unreadable = 'event: seats\ndata: nope\n\n';

  it('anUnreadableFrameWhoseRepairFailsKeepsTheErrorAndTheNextPingRepairsTheMap', async () => {
    const { result } = await mountLive();
    backend.snapshotStatus = 500;
    backend.letters = 'AHA';

    backend.streams[0].send(unreadable);
    await flush();
    backend.streams[0].send(pingFrame());
    await flush();

    expect(result.current.mode).toBe('live');
    expect(result.current.error).toBeDefined();
    expect(statusesOf(result.current.statuses)).toBe('available,available,available');
    const callsWhileDown = backend.snapshotCalls.length;

    backend.snapshotStatus = 200;
    backend.holdSnapshots = true;
    backend.streams[0].send(pingFrame());
    await flush();
    expect(result.current.error).toBeDefined();
    await act(async () => backend.snapshotCalls.at(-1)?.answer('AHA'));

    expect(backend.snapshotCalls.length).toBe(callsWhileDown + 1);
    expect(statusesOf(result.current.statuses)).toBe('available,held,available');
    expect(result.current.error).toBeUndefined();
    expect(result.current.mode).toBe('live');
  });

  it('aRepairThatFailedIsNotRetriedByATimerFasterThanTheCheckPoll', async () => {
    await mountLive();
    backend.snapshotStatus = 500;
    backend.streams[0].send(unreadable);
    await flush();
    const callsAfterRepair = backend.snapshotCalls.length;

    await flush(30_000);

    expect(backend.snapshotCalls.length).toBe(callsAfterRepair);
  });

  it('aBufferOverflowWhoseRepairFailsIsRepairedByTheNextFrame', async () => {
    backend.holdSnapshots = true;
    const { result } = mount();
    await flush();
    await act(async () => backend.snapshotCalls[0].answer('AAA'));
    backend.streams[0].send(readyFrame());
    await flush();
    const flood = Array.from({ length: 501 }, (_, i) => seatsFrame(i % 2 === 0 ? 'HELD' : 'AVAILABLE', ['A:1:1'])).join('');
    backend.streams[0].send(flood);
    await flush();
    expect(backend.snapshotCalls).toHaveLength(3);
    await act(async () => backend.snapshotCalls[2].answer('AAA', 500));
    const afterTheFailure = backend.snapshotCalls.length;

    backend.streams[0].send(pingFrame());
    await flush();

    expect(backend.snapshotCalls).toHaveLength(afterTheFailure + 1);
    await act(async () => backend.snapshotCalls[afterTheFailure].answer('HAH'));
    expect(statusesOf(result.current.statuses)).toBe('held,available,held');
  });
});

describe('useSeatMap: the stream drops', () => {
  it('aStreamCutFallsBackToFiveSecondPollingAndReconnectsWithBackoff', async () => {
    const { result } = await mountLive();
    const before = backend.snapshotCalls.length;

    backend.streams[0].fail();
    await flush();
    expect(result.current.mode).toBe('polling');
    expect(backend.streams).toHaveLength(1);

    await flush(999);
    expect(backend.streams).toHaveLength(1);
    await flush(1);
    expect(backend.streams).toHaveLength(2);

    backend.streams[1].fail();
    await flush(1999);
    expect(backend.streams).toHaveLength(2);
    await flush(1);
    expect(backend.streams).toHaveLength(3);

    backend.streams[2].fail();
    await flush(3999);
    expect(backend.streams).toHaveLength(3);
    await flush(1);
    expect(backend.streams).toHaveLength(4);

    expect(backend.snapshotCalls.length - before).toBe(1);
    expect(result.current.mode).toBe('polling');
  });

  it('resyncReconnectsAndTakesANewSnapshot', async () => {
    const { result } = await mountLive();
    backend.letters = 'HAA';

    backend.streams[0].send(resyncFrame('RESTART'));
    await flush();
    expect(result.current.mode).toBe('polling');
    const before = backend.snapshotCalls.length;
    await flush(1000);
    expect(backend.streams).toHaveLength(2);

    backend.streams[1].send(readyFrame());
    await flush();

    expect(backend.snapshotCalls.length - before).toBe(1);
    expect(statusesOf(result.current.statuses)).toBe('held,available,available');
    expect(result.current.mode).toBe('live');
  });

  it('a401OnTheStreamNeverSignsTheUserOut', async () => {
    backend.streamStatus = 401;
    const { result } = mount();

    await flush(20_000);

    expect(session.signOutLocally).not.toHaveBeenCalled();
    expect(result.current.mode).toBe('polling');
    expect(backend.snapshotCalls.length).toBeGreaterThanOrEqual(4);
    expect(backend.fetch.mock.calls.filter(([url]) => String(url).includes('/api/realtime/')).length).toBeGreaterThan(2);
    expect(result.current.error).toBeUndefined();
  });

  it('theSnapshotKeepsReportingItsOwnErrorsSoTheCallerCanSignOut', async () => {
    backend.streamStatus = 401;
    backend.holdSnapshots = true;
    const { result } = mount();
    await flush();

    await act(async () => backend.snapshotCalls[0].answer('AAA', 401));

    expect((result.current.error as { status?: number }).status).toBe(401);
    expect(session.signOutLocally).not.toHaveBeenCalled();
  });
});

describe('useSeatMap: the back-off', () => {
  it('theBackOffCountsFromReadyNotFromTheRequest', async () => {
    mount();
    await flush();
    expect(backend.streams).toHaveLength(1);

    await flush(39_999);
    expect(backend.streams).toHaveLength(1);
    await flush(1000);
    expect(backend.streams).toHaveLength(1);
    await flush(1);
    expect(backend.streams).toHaveLength(2);

    await flush(40_000);
    await flush(1999);
    expect(backend.streams).toHaveLength(2);
    await flush(1);
    expect(backend.streams).toHaveLength(3);
  });
});

describe('useSeatMap: tokens', () => {
  it('tokenRenewalDoesNotOpenASecondStream', async () => {
    const { result, rerender } = await mountLive();

    session.token = 't2';
    session.expiresAt = nowSeconds() + 300;
    rerender();
    await flush();

    expect(backend.streams).toHaveLength(1);
    expect(backend.streams[0].signal.aborted).toBe(false);
    expect(result.current.mode).toBe('live');
    await elapse(60_000);
    expect(backend.streams).toHaveLength(1);
    expect(backend.snapshotCalls.at(-1)?.token).toBe('t2');
  });

  it('aTokenExpiredResyncReconnectsAtOnceAndNeverShowsThePollingText', async () => {
    const { result, rerender, modes } = await mountLive();
    const liveFrom = modes.length;
    await elapse(240_000);
    session.token = 't2';
    session.expiresAt = nowSeconds() + 300;
    rerender();
    await elapse(60_000);

    backend.streams[0].send(resyncFrame('TOKEN_EXPIRED'));
    backend.streams[0].end();
    await flush();

    expect(backend.streams).toHaveLength(2);
    expect(backend.streams[1].token).toBe('t2');
    backend.streams[1].send(readyFrame());
    await flush();
    await elapse(10_000);

    expect(result.current.mode).toBe('live');
    expect(modes.slice(liveFrom)).not.toContain('polling');
  });

  it('aTokenExpiredResyncWithoutARenewedTokenWaitsAndFallsBackAfterThreeSeconds', async () => {
    const { result, rerender } = await mountLive();

    backend.streams[0].send(resyncFrame('TOKEN_EXPIRED'));
    await flush();
    expect(result.current.mode).toBe('live');
    await flush(2999);
    expect(result.current.mode).toBe('live');
    await flush(1);
    expect(result.current.mode).toBe('polling');

    await flush(120_000);
    expect(backend.streams).toHaveLength(1);

    session.token = 't2';
    session.expiresAt = nowSeconds() + 300;
    rerender();
    await flush();
    expect(backend.streams).toHaveLength(2);
    expect(backend.streams[1].token).toBe('t2');
    backend.streams[1].send(readyFrame());
    await flush();
    expect(result.current.mode).toBe('live');
  });

  it('aFailedReconnectDuringTheGraceTimeGoesToPollingAtOnce', async () => {
    const { result, rerender } = await mountLive();
    backend.streams[0].send(resyncFrame('TOKEN_EXPIRED'));
    await flush();
    expect(result.current.mode).toBe('live');
    backend.streamStatus = 503;

    session.token = 't2';
    session.expiresAt = nowSeconds() + 300;
    rerender();
    await flush(100);

    expect(result.current.mode).toBe('polling');
  });

  it('aRenewedTokenThatCameBeforeTheSpentOneEndedIsNotTreatedAsSpent', async () => {
    const { rerender } = await mountLive();
    session.token = 't2';
    session.expiresAt = nowSeconds() + 300;
    rerender();
    await flush();

    backend.streams[0].send(resyncFrame('TOKEN_EXPIRED'));
    await flush();

    expect(backend.streams).toHaveLength(2);
    expect(backend.streams[1].token).toBe('t2');
  });
});

describe('useSeatMap: one stream per mount', () => {
  it('underStrictModeExactlyOneStreamIsRequestedAndItStaysOpen', async () => {
    mount({ strict: true });
    await flush();

    const requests = backend.fetch.mock.calls.filter(([url]) => String(url).includes('/api/realtime/'));
    expect(requests).toHaveLength(1);
    expect(backend.streams).toHaveLength(1);
    expect(backend.streams[0].signal.aborted).toBe(false);
  });

  it('unmountingClosesTheStreamAndStopsEverything', async () => {
    const { unmount } = await mountLive();
    const calls = backend.fetch.mock.calls.length;

    unmount();
    expect(backend.streams[0].signal.aborted).toBe(true);
    await flush(300_000);

    expect(backend.fetch.mock.calls.length).toBe(calls);
  });
});

describe('useSeatMap: the status while the stream connects', () => {
  it('saysNothingWhileTheStreamConnects', async () => {
    const { result, modes } = mount();
    expect(modes[0]).toBe('connecting');

    await flush(CONNECT_GRACE_MS - 1);

    expect(backend.streams).toHaveLength(1);
    expect(result.current.mode).toBe('connecting');
    expect(modes).not.toContain('polling');
    expect(backend.snapshotCalls).toHaveLength(1);
  });

  it('aConnectThatHasNotSaidReadyWithinTheGraceTimeSaysPolling', async () => {
    const { result } = mount();
    await flush(CONNECT_GRACE_MS - 1);
    expect(result.current.mode).toBe('connecting');

    await flush(1);

    expect(result.current.mode).toBe('polling');
    await flush(5000);
    expect(backend.snapshotCalls).toHaveLength(2);
  });

  it('aLateReadyAndTheFirstSnapshotStillMakeItLiveAfterThePollingText', async () => {
    const { result } = mount();
    await flush(CONNECT_GRACE_MS);
    expect(result.current.mode).toBe('polling');

    backend.streams[0].send(readyFrame());
    await flush();

    expect(result.current.mode).toBe('live');
  });

  it('aStreamRefusedBeforeReadySaysPollingAtOnce', async () => {
    backend.streamStatus = 503;
    const { result } = mount();

    await flush();

    expect(result.current.mode).toBe('polling');
  });

  it('aStreamThatFailsBeforeReadySaysPollingAtOnce', async () => {
    const { result } = mount();
    await flush();
    expect(result.current.mode).toBe('connecting');

    backend.streams[0].fail();
    await flush();

    expect(result.current.mode).toBe('polling');
  });

  it('aTokenThatCannotOpenAStreamSaysPollingOnlyAfterTheGraceTime', async () => {
    session = createSession('t1', null);
    const { result } = mount();

    await flush(CONNECT_GRACE_MS - 1);
    expect(result.current.mode).toBe('connecting');
    await flush(1);

    expect(backend.streams).toHaveLength(0);
    expect(result.current.mode).toBe('polling');
  });

  it('readyEndsTheGraceTimeSoASlowSnapshotStaysNeutral', async () => {
    backend.holdSnapshots = true;
    const { result } = mount();
    await flush();
    await act(async () => backend.snapshotCalls[0].answer('AAA'));
    backend.streams[0].send(readyFrame());
    await flush();

    await elapse(CONNECT_GRACE_MS * 8);

    expect(result.current.mode).toBe('connecting');
    await act(async () => backend.snapshotCalls.at(-1)?.answer('AAA'));
    expect(result.current.mode).toBe('live');
  });

  it('whileTheSnapshotAnswersNotFoundTheStreamIsUpSoItSaysNothingAndKeepsPollingEveryFiveSeconds', async () => {
    backend.snapshotStatus = 404;
    backend.snapshotCode = 'EVENT_NOT_OPEN';
    const { result, modes } = mount();
    await flush();
    backend.streams[0].send(readyFrame());
    await flush();
    expect(result.current.mode).toBe('connecting');
    expect(backend.snapshotCalls).toHaveLength(2);

    await elapse(5000);
    expect(backend.snapshotCalls).toHaveLength(3);
    await elapse(25_000);
    expect(backend.snapshotCalls).toHaveLength(8);

    expect(result.current.mode).toBe('connecting');
    expect(modes).not.toContain('polling');
    expect(result.current.statuses).toBeUndefined();

    backend.snapshotStatus = 200;
    await elapse(5000);
    expect(result.current.mode).toBe('live');
  });

  it('aStreamThatCameBackWhileTheEventIsNotOpenSaysNothing', async () => {
    const { result } = await mountLive();
    backend.snapshotStatus = 404;
    backend.streams[0].fail();
    await flush();
    expect(result.current.mode).toBe('polling');

    await flush(1000);
    expect(backend.streams).toHaveLength(2);
    backend.streams[1].send(readyFrame());
    await flush();

    expect(result.current.mode).toBe('connecting');
    expect(result.current.statuses).toBeDefined();
  });

  it('aNotFoundSnapshotSaysNothingEvenWhenTheStreamIsRefused', async () => {
    backend.streamStatus = 503;
    backend.snapshotStatus = 404;
    const { result } = mount();

    await flush(10_000);
    expect(result.current.mode).toBe('connecting');

    backend.snapshotStatus = 200;
    await flush(5000);
    expect(result.current.mode).toBe('polling');
  });
});

describe('useSeatMap: a frame proves the data path while live', () => {
  /** Live, then the 60 s check poll fails and no frame follows it. */
  async function liveWithAFailedCheckPoll(status = 500) {
    const view = await mountLive();
    backend.snapshotStatus = status;
    await elapse(60_000);
    expect(view.result.current.error).toBeDefined();
    expect(view.result.current.mode).toBe('live');
    return view;
  }

  it('aFailedCheckPollKeepsItsErrorWhenNoFrameArrives', async () => {
    const { result } = await liveWithAFailedCheckPoll();

    await flush(10_000);

    expect(result.current.error).toBeDefined();
    expect(result.current.mode).toBe('live');
  });

  it('aPingAfterAFailedCheckPollClearsItBecauseAFrameProvesTheDataPath', async () => {
    const { result } = await liveWithAFailedCheckPoll();

    backend.streams[0].send(pingFrame());
    await flush();

    expect(result.current.error).toBeUndefined();
  });

  it('aSeatsFrameAfterAFailedCheckPollClearsItBecauseAFrameProvesTheDataPath', async () => {
    const { result } = await liveWithAFailedCheckPoll();

    backend.streams[0].send(seatsFrame('HELD', ['A:1:2']));
    await flush();

    expect(result.current.error).toBeUndefined();
    expect(statusesOf(result.current.statuses)).toBe('available,held,available');
  });

  it('aSecondFailedCheckPollShowsItsErrorAgainAfterTheFirstWasCleared', async () => {
    const { result } = await liveWithAFailedCheckPoll();
    backend.streams[0].send(pingFrame());
    await flush();
    expect(result.current.error).toBeUndefined();

    await elapse(60_000);

    expect(result.current.error).toBeDefined();
  });

  it('aFrameWhileNotLiveKeepsTheError', async () => {
    backend.snapshotStatus = 500;
    const { result } = mount();
    await flush();
    backend.streams[0].send(readyFrame());
    await flush();
    expect(result.current.mode).toBe('connecting');
    expect(result.current.error).toBeDefined();

    backend.streams[0].send(pingFrame() + seatsFrame('HELD', ['A:1:2']));
    await flush();

    expect(result.current.error).toBeDefined();
  });

  it('aFrameNeverClearsAnUnauthorizedErrorBecauseTheCallerSignsOutOnIt', async () => {
    const { result } = await liveWithAFailedCheckPoll(401);

    backend.streams[0].send(pingFrame());
    await flush();

    expect((result.current.error as { status?: number }).status).toBe(401);
  });
});
