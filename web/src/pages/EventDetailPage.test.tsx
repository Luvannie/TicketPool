import { act, render, screen, waitFor } from '@testing-library/react';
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
import { useAuth } from '../auth/useAuth';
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
