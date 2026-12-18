import { useEffect, useRef, useState } from 'react';
import { useNavigate } from 'react-router';
import { userManager } from './userManager';

export function CallbackPage() {
  const navigate = useNavigate();
  const started = useRef(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (started.current) return;
    started.current = true;
    userManager
      .signinCallback()
      .then((user) => navigate(typeof user?.state === 'string' ? user.state : '/', { replace: true }))
      .catch((e: unknown) => setError(e instanceof Error ? e.message : 'Đăng nhập thất bại'));
  }, [navigate]);

  return error ? <p role="alert">{error}</p> : <p>Đang đăng nhập…</p>;
}
