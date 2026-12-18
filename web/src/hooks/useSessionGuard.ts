import { useEffect } from 'react';
import { isUnauthorized } from '../api/errors';
import { useAuth } from '../auth/AuthContext';
import type { AsyncState } from './useAsync';

/** A 401 from the API means the stored session is no longer valid: drop it so the UI offers sign-in. */
export function useSessionGuard(state: AsyncState<unknown>): void {
  const { signOutLocally } = useAuth();
  const unauthorized = state.status === 'error' && isUnauthorized(state.error);
  useEffect(() => {
    if (unauthorized) void signOutLocally();
  }, [unauthorized, signOutLocally]);
}
