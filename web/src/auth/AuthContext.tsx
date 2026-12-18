import { useEffect, useMemo, useState, type ReactNode } from 'react';
import type { User } from 'oidc-client-ts';
import { AuthContext, type AuthState } from './useAuth';
import { userManager } from './userManager';

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null | undefined>(undefined);

  useEffect(() => {
    let active = true;
    userManager.getUser().then((u) => {
      if (active) setUser(u && !u.expired ? u : null);
    });
    const onLoaded = (u: User) => setUser(u);
    const onGone = () => setUser(null);
    userManager.events.addUserLoaded(onLoaded);
    userManager.events.addUserUnloaded(onGone);
    userManager.events.addAccessTokenExpired(onGone);
    return () => {
      active = false;
      userManager.events.removeUserLoaded(onLoaded);
      userManager.events.removeUserUnloaded(onGone);
      userManager.events.removeAccessTokenExpired(onGone);
    };
  }, []);

  const value = useMemo<AuthState>(
    () => ({
      user,
      login: () => userManager.signinRedirect({ state: window.location.pathname }),
      logout: () => userManager.signoutRedirect(),
      signOutLocally: async () => {
        await userManager.removeUser();
        setUser(null);
      },
    }),
    [user],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}
