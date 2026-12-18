import { createContext, useContext } from 'react';
import type { User } from 'oidc-client-ts';

export interface AuthState {
  /** undefined: đang kiểm tra; null: chưa đăng nhập */
  user: User | null | undefined;
  login: () => Promise<void>;
  logout: () => Promise<void>;
  /** Xóa phiên cục bộ (không gọi Keycloak), dùng khi API trả 401. */
  signOutLocally: () => Promise<void>;
}

export const AuthContext = createContext<AuthState | null>(null);

export function useAuth(): AuthState {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
