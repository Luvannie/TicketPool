import { describe, expect, it } from 'vitest';
import type { BookingOutcome, BookingState, BookingView } from '../api/types';
import { bookingView, BOOKING_ID, CREATED_AT, FAILED_BOOKING_ID } from './fixtures';
import {
  DELAY_NOTICE_AFTER_MS,
  formatMoney,
  isTerminal,
  presentBooking,
  type Presentation,
} from './presentBooking';
import { failureFallback, failureText, nextText, stateText } from './text';

const CREATED_MS = Date.parse(CREATED_AT);
const FRESH_NOW = CREATED_MS + 10_000;
const KNOWN_CODES = [
  'SEAT_ALREADY_HELD',
  'SEAT_NOT_FOUND',
  'EVENT_NOT_OPEN',
  'CATALOG_UNAVAILABLE',
  'CARD_DECLINED',
  'PAYMENT_VOIDED',
  'PAYMENT_TIMEOUT',
  'HOLD_TIMEOUT',
] as const;
const CODES_WITHOUT_A_TEXT = [
  'INVALID_SEAT_REQUEST',
  'HOLD_ID_REUSED',
  'INVALID_PAYMENT_TOKEN',
  'INVALID_PAYMENT_REQUEST',
  'PAYMENT_ID_REUSED',
  'REFUND_REJECTED',
];

interface Row {
  name: string;
  view: BookingView;
  expected: Presentation;
}

function inProgress(headline: string, detail: string, canCancel: boolean): Presentation {
  return { headline, detail, live: 'status', tone: 'progress', terminal: false, canCancel, next: null, delayed: false };
}

function failed(detail: string): Presentation {
  return {
    headline: stateText.FAILED.headline,
    detail,
    live: 'alert',
    tone: 'failure',
    terminal: true,
    canCancel: false,
    next: { label: nextText.chooseOtherSeats, to: 'event' },
    delayed: false,
  };
}

function refundingDetail(code: (typeof KNOWN_CODES)[number]): string {
  return code === 'PAYMENT_TIMEOUT'
    ? stateText.REFUNDING.FAILED.paymentTimeout
    : failureText[code] + ' ' + stateText.REFUNDING.FAILED.progress;
}

function refundingWithCode(code: string | null, detail: string): Row {
  return {
    name: 'REFUNDING after FAILED, ' + String(code),
    view: bookingView({ state: 'REFUNDING', outcome: 'FAILED', failureCode: code }),
    expected: inProgress(stateText.REFUNDING.FAILED.headline, detail, false),
  };
}

const TWO_SEATS = ['C:4:13', 'C:4:14'];

const table: Record<BookingState, Row[]> = {
  PENDING: [
    {
      name: 'PENDING with two seats',
      view: bookingView({ state: 'PENDING', seats: TWO_SEATS }),
      expected: inProgress(stateText.PENDING.headline, stateText.PENDING.detail(2), true),
    },
  ],
  PAYMENT_PENDING: [
    {
      name: 'PAYMENT_PENDING',
      view: bookingView({ state: 'PAYMENT_PENDING', paymentDeadline: '2026-12-27T04:00:19.751640Z' }),
      expected: inProgress(stateText.PAYMENT_PENDING.headline, stateText.PAYMENT_PENDING.detail, true),
    },
  ],
  CONFIRMING: [
    {
      name: 'CONFIRMING',
      view: bookingView({ state: 'CONFIRMING' }),
      expected: inProgress(stateText.CONFIRMING.headline, stateText.CONFIRMING.detail, false),
    },
  ],
  REFUNDING: [
    {
      name: 'REFUNDING after CANCELLED',
      view: bookingView({ state: 'REFUNDING', outcome: 'CANCELLED' }),
      expected: inProgress(stateText.REFUNDING.CANCELLED.headline, stateText.REFUNDING.CANCELLED.detail, false),
    },
    {
      name: 'REFUNDING after EXPIRED',
      view: bookingView({ state: 'REFUNDING', outcome: 'EXPIRED' }),
      expected: inProgress(stateText.REFUNDING.EXPIRED.headline, stateText.REFUNDING.EXPIRED.detail, false),
    },
    ...KNOWN_CODES.map((code) => refundingWithCode(code, refundingDetail(code))),
    refundingWithCode('SOMETHING_NEW', failureFallback.withCode('SOMETHING_NEW') + ' ' + stateText.REFUNDING.FAILED.progress),
    refundingWithCode(null, failureFallback.withoutCode + ' ' + stateText.REFUNDING.FAILED.progress),
    {
      name: 'REFUNDING with no outcome is treated as a failed booking',
      view: bookingView({ state: 'REFUNDING', outcome: null, failureCode: 'CARD_DECLINED' }),
      expected: inProgress(stateText.REFUNDING.FAILED.headline, refundingDetail('CARD_DECLINED'), false),
    },
  ],
  CONFIRMED: [
    {
      name: 'CONFIRMED with two seats',
      view: bookingView({ state: 'CONFIRMED', seats: TWO_SEATS, amountMinor: 5000 }),
      expected: {
        headline: stateText.CONFIRMED.headline,
        detail: stateText.CONFIRMED.detail('C:4:13, C:4:14', '$50.00', BOOKING_ID),
        live: 'status',
        tone: 'success',
        terminal: true,
        canCancel: false,
        next: { label: nextText.backToEvents, to: 'events' },
        delayed: false,
      },
    },
  ],
  FAILED: [
    ...KNOWN_CODES.map((code) => ({
      name: 'FAILED ' + code,
      view: bookingView({ id: FAILED_BOOKING_ID, state: 'FAILED', failureCode: code }),
      expected: failed(failureText[code]),
    })),
    {
      name: 'FAILED with a code the text table does not know',
      view: bookingView({ state: 'FAILED', failureCode: 'SOMETHING_NEW' }),
      expected: failed(failureFallback.withCode('SOMETHING_NEW')),
    },
    {
      name: 'FAILED without a code',
      view: bookingView({ state: 'FAILED', failureCode: null }),
      expected: failed(failureFallback.withoutCode),
    },
  ],
  EXPIRED: [
    {
      name: 'EXPIRED',
      view: bookingView({ state: 'EXPIRED' }),
      expected: {
        headline: stateText.EXPIRED.headline,
        detail: stateText.EXPIRED.detail,
        live: 'alert',
        tone: 'failure',
        terminal: true,
        canCancel: false,
        next: { label: nextText.chooseSeatsAgain, to: 'event' },
        delayed: false,
      },
    },
  ],
  CANCELLED: [
    {
      name: 'CANCELLED',
      view: bookingView({ state: 'CANCELLED' }),
      expected: {
        headline: stateText.CANCELLED.headline,
        detail: stateText.CANCELLED.detail,
        live: 'status',
        tone: 'failure',
        terminal: true,
        canCancel: false,
        next: { label: nextText.backToEvent, to: 'event' },
        delayed: false,
      },
    },
  ],
};

const allRows = Object.values(table).flat();

describe('presentBooking table', () => {
  it('has rows for every state, and every row sits under its own state', () => {
    for (const [state, rows] of Object.entries(table)) {
      expect(rows.length, state).toBeGreaterThan(0);
      for (const row of rows) expect(row.view.state, row.name).toBe(state);
    }
  });

  it('covers exactly the failure codes of the text table', () => {
    expect(Object.keys(failureText).sort()).toEqual([...KNOWN_CODES].sort());
  });

  it.each(allRows.map((row) => [row.name, row] as const))('%s', (_name, row) => {
    expect(presentBooking(row.view, FRESH_NOW)).toStrictEqual(row.expected);
  });

  it('canCancel is true only for PENDING and PAYMENT_PENDING', () => {
    const cancellable = new Set(allRows.filter((row) => presentBooking(row.view, FRESH_NOW).canCancel).map((r) => r.view.state));

    expect([...cancellable].sort()).toEqual(['PAYMENT_PENDING', 'PENDING']);
  });

  it('an alert is raised only by FAILED and EXPIRED', () => {
    const alerting = new Set(allRows.filter((row) => presentBooking(row.view, FRESH_NOW).live === 'alert').map((r) => r.view.state));

    expect([...alerting].sort()).toEqual(['EXPIRED', 'FAILED']);
  });

  it('terminal agrees with isTerminal for every row', () => {
    for (const row of allRows) expect(presentBooking(row.view, FRESH_NOW).terminal, row.name).toBe(isTerminal(row.view.state));
  });
});

describe('failure texts', () => {
  it.each(CODES_WITHOUT_A_TEXT)('%s has no text of its own, so it falls back and shows the code', (code) => {
    const { detail } = presentBooking(bookingView({ state: 'FAILED', failureCode: code }), FRESH_NOW);

    expect(detail).toBe(failureFallback.withCode(code));
    expect(detail).toContain(code);
  });

  it.each(['toString', 'constructor', '__proto__', 'hasOwnProperty'])('the code %s is not looked up on the prototype', (code) => {
    const { detail } = presentBooking(bookingView({ state: 'FAILED', failureCode: code }), FRESH_NOW);

    expect(detail).toBe(failureFallback.withCode(code));
  });

  it('never prints the word null for a missing code', () => {
    for (const state of ['FAILED', 'REFUNDING'] as const) {
      const outcome: BookingOutcome = 'FAILED';
      const { detail } = presentBooking(bookingView({ state, outcome, failureCode: null }), FRESH_NOW);

      expect(detail, state).not.toMatch(/null|undefined/);
    }
  });
});

describe('REFUNDING wording', () => {
  const codes = [...KNOWN_CODES, ...CODES_WITHOUT_A_TEXT, 'SOMETHING_NEW', null];
  const outcomes: Array<BookingOutcome | null> = ['CANCELLED', 'EXPIRED', 'FAILED', null];
  const refunding = outcomes.flatMap((outcome) =>
    codes.map((code) => ({
      name: String(outcome) + ' / ' + String(code),
      view: bookingView({ state: 'REFUNDING', outcome, failureCode: code }),
    })),
  );

  it.each(refunding.map((row) => [row.name, row.view] as const))('%s says the refund is still in progress, never that it is done', (_name, view) => {
    const { detail } = presentBooking(view, FRESH_NOW);

    expect(detail).toMatch(/đang[^.]*hoàn lại/);
    expect(detail).not.toMatch(/đã (được )?hoàn lại/);
  });

  it('the finished states keep saying the refund is done', () => {
    expect(presentBooking(bookingView({ state: 'FAILED', failureCode: 'PAYMENT_TIMEOUT' }), FRESH_NOW).detail).toMatch(/đã được hoàn lại/);
    expect(presentBooking(bookingView({ state: 'EXPIRED' }), FRESH_NOW).detail).toMatch(/đã được hoàn lại/);
  });
});

describe('delayed', () => {
  const at = (ageMs: number) => CREATED_MS + ageMs;

  it('is true only for CONFIRMING and REFUNDING more than 180 s after createdAt', () => {
    const states: BookingState[] = ['PENDING', 'PAYMENT_PENDING', 'CONFIRMING', 'REFUNDING', 'CONFIRMED', 'FAILED', 'EXPIRED', 'CANCELLED'];
    const delayed = states.filter(
      (state) =>
        presentBooking(bookingView({ state, outcome: state === 'REFUNDING' ? 'CANCELLED' : null }), at(DELAY_NOTICE_AFTER_MS + 1)).delayed,
    );

    expect(delayed).toEqual(['CONFIRMING', 'REFUNDING']);
  });

  it('is false at exactly 180 s and true one millisecond later', () => {
    const view = bookingView({ state: 'CONFIRMING' });

    expect(presentBooking(view, at(DELAY_NOTICE_AFTER_MS)).delayed).toBe(false);
    expect(presentBooking(view, at(DELAY_NOTICE_AFTER_MS + 1)).delayed).toBe(true);
  });

  it('counts from createdAt, whatever updatedAt says', () => {
    const justUpdated = bookingView({ state: 'CONFIRMING', updatedAt: new Date(at(299_000)).toISOString() });
    const longAgoUpdated = bookingView({ state: 'CONFIRMING', updatedAt: CREATED_AT });

    expect(presentBooking(justUpdated, at(300_000)).delayed).toBe(true);
    expect(presentBooking(longAgoUpdated, at(10_000)).delayed).toBe(false);
    expect(presentBooking(bookingView({ state: 'CONFIRMING', updatedAt: '2000-01-01T00:00:00Z' }), at(10_000)).delayed).toBe(false);
  });

  it('keeps the headline, adds the notice with the reference after the detail', () => {
    const view = bookingView({ state: 'REFUNDING', outcome: 'EXPIRED' });

    const late = presentBooking(view, at(DELAY_NOTICE_AFTER_MS + 1));
    const early = presentBooking(view, at(1000));

    expect(late.headline).toBe(early.headline);
    expect(late.detail).toBe(early.detail + ' ' + stateText.delayed(BOOKING_ID));
    expect(late.live).toBe('status');
  });

  it('is false when createdAt cannot be read', () => {
    expect(presentBooking(bookingView({ state: 'CONFIRMING', createdAt: 'garbage' }), at(999_999)).delayed).toBe(false);
  });
});

describe('presentBooking is pure', () => {
  it('does not touch its input and gives the same answer twice', () => {
    const view = Object.freeze(bookingView({ state: 'CONFIRMED', seats: Object.freeze([...TWO_SEATS]) as string[] }));

    expect(presentBooking(view, FRESH_NOW)).toStrictEqual(presentBooking(view, FRESH_NOW));
  });
});

describe('isTerminal', () => {
  it.each([
    ['PENDING', false],
    ['PAYMENT_PENDING', false],
    ['CONFIRMING', false],
    ['REFUNDING', false],
    ['CONFIRMED', true],
    ['FAILED', true],
    ['EXPIRED', true],
    ['CANCELLED', true],
  ] as const)('%s is terminal: %s', (state, terminal) => {
    expect(isTerminal(state)).toBe(terminal);
  });
});

describe('formatMoney', () => {
  it('formats minor units of the server currency', () => {
    expect(formatMoney(2500, 'USD')).toBe('$25.00');
    expect(formatMoney(5, 'USD')).toBe('$0.05');
    expect(formatMoney(500, 'JPY')).toBe('¥500');
  });

  it('does not throw for a currency code Intl does not accept', () => {
    expect(formatMoney(2500, 'ZZ')).toBe('2500 ZZ');
  });
});
