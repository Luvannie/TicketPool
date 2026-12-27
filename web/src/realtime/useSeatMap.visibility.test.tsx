import { act, render } from '@testing-library/react';
import { StrictMode } from 'react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import {
  createBackend,
  createSession,
  nowSeconds,
  readyFrame,
  resyncFrame,
  sessionWrapper,
  type FakeSession,
} from './streamHarness.fixture';
import { CONNECT_GRACE_MS, useSeatMap, type SeatMap } from './useSeatMap';

const flush = (ms = 0) =>
  act(async () => {
    await vi.advanceTimersByTimeAsync(ms);
  });

let backend: ReturnType<typeof createBackend>;
let session: FakeSession;
let pageIs: 'visible' | 'hidden';

/** The tab goes to the background or comes back: the state the browser reports, then the event it fires. */
async function showPage(state: 'visible' | 'hidden') {
  pageIs = state;
  await act(async () => {
    document.dispatchEvent(new Event('visibilitychange'));
  });
}

beforeEach(() => {
  vi.useFakeTimers();
  vi.setSystemTime(new Date('2027-01-01T00:00:00Z'));
  vi.spyOn(Math, 'random').mockReturnValue(0);
  backend = createBackend();
  session = createSession('t1');
  vi.stubGlobal('fetch', backend.fetch);
  pageIs = 'visible';
  Object.defineProperty(document, 'visibilityState', { configurable: true, get: () => pageIs });
});

afterEach(() => {
  delete (document as { visibilityState?: unknown }).visibilityState;
  vi.useRealTimers();
  vi.unstubAllGlobals();
  vi.restoreAllMocks();
});

function mount(options: { strict?: boolean } = {}) {
  const modes: SeatMap['mode'][] = [];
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

async function mountLive(options: { strict?: boolean } = {}) {
  const view = mount(options);
  await flush();
  backend.streams[0].send(readyFrame());
  await flush();
  expect(view.result.current.mode).toBe('live');
  return view;
}

const streamRequests = () => backend.fetch.mock.calls.filter(([url]) => String(url).includes('/api/realtime/')).length;
const statusesOf = (statuses: Record<string, string> | undefined) => Object.values(statuses ?? {}).join(',');

describe('useSeatMap: a stream is open only while the page is visible', () => {
  it('opensNoStreamWhileThePageIsHiddenAndPollsEverySixtySeconds', async () => {
    pageIs = 'hidden';
    const { result } = mount();
    await flush();

    expect(streamRequests()).toBe(0);
    expect(backend.snapshotCalls).toHaveLength(1);
    expect(result.current.mode).toBe('connecting');

    await flush(59_999);
    expect(backend.snapshotCalls).toHaveLength(1);
    await flush(1);
    expect(backend.snapshotCalls).toHaveLength(2);
    await flush(300_000);

    expect(streamRequests()).toBe(0);
    expect(backend.snapshotCalls).toHaveLength(7);
    expect(result.current.mode).toBe('connecting');
    expect(statusesOf(result.current.statuses)).toBe('available,available,available');
  });

  it('aPageOpenedInTheBackgroundOpensExactlyOneStreamWhenItBecomesVisibleAndTakesASnapshotAtOnce', async () => {
    pageIs = 'hidden';
    const { result } = mount();
    await flush(5000);
    expect(streamRequests()).toBe(0);
    const snapshotsBefore = backend.snapshotCalls.length;
    backend.letters = 'AHA';

    await showPage('visible');
    await flush();

    expect(streamRequests()).toBe(1);
    expect(backend.snapshotCalls.length).toBe(snapshotsBefore + 1);
    expect(statusesOf(result.current.statuses)).toBe('available,held,available');
    expect(result.current.mode).toBe('connecting');

    backend.streams[0].send(readyFrame());
    await flush();

    expect(result.current.mode).toBe('live');
    expect(streamRequests()).toBe(1);
  });

  it('hidingTheTabClosesTheStreamAtOnceAndSaysNothingWhileItIsHidden', async () => {
    const { result, modes } = await mountLive();
    const shown = modes.length;

    await showPage('hidden');

    expect(backend.streams[0].signal.aborted).toBe(true);
    await flush(300_000);
    expect(streamRequests()).toBe(1);
    expect(result.current.mode).toBe('connecting');
    expect(modes.slice(shown)).not.toContain('polling');
    expect(modes.slice(shown)).not.toContain('live');
  });

  it('whileHiddenTheSnapshotIsTakenEverySixtySecondsNotEveryFive', async () => {
    await mountLive();
    await showPage('hidden');
    const before = backend.snapshotCalls.length;

    await flush(59_999);
    expect(backend.snapshotCalls).toHaveLength(before);
    await flush(1);

    expect(backend.snapshotCalls).toHaveLength(before + 1);
  });

  it('becomingVisibleAgainTakesASnapshotAtOnceAndOpensExactlyOneNewStream', async () => {
    const { result } = await mountLive();
    await showPage('hidden');
    await flush(30_000);
    expect(streamRequests()).toBe(1);
    const snapshotsBefore = backend.snapshotCalls.length;
    backend.letters = 'AAS';

    await showPage('visible');
    await flush();

    expect(streamRequests()).toBe(2);
    expect(backend.streams).toHaveLength(2);
    expect(backend.snapshotCalls.length).toBe(snapshotsBefore + 1);
    expect(statusesOf(result.current.statuses)).toBe('available,available,sold');

    backend.streams[1].send(readyFrame());
    await flush();
    expect(result.current.mode).toBe('live');
    expect(streamRequests()).toBe(2);
  });

  it('aSnapshotThatWasAskedForBeforeTheTabWasHiddenDoesNotMakeItLiveWhenItAnswersAfterTheTabCameBack', async () => {
    backend.holdSnapshots = true;
    const { result } = mount();
    await flush();
    backend.streams[0].send(readyFrame());
    await flush();
    expect(backend.snapshotCalls.length).toBeGreaterThanOrEqual(2);

    await showPage('hidden');
    await showPage('visible');
    await flush();
    expect(backend.streams).toHaveLength(2);
    await act(async () => {
      for (const call of backend.snapshotCalls) call.answer('AAA');
    });
    await flush();

    expect(result.current.mode).toBe('connecting');
    backend.streams[1].send(readyFrame());
    await flush();
    await act(async () => {
      for (const call of backend.snapshotCalls.slice(-1)) call.answer('AAA');
    });
    expect(result.current.mode).toBe('live');
  });

  it('aTabHiddenWhileItConnectsOpensNothingMoreAndNeverSaysPolling', async () => {
    const { result, modes } = mount();
    await flush();
    expect(streamRequests()).toBe(1);

    await showPage('hidden');
    await flush(CONNECT_GRACE_MS + 1000);

    expect(backend.streams[0].signal.aborted).toBe(true);
    expect(streamRequests()).toBe(1);
    expect(result.current.mode).toBe('connecting');
    expect(modes).not.toContain('polling');
  });

  it('aStreamThatFailsWhileTheTabIsHiddenIsNotRetriedUntilItIsVisible', async () => {
    backend.streamStatus = 503;
    mount();
    await flush();
    expect(streamRequests()).toBe(1);
    await showPage('hidden');

    await flush(200_000);
    expect(streamRequests()).toBe(1);

    backend.streamStatus = 200;
    await showPage('visible');
    await flush();
    expect(streamRequests()).toBe(2);
  });

  it('everyVisibleStretchOpensExactlyOneStream', async () => {
    await mountLive();
    for (let cycle = 1; cycle <= 4; cycle++) {
      await showPage('hidden');
      await flush(1000);
      await showPage('visible');
      await flush();
      expect(backend.streams).toHaveLength(cycle + 1);
      expect(backend.streams.filter((stream) => !stream.signal.aborted)).toHaveLength(1);
      backend.streams[cycle].send(readyFrame());
      await flush();
    }
    expect(streamRequests()).toBe(5);
  });

  it('visibilityChangesWithoutAChangeOfStateOpenNothing', async () => {
    await mountLive();
    const snapshotsBefore = backend.snapshotCalls.length;

    await showPage('visible');
    await flush(1000);

    expect(streamRequests()).toBe(1);
    expect(backend.snapshotCalls).toHaveLength(snapshotsBefore);
    expect(backend.streams[0].signal.aborted).toBe(false);
  });

  it('underStrictModeAShowOpensExactlyOneStreamAndTakesExactlyOneSnapshot', async () => {
    pageIs = 'hidden';
    mount({ strict: true });
    await flush(2000);
    expect(streamRequests()).toBe(0);
    const snapshotsBefore = backend.snapshotCalls.length;

    await showPage('visible');
    await flush();

    expect(streamRequests()).toBe(1);
    expect(backend.snapshotCalls).toHaveLength(snapshotsBefore + 1);
    expect(backend.streams[0].signal.aborted).toBe(false);

    await showPage('hidden');
    await showPage('visible');
    await flush();
    expect(streamRequests()).toBe(2);
    expect(backend.streams.filter((stream) => !stream.signal.aborted)).toHaveLength(1);
  });

  it('unmountingWhileHiddenLeavesNoListenerAndNoRequest', async () => {
    const { unmount } = await mountLive();
    await showPage('hidden');
    unmount();
    const calls = backend.fetch.mock.calls.length;

    await showPage('visible');
    await flush(300_000);

    expect(backend.fetch.mock.calls.length).toBe(calls);
  });
});

describe('useSeatMap: what a hide and a show must not forget', () => {
  it('aTokenThatTheServerJustEndedIsNotSentAgainAfterAHideAndAShow', async () => {
    const { rerender } = await mountLive();
    backend.streams[0].send(resyncFrame('TOKEN_EXPIRED'));
    await flush();
    expect(streamRequests()).toBe(1);

    await showPage('hidden');
    await showPage('visible');
    await flush(30_000);

    expect(streamRequests()).toBe(1);

    session.token = 't2';
    session.expiresAt = nowSeconds() + 300;
    rerender();
    await flush();
    expect(streamRequests()).toBe(2);
    expect(backend.streams[1].token).toBe('t2');
  });

  it('aRenewedTokenThatCameWhileHiddenIsTheOneTheNewStreamSends', async () => {
    const { rerender } = await mountLive();
    await showPage('hidden');
    session.token = 't2';
    session.expiresAt = nowSeconds() + 300;
    rerender();
    await flush(10_000);
    expect(streamRequests()).toBe(1);

    await showPage('visible');
    await flush();

    expect(streamRequests()).toBe(2);
    expect(backend.streams[1].token).toBe('t2');
  });

  it('aStreamThatKeepsFailingKeepsItsBackOffAcrossAHideAndAShow', async () => {
    backend.streamStatus = 503;
    mount();
    await flush();
    await flush(1000);
    expect(streamRequests()).toBe(2);
    await flush(2000);
    expect(streamRequests()).toBe(3);

    await showPage('hidden');
    await showPage('visible');
    await flush();
    expect(streamRequests()).toBe(4);

    await flush(7999);
    expect(streamRequests()).toBe(4);
    await flush(1);
    expect(streamRequests()).toBe(5);
  });
});
