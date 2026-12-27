import type { CreateBookingBody } from '../api/types';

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
}

export function draftFingerprint(body: CreateBookingBody): string {
  return JSON.stringify([body.eventId, [...body.seats].sort(), body.paymentToken]);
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
  };
}

const sessionStore: Pick<Storage, 'getItem' | 'setItem'> = {
  getItem: (key) => window.sessionStorage.getItem(key),
  setItem: (key, value) => window.sessionStorage.setItem(key, value),
};

export const idempotencyStore = createIdempotencyStore(sessionStore, () => crypto.randomUUID());
