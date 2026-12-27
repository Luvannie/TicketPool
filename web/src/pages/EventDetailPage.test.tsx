import { act, render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import type { User } from 'oidc-client-ts';
import { MemoryRouter, Route, Routes, useNavigate } from 'react-router';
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
import { selectionText } from '../booking/text';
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

    expect(screen.getByRole('status')).toHaveTextContent(selectionText.counter(2, 8));
    expect(screen.getByRole('status')).toHaveTextContent('2/8');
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
    expect(screen.getByRole('status')).toHaveTextContent(selectionText.lost('A:1:1'));
    expect(screen.getByRole('status')).toHaveTextContent('1/8');
  });

  it('keeps the lost notice through the next poll that changes nothing', async () => {
    let seats = 'AAA';
    stubApi(() => json(snapshot(seats)));
    renderPage();
    await waitFor(() => expect(status('A:1:1')).toBe('available'));
    await clicker().click(seatButton('A:1:1'));
    seats = 'HAA';
    await act(async () => { await vi.advanceTimersByTimeAsync(5000); });
    await waitFor(() => expect(screen.getByRole('status')).toHaveTextContent(selectionText.lost('A:1:1')));

    await act(async () => { await vi.advanceTimersByTimeAsync(5000); });

    expect(screen.getByRole('status')).toHaveTextContent(selectionText.lost('A:1:1'));
  });

  it('a token refresh while 2 seats are selected keeps the selection', async () => {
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

    act(() => { void userLoaded?.({ access_token: 'tok-renewed', expired: false, profile: {} } as unknown as User); });

    expect(screen.getByText('Đang tải…')).toBeInTheDocument();
    await act(async () => { release(); });
    expect(await screen.findByRole('button', { name: 'Ghế A:1:1' })).toHaveAttribute('aria-pressed', 'true');
    expect(seatButton('A:1:2')).toHaveAttribute('aria-pressed', 'true');
    expect(screen.getByRole('status')).toHaveTextContent(selectionText.counter(2, 8));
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
    expect(screen.getByRole('status')).toHaveTextContent(selectionText.none);
  });
});
