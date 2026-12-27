export function estimateSkewMs(serverTimeMs: number | null, receivedAtMs: number): number {
  return serverTimeMs === null ? 0 : serverTimeMs - receivedAtMs;
}

export function secondsLeft(expiresAtIso: string, nowMs: number, skewMs: number): number {
  const remainingMs = Date.parse(expiresAtIso) - (nowMs + skewMs);
  return Number.isFinite(remainingMs) ? Math.max(0, Math.ceil(remainingMs / 1000)) : 0;
}

export function formatClock(seconds: number): string {
  const whole = Math.max(0, Math.floor(seconds));
  return Math.floor(whole / 60) + ':' + String(whole % 60).padStart(2, '0');
}
