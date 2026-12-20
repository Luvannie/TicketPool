import type { SeatSnapshot } from '../api/types';
import { seatKey } from './seatKey';

export type SeatStatus = 'available' | 'held' | 'sold' | 'unknown';

const BY_CHAR: Record<string, SeatStatus> = { A: 'available', H: 'held', S: 'sold' };

export function statusesFromSnapshot(snapshot: SeatSnapshot): Record<string, SeatStatus> {
  const out: Record<string, SeatStatus> = {};
  for (const section of snapshot.sections) {
    for (const row of section.rows) {
      [...row.seats].forEach((ch, i) => {
        out[seatKey(section.code, row.label, i + 1)] = BY_CHAR[ch] ?? 'unknown';
      });
    }
  }
  return out;
}

export function countStatuses(statuses: Record<string, SeatStatus>): Record<SeatStatus, number> {
  const counts: Record<SeatStatus, number> = { available: 0, held: 0, sold: 0, unknown: 0 };
  for (const s of Object.values(statuses)) counts[s] += 1;
  return counts;
}
