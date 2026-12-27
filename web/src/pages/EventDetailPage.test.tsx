import { act, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import type { User } from 'oidc-client-ts';
import { StrictMode } from 'react';
import { MemoryRouter, Route, Routes, useNavigate, useParams } from 'react-router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

const removeUser = vi.hoisted(() => vi.fn(() => Promise.resolve()));

vi.mock('../auth/userManager', () => ({
  userManager: {
    getUser: () => Promise.resolve({ access_token: 'tok', expired: false, profile: {} }),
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
import { userManager } from '../auth/userManager';
import { useAuth } from '../auth/useAuth';
import { bookingView } from '../booking/fixtures';
import { idempotencyStore } from '../booking/idempotencyKeys';
import { paymentModeLabels, panelText, problemText, selectionText } from '../booking/text';
import { realtimeText } from '../realtime/text';
import { EventDetailPage } from './EventDetailPage';

const event = { id: 'e1', title: 'Đêm nhạc', startsAt: '2027-01-01T19:00:00Z', venue: { id: 'v1', name: 'Nhà hát' } };
const layout = { eventId: 'e1', sections: [{ code: 'A', name: 'Khu A', rows: [{ label: '1', seatCount: 3 }] }] };
const snapshot = (seats: string) => ({ eventId: 'e1', version: 1, sections: [{ code: 'A', rows: [{ label: '1', seats }] }] });
const json = (body: unknown, status = 200) => new Response(JSON.stringify(body), { status });

type SeatsReply = () => Response;

function stubApi(seats: SeatsReply) {
  vi.stubGlobal(
    'fetch',
    vi.fn((url: string) => {
      if (url.endsWith('/layout')) return Promise.resolve(json(layout));
      if (url.endsWith('/seats')) return Promise.resolve(seats());
      return Promise.resolve(json(event));
    }),
  );
}

function Session() {
  const { user } = useAuth();
  return <p>{user === undefined ? 'checking' : user === null ? 'signed-out' : 'signed-in'}</p>;
}

function renderPage() {
  render(
    <MemoryRouter initialEntries={['/events/e1']}>
      <AuthProvider>
        <Session />
        <Routes>
          <Route path="/events/:id" element={<EventDetailPage />} />
        </Routes>
      </AuthProvider>
    </MemoryRouter>,
  );
}

const status = (key: string) => screen.getByLabelText('Ghế ' + key).getAttribute('data-status');
const realtimeTexts: readonly string[] = [...Object.values(realtimeText), ''];
const panelStatuses = () => screen.getAllByRole('status').filter((element) => !realtimeTexts.includes(element.textContent ?? ''));
const panelStatus = () => {
  const found = panelStatuses();
  expect(found).toHaveLength(1);
  return found[0];
};

beforeEach(() => {
  removeUser.mockClear();
  vi.useFakeTimers({ shouldAdvanceTime: true });
});
afterEach(() => {
  vi.useRealTimers();
  vi.unstubAllGlobals();
});

describe('EventDetailPage seat status', () => {
  it('colours seats from the snapshot and keeps the seat total line', async () => {
    stubApi(() => json(snapshot('AHS')));

    renderPage();

    expect(await screen.findByText('3 ghế')).toBeInTheDocument();
    await waitFor(() => expect(status('A:1:2')).toBe('held'));
    expect(status('A:1:1')).toBe('available');
    expect(status('A:1:3')).toBe('sold');
    expect(screen.getByText('1 ghế trống')).toBeInTheDocument();
  });

  it('refreshes the colours on the next poll', async () => {
    let seats = 'AAA';
    stubApi(() => json(snapshot(seats)));
    renderPage();
    await waitFor(() => expect(status('A:1:1')).toBe('available'));

    seats = 'SAA';
    await act(async () => { await vi.advanceTimersByTimeAsync(5000); });

    await waitFor(() => expect(status('A:1:1')).toBe('sold'));
  });

  it('says sales are not open and shows a neutral map on 404 EVENT_NOT_OPEN', async () => {
    stubApi(() => json({ code: 'EVENT_NOT_OPEN' }, 404));

    renderPage();

    expect(await screen.findByText('Chưa mở bán.')).toBeInTheDocument();
    expect(screen.getByText('3 ghế')).toBeInTheDocument();
    expect(status('A:1:1')).toBe('unknown');
  });

  it('drops the session when the seat poll answers 401', async () => {
    stubApi(() => json({}, 401));

    renderPage();

    await waitFor(() => expect(screen.getByText('signed-out')).toBeInTheDocument());
    expect(removeUser).toHaveBeenCalled();
  });

  it('reports a failed refresh without clearing the map', async () => {
    let fail = false;
    stubApi(() => (fail ? json({}, 500) : json(snapshot('AHS'))));
    renderPage();
    await waitFor(() => expect(status('A:1:2')).toBe('held'));

    fail = true;
    await act(async () => { await vi.advanceTimersByTimeAsync(5000); });

    expect(await screen.findByText('Không cập nhật được trạng thái ghế.')).toBeInTheDocument();
    expect(status('A:1:2')).toBe('held');
    expect(screen.getByText('3 ghế')).toBeInTheDocument();
  });

  it('reports a failure on the first poll but still shows the neutral map', async () => {
    stubApi(() => json({}, 500));

    renderPage();

    expect(await screen.findByText('Không cập nhật được trạng thái ghế.')).toBeInTheDocument();
    expect(status('A:1:1')).toBe('unknown');
  });

  it('never draws the previous event seats over the next event layout', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn((url: string) => {
        const id = /events\/(e\d)/.exec(url)?.[1] ?? 'e1';
        if (url.endsWith('/layout')) return Promise.resolve(json({ ...layout, eventId: id }));
        if (url.endsWith('/seats')) return id === 'e1' ? Promise.resolve(json(snapshot('SSS'))) : new Promise<Response>(() => {});
        return Promise.resolve(json({ ...event, id, title: 'Sự kiện ' + id }));
      }),
    );
    function Go() {
      const navigate = useNavigate();
      return <button onClick={() => void navigate('/events/e2')}>go</button>;
    }
    render(
      <MemoryRouter initialEntries={['/events/e1']}>
        <AuthProvider>
          <Go />
          <Routes>
            <Route path="/events/:id" element={<EventDetailPage />} />
          </Routes>
        </AuthProvider>
      </MemoryRouter>,
    );
    await waitFor(() => expect(status('A:1:1')).toBe('sold'));

    await act(async () => { screen.getByText('go').click(); });

    expect(await screen.findByText('Sự kiện e2')).toBeInTheDocument();
    expect(status('A:1:1')).toBe('unknown');
  });
});

describe('EventDetailPage seat selection', () => {
  const clicker = () => userEvent.setup({ advanceTimers: (ms) => vi.advanceTimersByTimeAsync(ms) });
  const seatButton = (key: string) => screen.getByRole('button', { name: 'Ghế ' + key });

  it('the counter reads "2/8" after two seats are selected', async () => {
    stubApi(() => json(snapshot('AAA')));
    renderPage();
    await waitFor(() => expect(status('A:1:1')).toBe('available'));
    const user = clicker();

    await user.click(seatButton('A:1:1'));
    await user.click(seatButton('A:1:3'));

    expect(panelStatus()).toHaveTextContent(selectionText.counter(2, 8));
    expect(panelStatus()).toHaveTextContent('2/8');
    expect(seatButton('A:1:1')).toHaveAttribute('aria-pressed', 'true');
    expect(seatButton('A:1:2')).toHaveAttribute('aria-pressed', 'false');
  });

  it('a selected seat that turns held in the next poll is removed and announced', async () => {
    let seats = 'AAA';
    stubApi(() => json(snapshot(seats)));
    renderPage();
    await waitFor(() => expect(status('A:1:1')).toBe('available'));
    const user = clicker();
    await user.click(seatButton('A:1:1'));
    await user.click(seatButton('A:1:2'));
    expect(seatButton('A:1:1')).toHaveAttribute('aria-pressed', 'true');

    seats = 'HAA';
    await act(async () => { await vi.advanceTimersByTimeAsync(5000); });

    await waitFor(() => expect(status('A:1:1')).toBe('held'));
    expect(seatButton('A:1:1')).toHaveAttribute('aria-pressed', 'false');
    expect(seatButton('A:1:2')).toHaveAttribute('aria-pressed', 'true');
    expect(panelStatus()).toHaveTextContent(selectionText.lost('A:1:1'));
    expect(panelStatus()).toHaveTextContent('1/8');
  });

  it('keeps the lost notice through the next poll that changes nothing', async () => {
    let seats = 'AAA';
    stubApi(() => json(snapshot(seats)));
    renderPage();
    await waitFor(() => expect(status('A:1:1')).toBe('available'));
    await clicker().click(seatButton('A:1:1'));
    seats = 'HAA';
    await act(async () => { await vi.advanceTimersByTimeAsync(5000); });
    await waitFor(() => expect(panelStatus()).toHaveTextContent(selectionText.lost('A:1:1')));

    await act(async () => { await vi.advanceTimersByTimeAsync(5000); });

    expect(panelStatus()).toHaveTextContent(selectionText.lost('A:1:1'));
  });

  it('a token refresh keeps the seat map mounted: the focused seat keeps focus and the selection stays', async () => {
    let hold: Promise<void> | null = null;
    vi.stubGlobal(
      'fetch',
      vi.fn((url: string) => {
        const answer = (body: unknown) => (hold ? hold.then(() => json(body)) : Promise.resolve(json(body)));
        if (url.endsWith('/layout')) return answer(layout);
        if (url.endsWith('/seats')) return Promise.resolve(json(snapshot('AAA')));
        return answer(event);
      }),
    );
    renderPage();
    await waitFor(() => expect(status('A:1:1')).toBe('available'));
    const user = clicker();
    await user.click(seatButton('A:1:1'));
    await user.click(seatButton('A:1:2'));
    let release = () => {};
    hold = new Promise<void>((resolve) => { release = resolve; });
    const userLoaded = vi.mocked(userManager.events.addUserLoaded).mock.calls.at(-1)?.[0];
    expect(userLoaded).toBeDefined();

    const focused = seatButton('A:1:2');
    act(() => focused.focus());

    act(() => { void userLoaded?.({ access_token: 'tok-renewed', expired: false, profile: {} } as unknown as User); });

    expect(screen.queryByText('Đang tải…')).not.toBeInTheDocument();
    expect(focused.isConnected).toBe(true);
    expect(document.activeElement).toBe(focused);
    await act(async () => { release(); });
    expect(seatButton('A:1:1')).toHaveAttribute('aria-pressed', 'true');
    expect(seatButton('A:1:2')).toHaveAttribute('aria-pressed', 'true');
    expect(seatButton('A:1:2')).toBe(focused);
    expect(document.activeElement).toBe(focused);
    expect(panelStatus()).toHaveTextContent(selectionText.counter(2, 8));
  });

  it('does not carry the selection over to another event', async () => {
    vi.stubGlobal(
      'fetch',
      vi.fn((url: string) => {
        const id = /events\/(e\d)/.exec(url)?.[1] ?? 'e1';
        if (url.endsWith('/layout')) return Promise.resolve(json({ ...layout, eventId: id }));
        if (url.endsWith('/seats')) return Promise.resolve(json({ ...snapshot('AAA'), eventId: id }));
        return Promise.resolve(json({ ...event, id, title: 'Sự kiện ' + id }));
      }),
    );
    function Go() {
      const navigate = useNavigate();
      return <button onClick={() => void navigate('/events/e2')}>go</button>;
    }
    render(
      <MemoryRouter initialEntries={['/events/e1']}>
        <AuthProvider>
          <Go />
          <Routes>
            <Route path="/events/:id" element={<EventDetailPage />} />
          </Routes>
        </AuthProvider>
      </MemoryRouter>,
    );
    await waitFor(() => expect(status('A:1:1')).toBe('available'));
    await clicker().click(seatButton('A:1:1'));
    expect(seatButton('A:1:1')).toHaveAttribute('aria-pressed', 'true');

    await act(async () => { screen.getByText('go').click(); });

    expect(await screen.findByText('Sự kiện e2')).toBeInTheDocument();
    await waitFor(() => expect(status('A:1:1')).toBe('available'));
    expect(seatButton('A:1:1')).toHaveAttribute('aria-pressed', 'false');
    expect(panelStatus()).toHaveTextContent(selectionText.none);
  });
});

describe('EventDetailPage booking panel', () => {
  const clicker = () => userEvent.setup({ advanceTimers: (ms) => vi.advanceTimersByTimeAsync(ms) });
  const seatButton = (key: string) => screen.getByRole('button', { name: 'Ghế ' + key });
  const created = () => Promise.resolve(json(bookingView({ id: 'b1', eventId: 'e1' }), 202));
  const sent = (post: { body: string }) => JSON.parse(post.body) as Record<string, unknown>;

  function stubBookingApi(seats: SeatsReply, post: (n: number) => Promise<Response>) {
    const posts: { headers: Record<string, string>; body: string }[] = [];
    vi.stubGlobal(
      'fetch',
      vi.fn((url: string, init?: RequestInit) => {
        if (init?.method === 'POST') {
          posts.push({ headers: init.headers as Record<string, string>, body: init.body as string });
          return post(posts.length);
        }
        const id = /events\/(e\d)/.exec(url)?.[1] ?? 'e1';
        if (url.endsWith('/layout')) return Promise.resolve(json({ ...layout, eventId: id }));
        if (url.endsWith('/seats')) return Promise.resolve(seats());
        return Promise.resolve(json({ ...event, id, title: 'Sự kiện ' + id }));
      }),
    );
    return posts;
  }

  function BookingStub() {
    return <p>{'đơn ' + (useParams().id ?? '')}</p>;
  }
  function Go() {
    const navigate = useNavigate();
    return (
      <>
        <button onClick={() => void navigate('/events/e2')}>go</button>
        <button onClick={() => void navigate('/events/e1')}>back</button>
      </>
    );
  }
  const frozenSeats = () =>
    within(screen.getByRole('list', { name: selectionText.listLabel }))
      .getAllByRole('listitem')
      .map((item) => item.textContent);
  function renderBookingPage(options: { strict?: boolean } = {}) {
    const tree = (
      <MemoryRouter initialEntries={['/events/e1']}>
        <AuthProvider>
          <Session />
          <Go />
          <Routes>
            <Route path="/events/:id" element={<EventDetailPage />} />
            <Route path="/bookings/:id" element={<BookingStub />} />
          </Routes>
        </AuthProvider>
      </MemoryRouter>
    );
    render(options.strict ? <StrictMode>{tree}</StrictMode> : tree);
  }

  beforeEach(() => sessionStorage.clear());

  it('posts the event id, the selected seats and the chosen test mode, then opens the booking', async () => {
    const posts = stubBookingApi(() => json(snapshot('AAA')), created);
    renderBookingPage();
    await waitFor(() => expect(status('A:1:1')).toBe('available'));
    const user = clicker();
    await user.click(seatButton('A:1:3'));
    await user.click(seatButton('A:1:1'));
    await user.click(screen.getByRole('radio', { name: paymentModeLabels.test_declined }));

    await user.click(screen.getByRole('button', { name: panelText.submit }));

    expect(await screen.findByText('đơn b1')).toBeInTheDocument();
    expect(posts).toHaveLength(1);
    expect(sent(posts[0])).toEqual({ eventId: 'e1', seats: ['A:1:3', 'A:1:1'], paymentToken: 'test_declined' });
    expect(posts[0].headers['Idempotency-Key']).toMatch(/^[0-9a-f-]{36}$/);
  });

  it('a network failure keeps the selection, and the retry sends the same key and body even when the next snapshot shows those seats held', async () => {
    let seats = 'AAA';
    const posts = stubBookingApi(
      () => json(snapshot(seats)),
      (n) => (n === 1 ? Promise.reject(new TypeError('Failed to fetch')) : created()),
    );
    renderBookingPage();
    await waitFor(() => expect(status('A:1:1')).toBe('available'));
    const user = clicker();
    await user.click(seatButton('A:1:1'));
    await user.click(seatButton('A:1:2'));
    await user.click(screen.getByRole('button', { name: panelText.submit }));
    expect(await screen.findByRole('alert')).toHaveTextContent(problemText.uncertain.create);

    seats = 'HHA';
    await act(async () => { await vi.advanceTimersByTimeAsync(5000); });
    await waitFor(() => expect(status('A:1:1')).toBe('held'));

    expect(seatButton('A:1:1')).toHaveAttribute('aria-pressed', 'true');
    expect(seatButton('A:1:2')).toHaveAttribute('aria-pressed', 'true');
    await user.click(screen.getByRole('button', { name: panelText.retry }));

    expect(await screen.findByText('đơn b1')).toBeInTheDocument();
    expect(posts).toHaveLength(2);
    expect(posts[1].headers['Idempotency-Key']).toBe(posts[0].headers['Idempotency-Key']);
    expect(posts[1].body).toBe(posts[0].body);
    expect(sent(posts[0]).seats).toEqual(['A:1:1', 'A:1:2']);
  });

  it('a 401 on create signs the session out', async () => {
    stubBookingApi(() => json(snapshot('AAA')), () => Promise.resolve(json({}, 401)));
    renderBookingPage();
    await waitFor(() => expect(status('A:1:1')).toBe('available'));
    const user = clicker();
    await user.click(seatButton('A:1:1'));

    await user.click(screen.getByRole('button', { name: panelText.submit }));

    await waitFor(() => expect(screen.getByText('signed-out')).toBeInTheDocument());
    expect(removeUser).toHaveBeenCalled();
  });

  it('resumes pruning with the newest snapshot as soon as a rejected request ends the suspension', async () => {
    let seats = 'AAA';
    let answer: (response: Response) => void = () => {};
    stubBookingApi(
      () => json(snapshot(seats)),
      () => new Promise<Response>((resolve) => { answer = resolve; }),
    );
    renderBookingPage();
    await waitFor(() => expect(status('A:1:1')).toBe('available'));
    const user = clicker();
    await user.click(seatButton('A:1:1'));
    await user.click(seatButton('A:1:2'));
    await user.click(screen.getByRole('button', { name: panelText.submit }));
    seats = 'HAA';
    await act(async () => { await vi.advanceTimersByTimeAsync(5000); });
    await waitFor(() => expect(status('A:1:1')).toBe('held'));
    expect(seatButton('A:1:1')).toHaveAttribute('aria-pressed', 'true');

    await act(async () => { answer(json({ code: 'INVALID_BOOKING_REQUEST' }, 400)); });

    await waitFor(() => expect(seatButton('A:1:1')).toHaveAttribute('aria-pressed', 'false'));
    expect(seatButton('A:1:2')).toHaveAttribute('aria-pressed', 'true');
    expect(panelStatus()).toHaveTextContent(selectionText.lost('A:1:1'));
    expect(screen.getByRole('alert')).toHaveTextContent(problemText.rejected);
  });

  it('keeps an unresolved request with its own event: another event has a normal panel, and coming back shows the request again', async () => {
    stubBookingApi(() => json(snapshot('AAA')), () => Promise.reject(new TypeError('Failed to fetch')));
    renderBookingPage();
    await waitFor(() => expect(status('A:1:1')).toBe('available'));
    const user = clicker();
    await user.click(seatButton('A:1:1'));
    await user.click(screen.getByRole('button', { name: panelText.submit }));
    expect(await screen.findByRole('button', { name: panelText.retry })).toBeInTheDocument();

    await act(async () => { screen.getByText('go').click(); });

    expect(await screen.findByText('Sự kiện e2')).toBeInTheDocument();
    await waitFor(() => expect(status('A:1:1')).toBe('available'));
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: panelText.retry })).not.toBeInTheDocument();
    expect(screen.getByRole('button', { name: panelText.submit })).toBeDisabled();

    await act(async () => { screen.getByText('back').click(); });

    expect(await screen.findByRole('button', { name: panelText.retry })).toBeEnabled();
    expect(frozenSeats()).toEqual(['A:1:1']);
    expect(screen.getByRole('alert')).toHaveTextContent(problemText.uncertain.create);
  });

  it('after a 504 the panel keeps showing the request that has no known result, and no click can start another booking', async () => {
    const posts = stubBookingApi(
      () => json(snapshot('AAA')),
      (n) => (n === 1 ? Promise.resolve(json({}, 504)) : created()),
    );
    renderBookingPage();
    await waitFor(() => expect(status('A:1:1')).toBe('available'));
    const user = clicker();
    await user.click(seatButton('A:1:1'));
    await user.click(screen.getByRole('radio', { name: paymentModeLabels.test_declined }));
    await user.click(screen.getByRole('button', { name: panelText.submit }));
    expect(await screen.findByRole('alert')).toHaveTextContent(problemText.uncertain.create);

    await user.click(seatButton('A:1:1'));
    await user.click(seatButton('A:1:3'));

    expect(screen.queryByRole('button', { name: panelText.submit })).not.toBeInTheDocument();
    expect(frozenSeats()).toEqual(['A:1:1']);
    expect(screen.getByRole('radio', { name: paymentModeLabels.test_declined })).toBeChecked();
    expect(screen.getByRole('radio', { name: paymentModeLabels.test_ok })).toBeDisabled();
    await user.click(screen.getByRole('button', { name: panelText.retry }));

    expect(await screen.findByText('đơn b1')).toBeInTheDocument();
    expect(posts).toHaveLength(2);
    expect(posts[1].body).toBe(posts[0].body);
    expect(sent(posts[1])).toEqual({ eventId: 'e1', seats: ['A:1:1'], paymentToken: 'test_declined' });
    expect(posts[1].headers['Idempotency-Key']).toBe(posts[0].headers['Idempotency-Key']);
  });

  it('after a reload the unresolved request of the event is back, and the resend sends it with its own key', async () => {
    const key = idempotencyStore.keyFor({ eventId: 'e1', seats: ['A:1:1', 'A:1:2'], paymentToken: 'test_slow' });
    const posts = stubBookingApi(() => json(snapshot('AAA')), created);
    renderBookingPage();
    await waitFor(() => expect(status('A:1:1')).toBe('available'));

    expect(screen.getByRole('alert')).toHaveTextContent(problemText.uncertain.create);
    expect(frozenSeats()).toEqual(['A:1:1', 'A:1:2']);
    expect(screen.getByRole('radio', { name: paymentModeLabels.test_slow })).toBeChecked();
    await clicker().click(screen.getByRole('button', { name: panelText.retry }));

    expect(await screen.findByText('đơn b1')).toBeInTheDocument();
    expect(posts).toHaveLength(1);
    expect(posts[0].headers['Idempotency-Key']).toBe(key);
    expect(sent(posts[0])).toEqual({ eventId: 'e1', seats: ['A:1:1', 'A:1:2'], paymentToken: 'test_slow' });
  });

  describe('a booking the server created while the user was away', () => {
    async function leaveDuringTheRequest() {
      let answer: (response: Response) => void = () => {};
      stubBookingApi(() => json(snapshot('AAA')), () => new Promise<Response>((resolve) => { answer = resolve; }));
      renderBookingPage();
      await waitFor(() => expect(status('A:1:1')).toBe('available'));
      const user = clicker();
      await user.click(seatButton('A:1:1'));
      await user.click(screen.getByRole('button', { name: panelText.submit }));
      await act(async () => { screen.getByText('go').click(); });
      expect(await screen.findByText('Sự kiện e2')).toBeInTheDocument();
      await act(async () => { answer(created202('late')); });
    }
    const created202 = (id: string) => json(bookingView({ id, eventId: 'e1' }), 202);
    const comeBack = async () => {
      await act(async () => { screen.getByText('back').click(); });
      expect(await screen.findByText('Sự kiện e1')).toBeInTheDocument();
    };

    it('is announced, with a link to it, when the user comes back to that event', async () => {
      await leaveDuringTheRequest();

      await comeBack();

      expect(await screen.findByRole('link', { name: panelText.createdLink })).toHaveAttribute('href', '/bookings/late');
      expect(screen.getByText(panelText.created, { exact: false })).toBeInTheDocument();
      expect(panelStatuses()).toHaveLength(1);
      expect(screen.getByRole('button', { name: panelText.submit })).toBeInTheDocument();
    });

    it('is no longer announced once the booking page has seen it end', async () => {
      await leaveDuringTheRequest();
      idempotencyStore.forgetBooking('late');

      await comeBack();

      await waitFor(() => expect(status('A:1:1')).toBe('available'));
      expect(screen.queryByRole('link', { name: panelText.createdLink })).not.toBeInTheDocument();
      expect(screen.queryByText(panelText.created, { exact: false })).not.toBeInTheDocument();
    });

    it('is not announced on the other event', async () => {
      await leaveDuringTheRequest();

      expect(screen.queryByRole('link', { name: panelText.createdLink })).not.toBeInTheDocument();
    });
  });

  it('shows no panel and one status region when the event is not open', async () => {
    stubApi(() => json({ code: 'EVENT_NOT_OPEN' }, 404));

    renderPage();

    expect(await screen.findByText('Chưa mở bán.')).toBeInTheDocument();
    expect(screen.queryByRole('form')).not.toBeInTheDocument();
    expect(panelStatuses()).toHaveLength(1);
  });

  it('puts a failed seat refresh into the one status region of the panel', async () => {
    let fail = false;
    stubApi(() => (fail ? json({}, 500) : json(snapshot('AAA'))));
    renderPage();
    await waitFor(() => expect(status('A:1:1')).toBe('available'));

    fail = true;
    await act(async () => { await vi.advanceTimersByTimeAsync(5000); });

    const notice = await screen.findByText('Không cập nhật được trạng thái ghế.');
    expect(panelStatuses()).toHaveLength(1);
    expect(panelStatus()).toContainElement(notice);
    expect(panelStatus()).toHaveTextContent(selectionText.none);
  });

  it('under StrictMode one click sends one POST and opens the booking', async () => {
    const posts = stubBookingApi(() => json(snapshot('AAA')), created);
    renderBookingPage({ strict: true });
    await waitFor(() => expect(status('A:1:1')).toBe('available'));
    const user = clicker();
    await user.click(seatButton('A:1:1'));

    await user.click(screen.getByRole('button', { name: panelText.submit }));

    expect(await screen.findByText('đơn b1')).toBeInTheDocument();
    expect(posts).toHaveLength(1);
  });
});
