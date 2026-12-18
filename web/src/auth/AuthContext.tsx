import { createContext, useContext, useEffect, useMemo, useState, type ReactNode } from 'react';
import type { User } from 'oidc-client-ts';
import { userManager } from './userManager';

interface AuthState {
  /** undefined: đang kiểm tra; null: chưa đăng nhập */
  user: User | null | undefined;
  login: () => Promise<void>;
  logout: () => Promise<void>;
  /** Xóa phiên cục bộ (không gọi Keycloak), dùng khi API trả 401. */
  signOutLocally: () => Promise<void>;
}

const AuthContext = createContext<AuthState | null>(null);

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

export function useAuth(): AuthState {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
