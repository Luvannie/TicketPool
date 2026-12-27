import { readFileSync } from 'node:fs';
import path from 'node:path';
import type { SseFrame } from './sseParser';

/** The golden stream written by the realtime service tests: the contract the reader is held to. */
export const GOLDEN_PATH = path.resolve(
  import.meta.dirname,
  '../../../services/realtime/src/test/resources/contract/stream-frames.txt',
);

export const goldenText = readFileSync(GOLDEN_PATH, 'utf8');

const EVENT_ID = 'e0000000-0000-4000-8000-000000000001';

/** What the golden text means, written out by hand so no test compares the parser with itself. */
export const goldenFrames: readonly SseFrame[] = [
  { event: 'ready', data: JSON.stringify({ heartbeatSeconds: 15 }) },
  { event: 'seats', data: JSON.stringify({ eventId: EVENT_ID, status: 'HELD', seats: ['A:1:1'], version: 6341 }) },
  {
    event: 'seats',
    data: JSON.stringify({ eventId: EVENT_ID, status: 'AVAILABLE', seats: ['C:4:15'], version: 6342, reason: 'RELEASED' }),
  },
  { event: 'ping', data: '{}' },
  { event: 'resync', data: JSON.stringify({ reason: 'OVERFLOW' }) },
];
