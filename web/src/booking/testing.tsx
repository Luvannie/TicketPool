import type { User } from 'oidc-client-ts';
import type { ReactNode } from 'react';
import { MemoryRouter, useLocation } from 'react-router';
import { screen } from '@testing-library/react';
import { vi } from 'vitest';
import { AuthContext, type AuthState } from '../auth/useAuth';

export function createSession(token = 'tok', initialPath = '/') {
  const session = { token, signOutLocally: vi.fn(() => Promise.resolve()) };

  function Where() {
    return <output data-testid="location">{useLocation().pathname}</output>;
  }

  function Wrapper({ children }: { children: ReactNode }) {
    const value: AuthState = {
      user: { access_token: session.token } as User,
      login: () => Promise.resolve(),
      logout: () => Promise.resolve(),
      signOutLocally: session.signOutLocally,
    };
    return (
      <AuthContext.Provider value={value}>
        <MemoryRouter initialEntries={[initialPath]}>
          {children}
          <Where />
        </MemoryRouter>
      </AuthContext.Provider>
    );
  }

  return { session, Wrapper };
}

export const currentPath = () => screen.getByTestId('location').textContent;
