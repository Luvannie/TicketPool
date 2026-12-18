import { render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { afterEach, describe, expect, it, vi } from 'vitest';

const removeUser = vi.hoisted(() => vi.fn(() => Promise.resolve()));

vi.mock('../auth/userManager', () => ({
  userManager: {
    getUser: () => Promise.resolve({ access_token: 'stale', expired: false, profile: {} }),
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
import { EventListPage } from './EventListPage';

function Session() {
  const { user } = useAuth();
  return <p>{user === undefined ? 'checking' : user === null ? 'signed-out' : 'signed-in'}</p>;
}

function renderPage() {
  render(
    <MemoryRouter>
      <AuthProvider>
        <Session />
        <EventListPage />
      </AuthProvider>
    </MemoryRouter>,
  );
}

afterEach(() => vi.unstubAllGlobals());

describe('API responses during a session', () => {
  it('drops the session when the API answers 401', async () => {
    vi.stubGlobal('fetch', vi.fn(() => Promise.resolve(new Response('{}', { status: 401 }))));

    renderPage();

    await waitFor(() => expect(screen.getByText('signed-out')).toBeInTheDocument());
    expect(removeUser).toHaveBeenCalled();
  });

  it('keeps the session and explains a 403', async () => {
    removeUser.mockClear();
    vi.stubGlobal('fetch', vi.fn(() => Promise.resolve(new Response('{}', { status: 403 }))));

    renderPage();

    expect(await screen.findByRole('alert')).toHaveTextContent('Bạn không có quyền xem nội dung này.');
    expect(screen.getByText('signed-in')).toBeInTheDocument();
    expect(removeUser).not.toHaveBeenCalled();
  });
});
