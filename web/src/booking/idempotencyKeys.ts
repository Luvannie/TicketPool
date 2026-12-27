import type { CreateBookingBody } from '../api/types';
import { PAYMENT_TEST_MODES } from './paymentModes';

const STORAGE_KEY = 'tp.idem.v1';

interface Entry {
  key: string;
  bookingId?: string;
}

type Entries = Readonly<Record<string, Entry>>;

export interface IdempotencyStore {
  keyFor(body: CreateBookingBody): string;
  attach(body: CreateBookingBody, bookingId: string): void;
  forget(body: CreateBookingBody): void;
  forgetBooking(bookingId: string): void;
  /** The request of this event that was sent and has no booking id yet: its outcome is unknown. */
  unresolvedFor(eventId: string): CreateBookingBody | null;
  /** The newest booking of this event that was created and has not been seen ending. */
  createdFor(eventId: string): string | null;
}

export function draftFingerprint(body: CreateBookingBody): string {
  return JSON.stringify([body.eventId, [...body.seats].sort(), body.paymentToken]);
}

function bodyOf(fingerprint: string): CreateBookingBody | null {
  let parsed: unknown;
  try {
    parsed = JSON.parse(fingerprint);
  } catch {
    return null;
  }
  if (!Array.isArray(parsed) || parsed.length !== 3) return null;
  const [eventId, seats, paymentToken] = parsed as unknown[];
  const token = PAYMENT_TEST_MODES.find((mode) => mode.token === paymentToken);
  if (typeof eventId !== 'string' || !Array.isArray(seats) || !seats.every((seat) => typeof seat === 'string') || !token) {
    return null;
  }
  return { eventId, seats: seats as string[], paymentToken: token.token };
}

function isEntry(value: unknown): value is Entry {
  if (typeof value !== 'object' || value === null) return false;
  const { key, bookingId } = value as { key?: unknown; bookingId?: unknown };
  return typeof key === 'string' && (bookingId === undefined || typeof bookingId === 'string');
}

function parseEntries(raw: string | null): Entries {
  if (raw === null) return {};
  let parsed: unknown;
  try {
    parsed = JSON.parse(raw);
  } catch {
    return {};
  }
  if (typeof parsed !== 'object' || parsed === null || Array.isArray(parsed)) return {};
  return Object.fromEntries(Object.entries(parsed).filter(([, value]) => isEntry(value)));
}

export function createIdempotencyStore(
  storage: Pick<Storage, 'getItem' | 'setItem'>,
  newKey: () => string,
): IdempotencyStore {
  let memory: Entries | null = null;

  const read = (): Entries => {
    if (memory !== null) return memory;
    try {
      return parseEntries(storage.getItem(STORAGE_KEY));
    } catch {
      memory = {};
      return memory;
    }
  };

  const write = (entries: Entries): void => {
    if (memory !== null) {
      memory = entries;
      return;
    }
    try {
      storage.setItem(STORAGE_KEY, JSON.stringify(entries));
    } catch {
      memory = entries;
    }
  };

  const without = (entries: Entries, drop: (fingerprint: string, entry: Entry) => boolean): Entries =>
    Object.fromEntries(Object.entries(entries).filter(([fingerprint, entry]) => !drop(fingerprint, entry)));

  return {
    keyFor(body) {
      const fingerprint = draftFingerprint(body);
      const entries = read();
      if (Object.hasOwn(entries, fingerprint)) return entries[fingerprint].key;
      const key = newKey();
      write({ ...entries, [fingerprint]: { key } });
      return key;
    },
    attach(body, bookingId) {
      const fingerprint = draftFingerprint(body);
      const entries = read();
      if (!Object.hasOwn(entries, fingerprint)) return;
      write({ ...entries, [fingerprint]: { ...entries[fingerprint], bookingId } });
    },
    forget(body) {
      const fingerprint = draftFingerprint(body);
      const entries = read();
      if (Object.hasOwn(entries, fingerprint)) write(without(entries, (candidate) => candidate === fingerprint));
    },
    forgetBooking(bookingId) {
      const entries = read();
      const remaining = without(entries, (_fingerprint, entry) => entry.bookingId === bookingId);
      if (Object.keys(remaining).length !== Object.keys(entries).length) write(remaining);
    },
    unresolvedFor(eventId) {
      for (const [fingerprint, entry] of Object.entries(read())) {
        const body = entry.bookingId === undefined ? bodyOf(fingerprint) : null;
        if (body?.eventId === eventId) return body;
      }
      return null;
    },
    createdFor(eventId) {
      const created = Object.entries(read()).filter(
        ([fingerprint, entry]) => entry.bookingId !== undefined && bodyOf(fingerprint)?.eventId === eventId,
      );
      return created.at(-1)?.[1].bookingId ?? null;
    },
  };
}

const sessionStore: Pick<Storage, 'getItem' | 'setItem'> = {
  getItem: (key) => window.sessionStorage.getItem(key),
  setItem: (key, value) => window.sessionStorage.setItem(key, value),
};

export const idempotencyStore = createIdempotencyStore(sessionStore, () => crypto.randomUUID());
