export function pollIntervalMs(ageMs: number): number {
  if (!(ageMs >= 60_000)) return 1000;
  if (ageMs < 600_000) return 3000;
  return 10_000;
}

const BACKOFF_BASE_MS = 1000;
const BACKOFF_CAP_MS = 10_000;

export function backoffMs(failures: number): number {
  return Math.min(BACKOFF_BASE_MS * 2 ** failures, BACKOFF_CAP_MS);
}

export function pollDelayMs(ageMs: number, failures: number): number {
  return Math.max(pollIntervalMs(ageMs), backoffMs(failures));
}
