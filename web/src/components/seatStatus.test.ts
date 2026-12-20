import { describe, expect, it } from 'vitest';
import type { SeatSnapshot } from '../api/types';
import { countStatuses, statusesFromSnapshot } from './seatStatus';

const snapshot: SeatSnapshot = {
  eventId: 'e1',
  version: 7,
  sections: [
    { code: 'A', rows: [{ label: '1', seats: 'AHS' }, { label: '2', seats: 'AA' }] },
    { code: 'B', rows: [{ label: '1', seats: 'S' }] },
  ],
};

describe('statusesFromSnapshot', () => {
  it('maps each character to the status of the seat with the matching key', () => {
    const statuses = statusesFromSnapshot(snapshot);

    expect(statuses['A:1:1']).toBe('available');
    expect(statuses['A:1:2']).toBe('held');
    expect(statuses['A:1:3']).toBe('sold');
    expect(statuses['A:2:2']).toBe('available');
    expect(statuses['B:1:1']).toBe('sold');
  });

  it('treats an unknown character as unknown rather than available', () => {
    const odd: SeatSnapshot = { eventId: 'e', version: 0, sections: [{ code: 'A', rows: [{ label: '1', seats: 'X' }] }] };

    expect(statusesFromSnapshot(odd)['A:1:1']).toBe('unknown');
  });
});

describe('countStatuses', () => {
  it('counts seats per status', () => {
    expect(countStatuses(statusesFromSnapshot(snapshot))).toEqual({ available: 3, held: 1, sold: 2, unknown: 0 });
  });
});
