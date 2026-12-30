import { act, render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import type { User } from 'oidc-client-ts';
import { StrictMode, type ReactNode } from 'react';
import { MemoryRouter, Route, Routes } from 'react-router';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';

const removeUser = vi.hoisted(() => vi.fn(() => Promise.resolve()));
const getUser = vi.hoisted(() => vi.fn());

vi.mock('../auth/userManager', () => ({
  userManager: {
    getUser,
    removeUser,
    signinRedirect: vi.fn(),
    signoutRedirect: vi.fn(),
    events: {
      addUserLoaded: vi.fn(),
      addUserUnloaded: vi.fn(),
      addAccessTokenExpired: vi.fn(),
      removeUserLoaded: vi.fn(),
      removeUserUnloaded: vi.fn(),
      removeAccessTokenExpired: vi.fn(),
    },
  },
}));

import type { BookingView } from '../api/types';
import { AuthContext, type AuthState } from '../auth/useAuth';
import { App } from '../App';
import {
  bookingView,
  BOOKING_ID,
  CANCELLED_WIRE,
  CANCEL_WIRE,
  CONFIRMED_WIRE,
  CREATE_BODY,
  EVENT_ID,
  FAILED_WIRE,
  PAYMENT_PENDING_WIRE,
  PENDING_WIRE,
  PROBLEM_404,
  PROBLEM_409,
} from '../booking/fixtures';
import { idempotencyStore } from '../booking/idempotencyKeys';
import {
  bookingPageText,
  cancelText,
  countdownText,
  failureText,
  nextText,
  problemText,
  sessionText,
  stateText,
  ticketText,
} from '../booking/text';
import { BookingPage } from './BookingPage';

const NOW = Date.parse('2026-12-27T03:58:18.000Z');
const TICKET_WIRE =
  '{"bookingId":"a04a11f9-a58f-4f5c-9976-56403dcdfc7e","eventId":"e0000000-0000-4000-8000-000000000001","ticketCode":"TP-A04A11F9","seats":["C:4:13"]}';
const view = (overrides: Partial<BookingView> = {}) => JSON.stringify(bookingView(overrides));
const countdownLabel = (content: string) => content.startsWith(countdownText.remaining(''));

type Reply = string | Error | 'pending' | { status: number; body?: string };

function serve(script: { get: Reply[]; cancel?: Reply[]; skewMs?: number }) {
  const get = [...script.get];
  const cancel = [...(script.cancel ?? [CANCEL_WIRE])];
  const calls = { get: 0, cancel: 0 };
  const next = (list: Reply[]): Reply => (list.length > 1 ? list.shift()! : list[0]);
  const respond = (reply: Reply): Promise<Response> => {
    if (reply instanceof Error) return Promise.reject(reply);
    if (reply === 'pending') return new Promise<Response>(() => {});
    const headers = new Headers({ 'Content-Type': 'application/json' });
    if (script.skewMs !== undefined) headers.set('Date', new Date(Date.now() + script.skewMs).toUTCString());
    if (typeof reply === 'string') return Promise.resolve(new Response(reply, { status: 200, headers }));
    return Promise.resolve(new Response(reply.body ?? '', { status: reply.status, headers }));
  };
  const fetchMock = vi.fn((url: string, init?: RequestInit) => {
    if (url.endsWith('/cancel') && init?.method === 'POST') {
      calls.cancel++;
      return respond(next(cancel));
    }
    if (url.includes('/api/bookings/') && init?.method === 'GET') {
      calls.get++;
      return respond(next(get));
    }
    return Promise.resolve(new Response('{}', { status: 404 }));
  });
  vi.stubGlobal('fetch', fetchMock);
  return {
    calls,
    fetchMock,
    setGet: (...replies: Reply[]) => get.splice(0, get.length, ...replies),
  };
}

function Session({ children, signOutLocally }: { children: ReactNode; signOutLocally: () => Promise<void> }) {
  const value: AuthState = {
    user: { access_token: 'tok' } as User,
    login: () => Promise.resolve(),
    logout: () => Promise.resolve(),
    signOutLocally,
  };
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

function renderPage(options: { id?: string; strict?: boolean } = {}) {
  const signOutLocally = vi.fn(() => Promise.resolve());
  const tree = (
    <MemoryRouter initialEntries={['/bookings/' + (options.id ?? BOOKING_ID)]}>
      <Session signOutLocally={signOutLocally}>
        <Routes>
          <Route path="/bookings/:id" element={<BookingPage />} />
          <Route path="/events/:id" element={<p>trang sự kiện</p>} />
          <Route path="/" element={<p>trang danh sách</p>} />
        </Routes>
      </Session>
    </MemoryRouter>
  );
  render(options.strict ? <StrictMode>{tree}</StrictMode> : tree);
  return { signOutLocally };
}

const advance = (ms: number) =>
  act(async () => {
    await vi.advanceTimersByTimeAsync(ms);
  });
const clicker = () => userEvent.setup({ advanceTimers: (ms) => vi.advanceTimersByTimeAsync(ms) });
const headline = (name: string) => screen.findByRole('heading', { level: 1, name });
const openCancel = () => screen.queryByRole('button', { name: cancelText.open });

function expectLiveRegions(alerts: 0 | 1) {
  expect(screen.getAllByRole('status')).toHaveLength(1);
  expect(screen.queryAllByRole('alert')).toHaveLength(alerts);
}

beforeEach(() => {
  vi.useFakeTimers({ shouldAdvanceTime: true, now: NOW });
  sessionStorage.clear();
  removeUser.mockClear();
  getUser.mockReset();
  getUser.mockResolvedValue({ access_token: 'tok', expired: false, profile: {} });
});
afterEach(() => {
  vi.useRealTimers();
  vi.unstubAllGlobals();
  vi.restoreAllMocks();
  window.history.pushState({}, '', '/');
});

describe('BookingPage progress', () => {
  it('shows the three headlines in order and announces the final one in role=status', async () => {
    serve({ get: [PENDING_WIRE, view({ state: 'PAYMENT_PENDING' }), CONFIRMED_WIRE] });
    renderPage();

    await headline(stateText.PENDING.headline);
    expectLiveRegions(0);
    await advance(1000);
    await headline(stateText.PAYMENT_PENDING.headline);
    await advance(1000);
    await headline(stateText.CONFIRMED.headline);

    expectLiveRegions(0);
    expect(screen.getByRole('status')).toHaveTextContent(stateText.CONFIRMED.detail('C:4:13', '$25.00', BOOKING_ID));
  });

  it('stops asking the server once the booking is confirmed', async () => {
    const server = serve({ get: [CONFIRMED_WIRE] });
    renderPage();
    await headline(stateText.CONFIRMED.headline);
    const asked = server.calls.get;

    await advance(30_000);

    expect(server.calls.get).toBe(asked);
    expect(screen.getByRole('link', { name: nextText.backToEvents })).toHaveAttribute('href', '/');
  });

  it('adds the delay notice to a booking that has been confirming for more than three minutes', async () => {
    serve({ get: [view({ state: 'CONFIRMING', createdAt: '2026-12-27T03:54:00.000Z' })] });
    renderPage();

    await headline(stateText.CONFIRMING.headline);

    expect(screen.getByRole('status')).toHaveTextContent(stateText.delayed(BOOKING_ID));
  });

  it('measures the delay notice on the server clock, not the client clock', async () => {
    serve({ get: [view({ state: 'CONFIRMING', createdAt: '2026-12-27T03:56:00.000Z' })], skewMs: 120_000 });
    renderPage();

    await headline(stateText.CONFIRMING.headline);

    expect(screen.getByRole('status')).toHaveTextContent(stateText.delayed(BOOKING_ID));
  });

  it('shows no delay notice for a young booking', async () => {
    serve({ get: [view({ state: 'CONFIRMING' })] });
    renderPage();

    await headline(stateText.CONFIRMING.headline);

    expect(screen.getByRole('status')).not.toHaveTextContent(stateText.delayed(BOOKING_ID));
  });
});

describe('BookingPage failure', () => {
  it('shows FAILED/CARD_DECLINED as a role=alert with the exact text and a link to choose other seats', async () => {
    serve({ get: [view({ state: 'FAILED', failureCode: 'CARD_DECLINED' })] });
    renderPage();

    await headline(stateText.FAILED.headline);

    expect(screen.getByRole('alert')).toHaveTextContent(failureText.CARD_DECLINED);
    expect(screen.getByRole('link', { name: nextText.chooseOtherSeats })).toHaveAttribute('href', '/events/' + EVENT_ID);
    expectLiveRegions(1);
  });

  it('says the seats were taken for FAILED/SEAT_ALREADY_HELD', async () => {
    serve({ get: [FAILED_WIRE] });
    renderPage();

    await headline(stateText.FAILED.headline);

    expect(screen.getByRole('alert')).toHaveTextContent(failureText.SEAT_ALREADY_HELD);
  });

  it('keeps the same heading element focused when a booking turns FAILED', async () => {
    serve({ get: [PENDING_WIRE, FAILED_WIRE] });
    renderPage();
    const heading = await headline(stateText.PENDING.headline);

    await advance(1000);
    await headline(stateText.FAILED.headline);

    expect(screen.getByRole('heading', { level: 1 })).toBe(heading);
    expect(heading).toHaveFocus();
  });

  it('shows an expired hold as an alert with a link to choose seats again', async () => {
    serve({ get: [view({ state: 'EXPIRED' })] });
    renderPage();

    await headline(stateText.EXPIRED.headline);

    expect(screen.getByRole('alert')).toHaveTextContent(stateText.EXPIRED.detail);
    expect(screen.getByRole('link', { name: nextText.chooseSeatsAgain })).toBeInTheDocument();
  });
});

describe('BookingPage refunding after a payment timeout', () => {
  it('says the refund is in progress while the server state is still REFUNDING', async () => {
    serve({ get: [view({ state: 'REFUNDING', outcome: 'FAILED', failureCode: 'PAYMENT_TIMEOUT' })] });
    renderPage();

    await headline(stateText.REFUNDING.FAILED.headline);

    expect(screen.getByRole('status')).toHaveTextContent(stateText.REFUNDING.FAILED.paymentTimeout);
    expect(screen.getByRole('status')).not.toHaveTextContent(/đã được hoàn lại/);
  });
});

describe('BookingPage screens for HTTP problems', () => {
  it('shows its own screen for a 404 with one alert and a link back to the events', async () => {
    serve({ get: [{ status: 404, body: PROBLEM_404 }] });
    renderPage();

    await headline(stateText.notFound.headline);

    expect(screen.getByRole('alert')).toHaveTextContent(problemText.notFound);
    expect(screen.getByRole('link', { name: nextText.backToEvents })).toHaveAttribute('href', '/');
    expect(openCancel()).not.toBeInTheDocument();
    expectLiveRegions(1);
  });

  it('shows its own screen for a 401 without an alert, and signs the session out with the raw error', async () => {
    serve({ get: [{ status: 401 }] });
    const { signOutLocally } = renderPage();

    await headline(sessionText.headline);

    expect(screen.getByRole('status')).toHaveTextContent(sessionText.detail);
    await vi.waitFor(() => expect(signOutLocally).toHaveBeenCalled());
    expectLiveRegions(0);
  });

  it('a 404 after the booking was shown replaces the stale booking', async () => {
    serve({ get: [PENDING_WIRE, { status: 404, body: PROBLEM_404 }] });
    renderPage();
    await headline(stateText.PENDING.headline);

    await advance(1000);

    await headline(stateText.notFound.headline);
    expect(openCancel()).not.toBeInTheDocument();
  });

  it('moves focus to the heading when a 404 replaces the booking under an open confirmation', async () => {
    const server = serve({ get: [view({ state: 'PAYMENT_PENDING' })] });
    renderPage();
    const user = clicker();
    await user.click(await screen.findByRole('button', { name: cancelText.open }));
    expect(screen.getByRole('button', { name: cancelText.keep })).toHaveFocus();

    server.setGet({ status: 404, body: PROBLEM_404 });
    await advance(1000);

    await headline(stateText.notFound.headline);
    expect(screen.getByRole('heading', { level: 1 })).toHaveFocus();
  });

  it('keeps asking, with one alert, when the first load fails', async () => {
    const server = serve({ get: [{ status: 500 }, PENDING_WIRE] });
    renderPage();

    await headline(bookingPageText.loading);
    expect(await screen.findByRole('alert')).toHaveTextContent(problemText.uncertain.load);
    expectLiveRegions(1);
    expect(server.calls.get).toBe(1);

    await advance(1000);

    await headline(stateText.PENDING.headline);
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  it('keeps showing the last booking while a refresh fails, and clears the alert when it recovers', async () => {
    const server = serve({ get: [PENDING_WIRE, { status: 502 }] });
    renderPage();
    await headline(stateText.PENDING.headline);

    await advance(1000);

    expect(await screen.findByRole('alert')).toHaveTextContent(problemText.uncertain.load);
    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent(stateText.PENDING.headline);
    expectLiveRegions(1);

    server.setGet(PENDING_WIRE);
    await advance(1000);

    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });
});

describe('BookingPage when the server refuses to show the booking', () => {
  const retryButton = () => screen.queryByRole('button', { name: bookingPageText.retry });

  it.each([400, 403, 406, 413])('a %d shows a neutral screen, not the create text, and stops asking', async (status) => {
    const server = serve({ get: [{ status }] });
    renderPage();

    await headline(stateText.refused.headline);

    expect(screen.getByRole('alert')).toHaveTextContent(problemText.refused);
    expect(screen.queryByText(problemText.rejected)).not.toBeInTheDocument();
    expect(retryButton()).toBeInTheDocument();
    expect(screen.getByRole('link', { name: nextText.backToEvents })).toHaveAttribute('href', '/');
    expectLiveRegions(1);
    await advance(120_000);
    expect(server.calls.get).toBe(1);
  });

  it('"Thử lại" fetches once and, when the booking loads, polling goes on', async () => {
    const server = serve({ get: [{ status: 403 }] });
    renderPage();
    await headline(stateText.refused.headline);
    server.setGet(PENDING_WIRE);

    await clicker().click(retryButton()!);

    await headline(stateText.PENDING.headline);
    expect(server.calls.get).toBe(2);
    await advance(1000);
    expect(server.calls.get).toBe(3);
  });

  it('"Thử lại" keeps the screen and the silence when the answer is still a refusal', async () => {
    const server = serve({ get: [{ status: 400 }] });
    renderPage();
    await headline(stateText.refused.headline);

    await clicker().click(retryButton()!);
    await advance(120_000);

    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent(stateText.refused.headline);
    expect(server.calls.get).toBe(2);
  });

  it('moves focus to the heading, so the screen change does not drop it on the page', async () => {
    const server = serve({ get: [{ status: 403 }] });
    renderPage();
    await headline(stateText.refused.headline);
    server.setGet(PENDING_WIRE);

    await clicker().click(retryButton()!);

    await headline(stateText.PENDING.headline);
    expect(screen.getByRole('heading', { level: 1 })).toHaveFocus();
  });

  it('moves focus to the heading when a refusal replaces the booking under an open confirmation', async () => {
    const server = serve({ get: [view({ state: 'PAYMENT_PENDING' })] });
    renderPage();
    const user = clicker();
    await user.click(await screen.findByRole('button', { name: cancelText.open }));
    expect(screen.getByRole('button', { name: cancelText.keep })).toHaveFocus();

    server.setGet({ status: 403 });
    await advance(1000);

    await headline(stateText.refused.headline);
    expect(screen.getByRole('heading', { level: 1 })).toHaveFocus();
  });

  it('replaces a booking that was shown, so no stale cancel button stays', async () => {
    serve({ get: [view({ state: 'PAYMENT_PENDING' }), { status: 403 }] });
    renderPage();
    await screen.findByRole('button', { name: cancelText.open });

    await advance(1000);

    await headline(stateText.refused.headline);
    expect(openCancel()).not.toBeInTheDocument();
  });

  it.each([408, 429])('a %d is not a refusal: it keeps the loading screen with the retry text and keeps asking', async (status) => {
    const server = serve({ get: [{ status }, PENDING_WIRE] });
    renderPage();

    await headline(bookingPageText.loading);
    expect(await screen.findByRole('alert')).toHaveTextContent(problemText.uncertain.load);
    expect(retryButton()).not.toBeInTheDocument();

    await advance(1000);

    await headline(stateText.PENDING.headline);
    expect(server.calls.get).toBe(2);
  });

  it('a 5xx backs off while the booking is not loaded: the third ask comes 3 s after the first, not 2', async () => {
    const server = serve({ get: [{ status: 503 }] });
    renderPage();
    await headline(bookingPageText.loading);

    await advance(2500);
    expect(server.calls.get).toBe(2);
    await advance(1000);
    expect(server.calls.get).toBe(3);
  });
});

describe('BookingPage cancel', () => {
  const paymentPending = () => view({ state: 'PAYMENT_PENDING', paymentDeadline: '2026-12-27T04:00:19.751640Z' });

  it('asks first, focuses "Giữ đặt chỗ", and "Có, hủy đặt chỗ" posts cancel once', async () => {
    const server = serve({ get: [paymentPending()], cancel: [CANCEL_WIRE] });
    renderPage();
    const user = clicker();

    await user.click(await screen.findByRole('button', { name: cancelText.open }));

    const group = screen.getByRole('group', { name: cancelText.question });
    expect(within(group).getByRole('button', { name: cancelText.keep })).toHaveFocus();
    expect(server.calls.cancel).toBe(0);

    server.setGet(CANCELLED_WIRE);
    await user.click(within(group).getByRole('button', { name: cancelText.confirm }));

    await headline(stateText.CANCELLED.headline);
    expect(server.calls.cancel).toBe(1);
    expect(openCancel()).not.toBeInTheDocument();
    expectLiveRegions(0);
  });

  it('"Giữ đặt chỗ" closes the question, returns focus to the cancel button and posts nothing', async () => {
    const server = serve({ get: [paymentPending()] });
    renderPage();
    const user = clicker();
    await user.click(await screen.findByRole('button', { name: cancelText.open }));

    await user.click(screen.getByRole('button', { name: cancelText.keep }));

    expect(screen.queryByRole('group', { name: cancelText.question })).not.toBeInTheDocument();
    expect(openCancel()).toHaveFocus();
    expect(server.calls.cancel).toBe(0);
  });

  it('moves focus to the heading when the confirmation is answered', async () => {
    serve({ get: [paymentPending()], cancel: ['pending'] });
    renderPage();
    const user = clicker();
    await user.click(await screen.findByRole('button', { name: cancelText.open }));

    await user.click(screen.getByRole('button', { name: cancelText.confirm }));

    expect(screen.getByRole('heading', { level: 1 })).toHaveFocus();
    expect(screen.getByRole('button', { name: cancelText.busy })).toBeDisabled();
  });

  it('moves focus to the heading when the control disappears under the user\'s focus', async () => {
    const server = serve({ get: [paymentPending()] });
    renderPage();
    const user = clicker();
    await user.click(await screen.findByRole('button', { name: cancelText.open }));
    expect(screen.getByRole('button', { name: cancelText.keep })).toHaveFocus();

    server.setGet(view({ state: 'CONFIRMING' }));
    await advance(1000);

    await headline(stateText.CONFIRMING.headline);
    expect(screen.getByRole('heading', { level: 1 })).toHaveFocus();
  });

  it('explains a 409, refreshes to the real state and keeps the explanation', async () => {
    const server = serve({ get: [paymentPending()], cancel: [{ status: 409, body: PROBLEM_409 }] });
    renderPage();
    const user = clicker();
    await user.click(await screen.findByRole('button', { name: cancelText.open }));
    server.setGet(view({ state: 'CONFIRMING' }));

    await user.click(screen.getByRole('button', { name: cancelText.confirm }));

    await headline(stateText.CONFIRMING.headline);
    expect(screen.getByRole('alert')).toHaveTextContent(problemText.notCancellable);
    expect(openCancel()).not.toBeInTheDocument();
    expectLiveRegions(1);
  });

  it('says it could not confirm a cancel after a network error, then drops that text once the booking is cancelled', async () => {
    const server = serve({ get: [paymentPending()], cancel: [new TypeError('Failed to fetch')] });
    renderPage();
    const user = clicker();
    await user.click(await screen.findByRole('button', { name: cancelText.open }));
    await user.click(screen.getByRole('button', { name: cancelText.confirm }));

    expect(await screen.findByRole('alert')).toHaveTextContent(problemText.uncertain.cancel);
    expect(openCancel()).toBeInTheDocument();
    expectLiveRegions(1);

    server.setGet(CANCELLED_WIRE);
    await advance(1000);

    await headline(stateText.CANCELLED.headline);
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  it('a 401 on cancel signs the session out with the raw error', async () => {
    serve({ get: [paymentPending()], cancel: [{ status: 401 }] });
    const { signOutLocally } = renderPage();
    const user = clicker();
    await user.click(await screen.findByRole('button', { name: cancelText.open }));

    await user.click(screen.getByRole('button', { name: cancelText.confirm }));

    await vi.waitFor(() => expect(signOutLocally).toHaveBeenCalled());
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  it.each([
    ['PENDING', { state: 'PENDING' }, stateText.PENDING.headline],
    ['PAYMENT_PENDING', { state: 'PAYMENT_PENDING' }, stateText.PAYMENT_PENDING.headline],
  ] satisfies [string, Partial<BookingView>, string][])('offers the cancel control in %s', async (_name, overrides, expectedHeadline) => {
    serve({ get: [view(overrides)] });
    renderPage();

    await headline(expectedHeadline);

    expect(openCancel()).toBeInTheDocument();
  });

  it.each([
    ['CONFIRMING', { state: 'CONFIRMING' }, stateText.CONFIRMING.headline],
    ['CONFIRMED', { state: 'CONFIRMED' }, stateText.CONFIRMED.headline],
    ['FAILED', { state: 'FAILED', failureCode: 'CARD_DECLINED' }, stateText.FAILED.headline],
    ['EXPIRED', { state: 'EXPIRED' }, stateText.EXPIRED.headline],
    ['CANCELLED', { state: 'CANCELLED' }, stateText.CANCELLED.headline],
    ['REFUNDING', { state: 'REFUNDING', outcome: 'CANCELLED' }, stateText.REFUNDING.CANCELLED.headline],
  ] satisfies [string, Partial<BookingView>, string][])('has no cancel control in %s', async (_name, overrides, expectedHeadline) => {
    serve({ get: [view(overrides)] });
    renderPage();

    await headline(expectedHeadline);

    expect(openCancel()).not.toBeInTheDocument();
  });
});

describe('BookingPage countdown', () => {
  const iso = (ms: number) => new Date(ms).toISOString();

  it('is not inside a live region and reaches 0:00 plus the time-is-up sentence on the server clock', async () => {
    const skewMs = 600_000;
    const server = serve({
      get: [view({ state: 'PAYMENT_PENDING', paymentDeadline: iso(NOW + skewMs + 30_000) })],
      skewMs,
    });
    renderPage();

    const countdown = await screen.findByText(countdownLabel);
    expect(countdown.closest('[role="status"], [role="alert"], [aria-live]')).toBeNull();
    expect(countdown).toHaveTextContent(/ 0:3[01]$/);
    expect(screen.queryByText(countdownText.timeUp)).not.toBeInTheDocument();
    const asked = server.calls.get;

    await advance(32_000);

    expect(screen.getByText(countdownLabel)).toHaveTextContent(countdownText.remaining('0:00'));
    expect(screen.getByText(countdownText.timeUp).closest('[role="status"], [role="alert"], [aria-live]')).toBeNull();
    expect(screen.getByRole('heading', { level: 1 })).toHaveTextContent(stateText.PAYMENT_PENDING.headline);
    expect(server.calls.get).toBeGreaterThan(asked);
    expectLiveRegions(0);
  });

  it('renders no countdown when the server view has no paymentDeadline (a booking image from before Task 7b)', async () => {
    const withoutField = JSON.parse(view({ state: 'PAYMENT_PENDING' })) as Record<string, unknown>;
    delete withoutField.paymentDeadline;
    serve({ get: [JSON.stringify(withoutField)] });
    renderPage();

    await headline(stateText.PAYMENT_PENDING.headline);

    expect(screen.queryByText(countdownLabel)).not.toBeInTheDocument();
    expect(screen.queryByText(countdownText.timeUp)).not.toBeInTheDocument();
  });

  it('renders no countdown when PAYMENT_PENDING carries a null paymentDeadline', async () => {
    serve({ get: [view({ state: 'PAYMENT_PENDING', paymentDeadline: null })] });
    renderPage();

    await headline(stateText.PAYMENT_PENDING.headline);

    expect(screen.queryByText(countdownLabel)).not.toBeInTheDocument();
  });

  it('renders no countdown outside PAYMENT_PENDING', async () => {
    serve({ get: [view({ state: 'CONFIRMING', paymentDeadline: iso(NOW + 60_000) })] });
    renderPage();

    await headline(stateText.CONFIRMING.headline);

    expect(screen.queryByText(countdownLabel)).not.toBeInTheDocument();
  });
});

describe('BookingPage arrival and keys', () => {
  it('focuses the heading on arrival, already while the booking loads', async () => {
    serve({ get: ['pending'] });
    renderPage();

    const heading = await headline(bookingPageText.loading);

    expect(heading).toHaveFocus();
    expect(heading).toHaveAttribute('tabindex', '-1');
    expectLiveRegions(0);
  });

  it('takes focus from whatever had it before the page opened', async () => {
    serve({ get: [PENDING_WIRE] });
    render(
      <MemoryRouter initialEntries={['/bookings/' + BOOKING_ID]}>
        <Session signOutLocally={() => Promise.resolve()}>
          <button autoFocus>trước</button>
          <Routes>
            <Route path="/bookings/:id" element={<BookingPage />} />
          </Routes>
        </Session>
      </MemoryRouter>,
    );

    const heading = await headline(stateText.PENDING.headline);

    expect(heading).toHaveFocus();
  });

  it('forgets the idempotency key of the booking once, when the feed shows a terminal state', async () => {
    const forget = vi.spyOn(idempotencyStore, 'forgetBooking');
    serve({ get: [PENDING_WIRE, PAYMENT_PENDING_WIRE, CONFIRMED_WIRE] });
    renderPage();
    await headline(stateText.PENDING.headline);
    await advance(1000);
    await headline(stateText.PAYMENT_PENDING.headline);
    expect(forget).not.toHaveBeenCalled();

    await advance(1000);
    await headline(stateText.CONFIRMED.headline);
    await advance(10_000);

    expect(forget).toHaveBeenCalledExactlyOnceWith(BOOKING_ID);
  });

  it('really rotates the key the booking was created with once the booking ended', async () => {
    const before = idempotencyStore.keyFor(CREATE_BODY);
    idempotencyStore.attach(CREATE_BODY, BOOKING_ID);
    serve({ get: [PENDING_WIRE, CONFIRMED_WIRE] });
    renderPage();
    await headline(stateText.PENDING.headline);
    expect(idempotencyStore.keyFor(CREATE_BODY)).toBe(before);

    await advance(1000);
    await headline(stateText.CONFIRMED.headline);

    expect(idempotencyStore.keyFor(CREATE_BODY)).not.toBe(before);
  });

  it('forgets nothing while the booking is still running', async () => {
    const forget = vi.spyOn(idempotencyStore, 'forgetBooking');
    serve({ get: [PENDING_WIRE] });
    renderPage();

    await headline(stateText.PENDING.headline);
    await advance(5000);

    expect(forget).not.toHaveBeenCalled();
  });
});

describe('BookingPage in App', () => {
  it('shows the sign-in prompt and sends no request when signed out', async () => {
    getUser.mockResolvedValue(null);
    const server = serve({ get: [PENDING_WIRE] });
    window.history.pushState({}, '', '/bookings/x');

    render(<App />);

    expect(await screen.findByText('Vui lòng đăng nhập để xem sự kiện.')).toBeInTheDocument();
    expect(server.fetchMock).not.toHaveBeenCalled();
  });

  it('routes /bookings/:id to the booking page for a signed-in user', async () => {
    const server = serve({ get: [PENDING_WIRE] });
    window.history.pushState({}, '', '/bookings/' + BOOKING_ID);

    render(<App />);

    await headline(stateText.PENDING.headline);
    expect(server.fetchMock).toHaveBeenCalledWith(
      '/api/bookings/' + BOOKING_ID,
      expect.objectContaining({ method: 'GET' }),
    );
  });
});

describe('BookingPage under StrictMode', () => {
  it('a confirmed cancel under double effects sends one POST and follows the new state', async () => {
    const server = serve({
      get: [view({ state: 'PAYMENT_PENDING', paymentDeadline: '2026-12-27T04:00:19.751640Z' })],
      cancel: [CANCEL_WIRE],
    });
    renderPage({ strict: true });
    const user = clicker();
    await user.click(await screen.findByRole('button', { name: cancelText.open }));
    server.setGet(CANCELLED_WIRE);

    await user.click(screen.getByRole('button', { name: cancelText.confirm }));

    await headline(stateText.CANCELLED.headline);
    expect(server.calls.cancel).toBe(1);
    expectLiveRegions(0);
  });
});

describe('BookingPage ticket', () => {
  it('offers the ticket on a confirmed booking only', async () => {
    serve({ get: [CONFIRMED_WIRE] });
    renderPage();
    await headline(stateText.CONFIRMED.headline);
    expect(screen.getByRole('button', { name: ticketText.open })).toBeInTheDocument();
  });

  it('offers no ticket on a failed booking', async () => {
    serve({ get: [FAILED_WIRE] });
    renderPage();
    await headline(stateText.FAILED.headline);
    expect(screen.queryByRole('button', { name: ticketText.open })).toBeNull();
  });

  it('keeps the ticket panel last on the page, so no link can move under a double click on its buttons', async () => {
    serve({ get: [CONFIRMED_WIRE] });
    renderPage();
    await headline(stateText.CONFIRMED.headline);
    const lastControl = () => [...document.querySelectorAll('a, button')].at(-1);
    expect(lastControl()).toBe(screen.getByRole('button', { name: ticketText.open }));

    await clicker().click(screen.getByRole('button', { name: ticketText.open }));
    await advance(30_000);

    expect(lastControl()).toBe(screen.getByRole('button', { name: ticketText.retry }));
  });

  it('opens the ticket of this booking on click, asks for nothing before, and adds no live region', async () => {
    const server = serve({ get: [CONFIRMED_WIRE] });
    const original = server.fetchMock.getMockImplementation()!;
    server.fetchMock.mockImplementation((url: string, init?: RequestInit) =>
      url.includes('/api/notifications/') ? Promise.resolve(new Response(TICKET_WIRE, { status: 200 })) : original(url, init),
    );
    renderPage();
    await headline(stateText.CONFIRMED.headline);
    const ticketCalls = () => server.fetchMock.mock.calls.filter(([url]) => url.includes('/api/notifications/'));
    expect(ticketCalls()).toHaveLength(0);

    await clicker().click(screen.getByRole('button', { name: ticketText.open }));

    expect(await screen.findByText('TP-A04A11F9')).toBeInTheDocument();
    expect(ticketCalls().map(([url]) => url)).toEqual(['/api/notifications/' + BOOKING_ID + '/ticket']);
    expectLiveRegions(0);
  });
});
