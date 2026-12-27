export function pollIntervalMs(ageMs: number): number {
  if (!(ageMs >= 60_000)) return 1000;
  if (ageMs < 600_000) return 3000;
  return 10_000;
}
