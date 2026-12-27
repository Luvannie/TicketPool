import { act, render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { lazy, StrictMode, Suspense, type ReactElement } from 'react';
import { MemoryRouter, Route, Routes } from 'react-router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

const removeUser = vi.hoisted(() => vi.fn(() => Promise.resolve()));

vi.mock('../auth/userManager', () => ({
  userManager: {
    getUser: () =>
      Promise.resolve({ access_token: 'tok', expires_at: Math.floor(Date.now() / 1000) + 300, expired: false, profile: {} }),
    removeUser,
    signinRedirect: vi.fn(),
    signoutRedirect: vi.fn(),
    events: {
      addUserLoaded: vi.fn(),
      addUserUnloaded: vi.fn(),
      addAccessTokenExpired: vi.fn(),
      removeUserLoaded: vi.fn(),
      removeUserUnloaded: vi.fn(),
      removeAccessTokenExpired: vi.fn(),
    },
  },
}));

import { AuthProvider } from '../auth/AuthContext';
import { useAuth } from '../auth/useAuth';
import { bookingView } from '../booking/fixtures';
import { panelText, selectionText } from '../booking/text';
import { createBackend, pingFrame, readyFrame, resyncFrame, seatsFrame } from '../realtime/streamHarness.fixture';
import { realtimeText } from '../realtime/text';
import { EventDetailPage } from './EventDetailPage';

const event = { id: 'e1', title: 'Đêm nhạc', startsAt: '2027-01-01T19:00:00Z', venue: { id: 'v1', name: 'Nhà hát' } };
const layout = { eventId: 'e1', sections: [{ code: 'A', name: 'Khu A', rows: [{ label: '1', seatCount: 3 }] }] };
const json = (body: unknown, status = 200) => new Response(JSON.stringify(body), { status });

let backend: ReturnType<typeof createBackend>;
let answerPost: (response: Response) => void = () => {};
let posts = 0;

function stubApi() {
  backend = createBackend();
  posts = 0;
  vi.stubGlobal(
    'fetch',
    vi.fn((url: string, init?: RequestInit) => {
      if (init?.method === 'POST') {
        posts++;
        return new Promise<Response>((resolve) => {
          answerPost = resolve;
        });
      }
      if (url.endsWith('/layout')) return Promise.resolve(json(layout));
      if (url.includes('/api/realtime/') || url.includes('/api/inventory/')) return backend.fetch(url, init);
      return Promise.resolve(json(event));
    }),
  );
}

function Session() {
  const { user } = useAuth();
  return <p>{user === undefined ? 'checking' : user === null ? 'signed-out' : 'signed-in'}</p>;
}

function renderPage(options: { strict?: boolean } = {}) {
  const tree = (
    <MemoryRouter initialEntries={['/events/e1']}>
      <AuthProvider>
        <Session />
        <Routes>
          <Route path="/events/:id" element={<EventDetailPage />} />
        </Routes>
      </AuthProvider>
    </MemoryRouter>
  );
  render(options.strict ? <StrictMode>{tree}</StrictMode> : tree);
}

const status = (key: string) => screen.getByLabelText('Ghế ' + key).getAttribute('data-status');
const seatButton = (key: string) => screen.getByRole('button', { name: 'Ghế ' + key });
/** The realtime sentence's element is the first status region of the page, and it is empty while the stream connects. */
const realtimeStatus = () => screen.getAllByRole('status')[0];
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
const clicker = () => userEvent.setup({ advanceTimers: (ms) => vi.advanceTimersByTimeAsync(ms) });

async function renderLive(options: { strict?: boolean } = {}) {
  renderPage(options);
  await waitFor(() => expect(status('A:1:1')).toBe('available'));
  await waitFor(() => expect(backend.streams).toHaveLength(1));
  backend.streams[0].send(readyFrame());
  await waitFor(() => expect(screen.getByText(realtimeText.live)).toBeInTheDocument());
}

beforeEach(() => {
  removeUser.mockClear();
  sessionStorage.clear();
  vi.useFakeTimers({ shouldAdvanceTime: true });
  stubApi();
});
afterEach(() => {
  vi.useRealTimers();
  vi.unstubAllGlobals();
});

describe('EventDetailPage on the realtime stream', () => {
  it('showsTheLiveAndPollingStatusText', async () => {
    renderPage();
    await waitFor(() => expect(status('A:1:1')).toBe('available'));
    const element = realtimeStatus();
    expect(element).toHaveAttribute('role', 'status');
    expect(element).toBeEmptyDOMElement();
    expect(realtimeText).toEqual({
      live: 'Đang cập nhật trực tiếp.',
      polling: 'Mất kết nối trực tiếp, đang làm mới mỗi 5 giây.',
    });

    await waitFor(() => expect(backend.streams).toHaveLength(1));
    backend.streams[0].send(readyFrame());
    await waitFor(() => expect(element).toHaveTextContent(realtimeText.live));
    const changes: string[] = [];
    const observer = new MutationObserver(() => changes.push(element.textContent ?? ''));
    observer.observe(element, { childList: true, characterData: true, subtree: true });
    backend.streams[0].send(seatsFrame('HELD', ['A:1:2']) + seatsFrame('SOLD', ['A:1:3']) + seatsFrame('AVAILABLE', ['A:1:2']));
    await waitFor(() => expect(status('A:1:3')).toBe('sold'));
    await flush();

    expect(observer.takeRecords()).toEqual([]);
    expect(changes).toEqual([]);
    expect(element).toHaveTextContent(realtimeText.live);

    backend.streams[0].fail();
    await waitFor(() => expect(element).toHaveTextContent(realtimeText.polling));
    expect(element.isConnected).toBe(true);
    expect(screen.getAllByText(/trực tiếp/)).toHaveLength(1);
    observer.disconnect();
  });

  it('saysNothingWhileTheStreamConnectsAndTheElementStaysMounted', async () => {
    renderPage();
    await waitFor(() => expect(status('A:1:1')).toBe('available'));
    await waitFor(() => expect(backend.streams).toHaveLength(1));
    await flush(1000);

    const element = realtimeStatus();
    expect(element).toBeEmptyDOMElement();
    expect(screen.queryByText(realtimeText.polling)).not.toBeInTheDocument();

    backend.streams[0].send(readyFrame());
    await waitFor(() => expect(element).toHaveTextContent(realtimeText.live));
    expect(element.isConnected).toBe(true);
  });

  it('anEventThatIsNotOpenShowsNoRealtimeSentenceOnAConnectedStream', async () => {
    backend.snapshotStatus = 404;
    backend.snapshotCode = 'EVENT_NOT_OPEN';
    renderPage();
    await screen.findByText('Chưa mở bán.');
    await waitFor(() => expect(backend.streams).toHaveLength(1));
    backend.streams[0].send(readyFrame());
    await flush();

    await elapse(30_000);

    expect(screen.getByText('Chưa mở bán.')).toBeInTheDocument();
    expect(realtimeStatus()).toBeEmptyDOMElement();
    expect(screen.queryByText(realtimeText.polling)).not.toBeInTheDocument();
    expect(screen.queryByText(realtimeText.live)).not.toBeInTheDocument();
  });

  it('aPingClearsTheRefreshNoticeThatAFailedCheckPollLeftBesideTheLiveText', async () => {
    await renderLive();
    backend.snapshotStatus = 500;

    await elapse(60_000);
    expect(await screen.findByText('Không cập nhật được trạng thái ghế.')).toBeInTheDocument();
    expect(screen.getByText(realtimeText.live)).toBeInTheDocument();

    backend.streams[0].send(pingFrame());
    await waitFor(() => expect(screen.queryByText('Không cập nhật được trạng thái ghế.')).not.toBeInTheDocument());
    expect(screen.getByText(realtimeText.live)).toBeInTheDocument();
  });

  it('aSeatsHeldDeltaForTheUsersOwnSeatsDuringSubmitDoesNotPruneTheSelectionOrShowTheLostNotice', async () => {
    await renderLive();
    const user = clicker();
    await user.click(seatButton('A:1:1'));
    await user.click(seatButton('A:1:2'));
    await user.click(screen.getByRole('button', { name: panelText.submit }));
    expect(posts).toBe(1);

    backend.streams[0].send(seatsFrame('HELD', ['A:1:1', 'A:1:2']));
    await waitFor(() => expect(status('A:1:1')).toBe('held'));
    await flush();

    expect(status('A:1:2')).toBe('held');
    expect(screen.getByLabelText('Ghế A:1:1')).toHaveAttribute('aria-pressed', 'true');
    expect(screen.getByLabelText('Ghế A:1:2')).toHaveAttribute('aria-pressed', 'true');
    expect(screen.queryByText(selectionText.lost('A:1:1, A:1:2'), { exact: false })).not.toBeInTheDocument();
    expect(screen.queryByText(/không còn trống/)).not.toBeInTheDocument();

    await act(async () => {
      answerPost(json({ code: 'INVALID_BOOKING_REQUEST' }, 400));
    });
    await waitFor(() => expect(screen.getByLabelText('Ghế A:1:1')).toHaveAttribute('aria-pressed', 'false'));
    expect(screen.getByText(selectionText.lost('A:1:1, A:1:2'), { exact: false })).toBeInTheDocument();
  });

  it('theUsersOwnSeatsStayInTheSelectionWithoutANoticeWhileTheBookingPageIsStillLoading', async () => {
    let finishLoading: () => void = () => {};
    const BookingPage = lazy(
      () =>
        new Promise<{ default: () => ReactElement }>((resolve) => {
          finishLoading = () => resolve({ default: () => <p>trang đặt chỗ</p> });
        }),
    );
    render(
      <MemoryRouter initialEntries={['/events/e1']}>
        <AuthProvider>
          <Suspense fallback={<p>đang tải</p>}>
            <Routes>
              <Route path="/events/:id" element={<EventDetailPage />} />
              <Route path="/bookings/:id" element={<BookingPage />} />
            </Routes>
          </Suspense>
        </AuthProvider>
      </MemoryRouter>,
    );
    await waitFor(() => expect(status('A:1:1')).toBe('available'));
    await waitFor(() => expect(backend.streams).toHaveLength(1));
    backend.streams[0].send(readyFrame());
    await waitFor(() => expect(screen.getByText(realtimeText.live)).toBeInTheDocument());
    const user = clicker();
    await user.click(seatButton('A:1:1'));
    await user.click(seatButton('A:1:2'));
    await user.click(screen.getByRole('button', { name: panelText.submit }));
    backend.streams[0].send(seatsFrame('HELD', ['A:1:1', 'A:1:2']));
    await waitFor(() => expect(status('A:1:1')).toBe('held'));

    await act(async () => {
      answerPost(json(bookingView({ id: 'b1', eventId: 'e1' }), 202));
    });
    await flush();

    expect(screen.queryByText(/không còn trống/)).not.toBeInTheDocument();
    expect(screen.getByLabelText('Ghế A:1:1')).toHaveAttribute('aria-pressed', 'true');
    expect(screen.getByLabelText('Ghế A:1:2')).toHaveAttribute('aria-pressed', 'true');
    await act(async () => finishLoading());
    expect(await screen.findByText('trang đặt chỗ')).toBeInTheDocument();
  });

  it('aDeltaFromSomeoneElseHoldingASelectedSeatPrunesAndShowsTheNotice', async () => {
    await renderLive();
    const user = clicker();
    await user.click(seatButton('A:1:1'));
    await user.click(seatButton('A:1:2'));

    backend.streams[0].send(seatsFrame('HELD', ['A:1:1']));

    await waitFor(() => expect(status('A:1:1')).toBe('held'));
    await waitFor(() => expect(screen.getByLabelText('Ghế A:1:1')).toHaveAttribute('aria-pressed', 'false'));
    expect(screen.getByLabelText('Ghế A:1:2')).toHaveAttribute('aria-pressed', 'true');
    expect(screen.getByText(selectionText.lost('A:1:1'), { exact: false })).toBeInTheDocument();
  });

  it('aTabOpenedInTheBackgroundHoldsNoStreamAndSaysNothingUntilItIsShown', async () => {
    let pageIs = 'hidden';
    Object.defineProperty(document, 'visibilityState', { configurable: true, get: () => pageIs });
    try {
      renderPage();
      await waitFor(() => expect(status('A:1:1')).toBe('available'));
      await flush(10_000);
      expect(backend.streams).toHaveLength(0);
      expect(realtimeStatus()).toBeEmptyDOMElement();

      pageIs = 'visible';
      await act(async () => {
        document.dispatchEvent(new Event('visibilitychange'));
      });
      await waitFor(() => expect(backend.streams).toHaveLength(1));
      backend.streams[0].send(readyFrame());
      await waitFor(() => expect(screen.getByText(realtimeText.live)).toBeInTheDocument());
    } finally {
      delete (document as { visibilityState?: unknown }).visibilityState;
    }
  });

  it('underStrictModeExactlyOneStreamIsRequestedAndItStaysOpen', async () => {
    renderPage({ strict: true });
    await waitFor(() => expect(status('A:1:1')).toBe('available'));
    await waitFor(() => expect(backend.streams).toHaveLength(1));
    await flush(2000);

    const requests = vi.mocked(fetch).mock.calls.filter(([url]) => String(url).includes('/api/realtime/'));
    expect(requests).toHaveLength(1);
    expect(backend.streams).toHaveLength(1);
    expect(backend.streams[0].signal.aborted).toBe(false);
  });

  it('a401OnTheStreamNeverSignsTheUserOut', async () => {
    backend.streamStatus = 401;
    renderPage();
    await waitFor(() => expect(status('A:1:1')).toBe('available'));
    await flush(30_000);

    expect(screen.getByText('signed-in')).toBeInTheDocument();
    expect(removeUser).not.toHaveBeenCalled();
    expect(realtimeStatus()).toHaveTextContent(realtimeText.polling);
  });

  it('aSnapshotAnswered401WhileLiveStillSignsTheUserOut', async () => {
    await renderLive();
    backend.holdSnapshots = true;

    await elapse(60_000);
    expect(screen.getByText(realtimeText.live)).toBeInTheDocument();
    expect(backend.snapshotCalls.length).toBeGreaterThanOrEqual(3);
    await act(async () => backend.snapshotCalls.at(-1)?.answer('AAA', 401));

    await waitFor(() => expect(screen.getByText('signed-out')).toBeInTheDocument());
    expect(removeUser).toHaveBeenCalled();
  });

  it('aTokenExpiredResyncKeepsTheSelectionAndTheLiveText', async () => {
    await renderLive();
    const element = realtimeStatus();
    const user = clicker();
    await user.click(seatButton('A:1:1'));

    backend.streams[0].send(resyncFrame('TOKEN_EXPIRED'));
    await flush(100);

    expect(element).toHaveTextContent(realtimeText.live);
    expect(screen.getByLabelText('Ghế A:1:1')).toHaveAttribute('aria-pressed', 'true');
    expect(status('A:1:2')).toBe('available');
  });
});
