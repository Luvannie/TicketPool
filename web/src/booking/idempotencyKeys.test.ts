import { beforeEach, describe, expect, it, vi } from 'vitest';
import type { CreateBookingBody } from '../api/types';
import { CREATE_BODY, EVENT_ID } from './fixtures';
import { createIdempotencyStore, draftFingerprint, idempotencyStore } from './idempotencyKeys';

const STORAGE_KEY = 'tp.idem.v1';

function memoryStorage(initial: Record<string, string> = {}) {
  const items = new Map(Object.entries(initial));
  return {
    items,
    getItem: (key: string) => items.get(key) ?? null,
    setItem: (key: string, value: string) => {
      items.set(key, value);
    },
  };
}

function counter() {
  let n = 0;
  return () => 'key-' + ++n;
}

const draft = (overrides: Partial<CreateBookingBody> = {}): CreateBookingBody => ({
  ...CREATE_BODY,
  seats: ['C:4:13', 'C:4:14'],
  ...overrides,
});

describe('draftFingerprint', () => {
  it('ignores the order of the seats and does not reorder the caller seats', () => {
    const body = draft({ seats: ['C:4:14', 'C:4:13'] });

    expect(draftFingerprint(body)).toBe(draftFingerprint(draft()));
    expect(body.seats).toEqual(['C:4:14', 'C:4:13']);
  });

  it('tells apart another event, other seats and another payment token', () => {
    const base = draftFingerprint(draft());

    expect(draftFingerprint(draft({ eventId: 'another-event' }))).not.toBe(base);
    expect(draftFingerprint(draft({ seats: ['C:4:13'] }))).not.toBe(base);
    expect(draftFingerprint(draft({ paymentToken: 'test_declined' }))).not.toBe(base);
  });

  it('cannot confuse one seat that looks like two', () => {
    expect(draftFingerprint(draft({ seats: ['a,b'] }))).not.toBe(draftFingerprint(draft({ seats: ['a', 'b'] })));
  });
});

describe('createIdempotencyStore', () => {
  it('gives the same draft the same key, also from a new store over the same storage (a reload)', () => {
    const storage = memoryStorage();
    const first = createIdempotencyStore(storage, counter()).keyFor(draft());

    const afterReload = createIdempotencyStore(storage, counter());

    expect(afterReload.keyFor(draft())).toBe(first);
    expect(afterReload.keyFor(draft())).toBe(first);
  });

  it('draws one key per draft', () => {
    const newKey = vi.fn(counter());
    const store = createIdempotencyStore(memoryStorage(), newKey);

    store.keyFor(draft());
    store.keyFor(draft({ seats: ['C:4:14', 'C:4:13'] }));
    store.keyFor(draft());

    expect(newKey).toHaveBeenCalledTimes(1);
  });

  it('seat order does not matter', () => {
    const store = createIdempotencyStore(memoryStorage(), counter());

    expect(store.keyFor(draft({ seats: ['C:4:14', 'C:4:13'] }))).toBe(store.keyFor(draft()));
  });

  it('another token or other seats gives another key', () => {
    const store = createIdempotencyStore(memoryStorage(), counter());
    const keys = [
      store.keyFor(draft()),
      store.keyFor(draft({ paymentToken: 'test_declined' })),
      store.keyFor(draft({ seats: ['C:4:13'] })),
      store.keyFor(draft({ eventId: 'another-event' })),
    ];

    expect(new Set(keys).size).toBe(4);
  });

  it('forget(draft) rotates the key of that draft only', () => {
    const store = createIdempotencyStore(memoryStorage(), counter());
    const other = store.keyFor(draft({ seats: ['C:4:13'] }));
    const first = store.keyFor(draft());

    store.forget(draft());

    expect(store.keyFor(draft())).not.toBe(first);
    expect(store.keyFor(draft({ seats: ['C:4:13'] }))).toBe(other);
  });

  it('forgetBooking(id) rotates the key of the draft that produced it', () => {
    const store = createIdempotencyStore(memoryStorage(), counter());
    const unrelated = store.keyFor(draft({ seats: ['C:4:13'] }));
    const first = store.keyFor(draft());
    store.attach(draft(), 'booking-1');
    store.attach(draft({ seats: ['C:4:13'] }), 'booking-2');

    store.forgetBooking('booking-1');

    expect(store.keyFor(draft())).not.toBe(first);
    expect(store.keyFor(draft({ seats: ['C:4:13'] }))).toBe(unrelated);
  });

  it('forgetBooking of an old booking does not drop the newer key of the same draft', () => {
    const store = createIdempotencyStore(memoryStorage(), counter());
    store.keyFor(draft());
    store.attach(draft(), 'old');
    store.forgetBooking('old');
    const newer = store.keyFor(draft());
    store.attach(draft(), 'newer');

    store.forgetBooking('old');

    expect(store.keyFor(draft())).toBe(newer);
  });

  it('survives a reload with the booking id attached, and still forgets by booking', () => {
    const storage = memoryStorage();
    const before = createIdempotencyStore(storage, counter());
    const first = before.keyFor(draft());
    before.attach(draft(), 'booking-1');

    const after = createIdempotencyStore(storage, () => 'drawn-after-reload');
    after.forgetBooking('booking-1');

    expect(after.keyFor(draft())).toBe('drawn-after-reload');
    expect(first).toBe('key-1');
  });

  it('ignores attach for a draft that has no key', () => {
    const storage = memoryStorage();
    const store = createIdempotencyStore(storage, counter());

    store.attach(draft(), 'booking-1');

    expect(storage.items.has(STORAGE_KEY)).toBe(false);
    expect(store.keyFor(draft())).toBe('key-1');
  });

  it('writes under tp.idem.v1', () => {
    const storage = memoryStorage();

    createIdempotencyStore(storage, counter()).keyFor(draft());

    expect([...storage.items.keys()]).toEqual([STORAGE_KEY]);
  });
});

describe('createIdempotencyStore records by event', () => {
  const unresolved = (seats: string[], overrides: Partial<CreateBookingBody> = {}) => ({ ...draft({ seats }), ...overrides });

  it('unresolvedFor gives the request of a record without a booking id, sorted as the fingerprint is, until a booking is attached', () => {
    const store = createIdempotencyStore(memoryStorage(), counter());
    expect(store.unresolvedFor(EVENT_ID)).toBeNull();

    store.keyFor(draft({ seats: ['C:4:14', 'C:4:13'] }));
    expect(store.unresolvedFor(EVENT_ID)).toEqual(unresolved(['C:4:13', 'C:4:14']));

    store.attach(draft(), 'booking-1');
    expect(store.unresolvedFor(EVENT_ID)).toBeNull();
  });

  it('unresolvedFor ends when the record is forgotten, and sees only the event it is asked for', () => {
    const store = createIdempotencyStore(memoryStorage(), counter());
    store.keyFor(draft({ eventId: 'another-event' }));

    expect(store.unresolvedFor(EVENT_ID)).toBeNull();
    expect(store.unresolvedFor('another-event')).toEqual(unresolved(['C:4:13', 'C:4:14'], { eventId: 'another-event' }));
    store.forget(draft({ eventId: 'another-event' }));
    expect(store.unresolvedFor('another-event')).toBeNull();
  });

  it('createdFor gives the newest booking id of the event until that booking is forgotten', () => {
    const store = createIdempotencyStore(memoryStorage(), counter());
    expect(store.createdFor(EVENT_ID)).toBeNull();
    store.keyFor(draft());
    store.attach(draft(), 'booking-1');
    store.keyFor(draft({ seats: ['C:4:13'] }));
    store.attach(draft({ seats: ['C:4:13'] }), 'booking-2');
    store.keyFor(draft({ eventId: 'another-event' }));
    store.attach(draft({ eventId: 'another-event' }), 'booking-3');

    expect(store.createdFor(EVENT_ID)).toBe('booking-2');
    store.forgetBooking('booking-2');
    expect(store.createdFor(EVENT_ID)).toBe('booking-1');
    store.forgetBooking('booking-1');
    expect(store.createdFor(EVENT_ID)).toBeNull();
  });

  it('answers the same after a reload', () => {
    const storage = memoryStorage();
    const before = createIdempotencyStore(storage, counter());
    before.keyFor(draft());
    before.keyFor(draft({ seats: ['C:4:13'] }));
    before.attach(draft({ seats: ['C:4:13'] }), 'booking-1');

    const after = createIdempotencyStore(storage, counter());

    expect(after.unresolvedFor(EVENT_ID)).toEqual(unresolved(['C:4:13', 'C:4:14']));
    expect(after.createdFor(EVENT_ID)).toBe('booking-1');
  });

  it('ignores a record whose fingerprint it cannot read back', () => {
    const broken = JSON.stringify({
      'not json': { key: 'k1' },
      '[1,["a"],"test_ok"]': { key: 'k2' },
      ['["' + EVENT_ID + '",[1],"test_ok"]']: { key: 'k3' },
      ['["' + EVENT_ID + '",["a"],"bogus"]']: { key: 'k4' },
      ['["' + EVENT_ID + '",["a"]]']: { key: 'k5' },
    });
    const store = createIdempotencyStore(memoryStorage({ [STORAGE_KEY]: broken }), counter());

    expect(store.unresolvedFor(EVENT_ID)).toBeNull();
    expect(store.createdFor(EVENT_ID)).toBeNull();
  });
});

describe('createIdempotencyStore when storage misbehaves', () => {
  const unusable = (): Error => new DOMException('denied', 'SecurityError');

  it('keeps a stable in-memory key when storage throws on every call', () => {
    const storage = {
      getItem: () => {
        throw unusable();
      },
      setItem: () => {
        throw unusable();
      },
    };
    const store = createIdempotencyStore(storage, counter());

    const key = store.keyFor(draft());

    expect(store.keyFor(draft())).toBe(key);
    store.forget(draft());
    expect(store.keyFor(draft())).not.toBe(key);
  });

  it('keeps a stable key when only setItem throws (quota)', () => {
    const storage = {
      getItem: () => null,
      setItem: () => {
        throw unusable();
      },
    };
    const store = createIdempotencyStore(storage, counter());

    const key = store.keyFor(draft());

    expect(store.keyFor(draft())).toBe(key);
    store.attach(draft(), 'booking-1');
    store.forgetBooking('booking-1');
    expect(store.keyFor(draft())).not.toBe(key);
  });

  it('keeps a stable key when only getItem throws', () => {
    const storage = {
      getItem: () => {
        throw unusable();
      },
      setItem: vi.fn(),
    };
    const store = createIdempotencyStore(storage, counter());

    const key = store.keyFor(draft());

    expect(store.keyFor(draft())).toBe(key);
  });

  it.each([
    ['text that is not JSON', 'not json'],
    ['JSON that is not an object', '[1,2]'],
    ['an entry without a key', '{"x":{"bookingId":"b"}}'],
    ['an entry with a key of the wrong type', '{"x":{"key":7}}'],
    ['an entry with a booking id of the wrong type', '{"x":{"key":"k","bookingId":7}}'],
  ])('ignores %s and overwrites it with a good value', (_name, stored) => {
    const storage = memoryStorage({ [STORAGE_KEY]: stored });
    const store = createIdempotencyStore(storage, counter());

    const key = store.keyFor(draft());

    expect(key).toBe('key-1');
    expect(createIdempotencyStore(storage, counter()).keyFor(draft())).toBe(key);
  });

  it('does not share state between two stores over different storages', () => {
    const one = createIdempotencyStore(memoryStorage(), counter());
    const two = createIdempotencyStore(memoryStorage(), counter());

    one.keyFor(draft());

    expect(two.keyFor(draft({ eventId: EVENT_ID }))).toBe('key-1');
  });
});

describe('the default idempotencyStore', () => {
  beforeEach(() => sessionStorage.clear());

  it('draws UUIDs, keeps them in sessionStorage and gives them back', () => {
    const key = idempotencyStore.keyFor(draft());

    expect(key).toMatch(/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/);
    expect(key.length).toBeLessThanOrEqual(100);
    expect(idempotencyStore.keyFor(draft())).toBe(key);
    expect(sessionStorage.getItem(STORAGE_KEY)).toContain(key);
  });
});
