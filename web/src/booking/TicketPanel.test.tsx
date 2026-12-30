import { act, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { BOOKING_ID, EVENT_ID } from './fixtures';
import { createSession } from './testing';
import { ticketText } from './text';
import { TicketPanel } from './TicketPanel';

const TICKET = JSON.stringify({ bookingId: BOOKING_ID, eventId: EVENT_ID, ticketCode: 'TP-A04A11F9', seats: ['C:4:13', 'C:4:14'] });
const NOT_YET = '{"detail":"Ticket not found","status":404,"title":"Not Found","code":"TICKET_NOT_FOUND"}';

function serve(...replies: { status: number; body: string }[]) {
  const fetchMock = vi.fn((_url: string, _init?: RequestInit) => {
    const reply = replies.length > 1 ? replies.shift()! : replies[0];
    return Promise.resolve(new Response(reply.body, { status: reply.status }));
  });
  vi.stubGlobal('fetch', fetchMock);
  return fetchMock;
}

/** The second click of a double click lands on whatever button of that name is on screen by then. */
function clickTwice(name: string) {
  const first = screen.getByRole('button', { name });
  fireEvent.click(first);
  fireEvent.click(screen.queryByRole('button', { name }) ?? first);
}

const advance = (ms: number) =>
  act(async () => {
    await vi.advanceTimersByTimeAsync(ms);
  });

async function open() {
  const { session, Wrapper } = createSession();
  render(<TicketPanel bookingId={BOOKING_ID} />, { wrapper: Wrapper });
  fireEvent.click(screen.getByRole('button', { name: ticketText.open }));
  await advance(0);
  return session;
}

describe('TicketPanel', () => {
  beforeEach(() => {
    vi.useFakeTimers();
  });
  afterEach(() => {
    vi.useRealTimers();
    vi.unstubAllGlobals();
  });

  it('asks for nothing before the click', async () => {
    const fetchMock = serve({ status: 200, body: TICKET });
    render(<TicketPanel bookingId={BOOKING_ID} />, { wrapper: createSession().Wrapper });
    await advance(10_000);
    expect(fetchMock).not.toHaveBeenCalled();
  });

  it('shows the code and every seat, moves the focus to the ticket and stops asking', async () => {
    const fetchMock = serve({ status: 200, body: TICKET });
    await open();
    expect(screen.getByRole('heading', { name: ticketText.heading })).toHaveFocus();
    expect(screen.getByText('TP-A04A11F9')).toBeInTheDocument();
    expect(screen.getAllByRole('listitem').map((item) => item.textContent)).toEqual(['C:4:13', 'C:4:14']);
    expect(fetchMock.mock.calls[0][0]).toBe('/api/notifications/' + BOOKING_ID + '/ticket');
    await advance(60_000);
    expect(fetchMock).toHaveBeenCalledTimes(1);
  });

  it('waits for a ticket that is not there yet', async () => {
    serve({ status: 404, body: NOT_YET }, { status: 503, body: '' }, { status: 200, body: TICKET });
    await open();
    expect(screen.getByText(ticketText.loading)).toBeInTheDocument();
    await advance(4_000);
    expect(screen.getByText('TP-A04A11F9')).toBeInTheDocument();
  });

  it('stops after 30 seconds, says so, and asks again only on retry', async () => {
    const fetchMock = serve({ status: 404, body: NOT_YET });
    await open();
    await advance(30_000);
    expect(screen.getByText(ticketText.unavailable)).toBeInTheDocument();
    const asked = fetchMock.mock.calls.length;
    expect(asked).toBeLessThanOrEqual(16);
    await advance(60_000);
    expect(fetchMock).toHaveBeenCalledTimes(asked);
    fireEvent.click(screen.getByRole('button', { name: ticketText.retry }));
    await advance(0);
    expect(fetchMock).toHaveBeenCalledTimes(asked + 1);
    expect(screen.getByText(ticketText.loading)).toBeInTheDocument();
  });

  it('hands a 401 to the session guard and stops asking', async () => {
    const fetchMock = serve({ status: 401, body: '' });
    const session = await open();
    expect(session.signOutLocally).toHaveBeenCalled();
    await advance(10_000);
    expect(fetchMock).toHaveBeenCalledTimes(1);
  });

  it('never renders a field it does not know, such as an address', async () => {
    serve({ status: 200, body: TICKET.replace('{', '{"contactEmail":"zz-dom@example.test",') });
    await open();
    expect(document.body.textContent).toContain('TP-A04A11F9');
    expect(document.body.innerHTML).not.toContain('zz-dom');
  });

  it('cancels the request and stops asking when the panel goes away', async () => {
    const fetchMock = serve({ status: 404, body: NOT_YET });
    const { Wrapper } = createSession();
    const { unmount } = render(<TicketPanel bookingId={BOOKING_ID} />, { wrapper: Wrapper });
    fireEvent.click(screen.getByRole('button', { name: ticketText.open }));
    await advance(4_000);
    const asked = fetchMock.mock.calls.length;
    expect(asked).toBeGreaterThan(1);
    expect(fetchMock.mock.calls[0][1]?.signal?.aborted).toBe(false);

    unmount();
    await advance(60_000);

    expect(fetchMock.mock.calls[0][1]?.signal?.aborted).toBe(true);
    expect(fetchMock).toHaveBeenCalledTimes(asked);
  });

  it('sends one request for a double click on "Xem vé"', async () => {
    const fetchMock = serve({ status: 404, body: NOT_YET });
    render(<TicketPanel bookingId={BOOKING_ID} />, { wrapper: createSession().Wrapper });
    clickTwice(ticketText.open);
    await advance(0);
    expect(fetchMock).toHaveBeenCalledTimes(1);
  });

  describe('an answer that lands after the give-up', () => {
    function hang() {
      const replies: ((reply: Response) => void)[] = [];
      vi.stubGlobal(
        'fetch',
        vi.fn(() => new Promise<Response>((resolve) => replies.push(resolve))),
      );
      return () => act(async () => replies.at(-1)!(new Response(TICKET, { status: 200 })));
    }

    it('moves the focus to the ticket when the retry button that had it is gone', async () => {
      const answer = hang();
      await open();
      await advance(30_000);
      const retry = screen.getByRole('button', { name: ticketText.retry });
      retry.focus();
      expect(retry).toHaveFocus();

      await answer();

      expect(screen.getByText('TP-A04A11F9')).toBeInTheDocument();
      expect(screen.queryByRole('button', { name: ticketText.retry })).not.toBeInTheDocument();
      expect(screen.getByRole('heading', { name: ticketText.heading })).toHaveFocus();
    });

    it('does not pull the focus back from a customer who clicked on blank page while the ticket was loading', async () => {
      const answer = hang();
      await open();
      await advance(4_000);
      (document.activeElement as HTMLElement).blur();
      expect(document.body).toHaveFocus();

      await answer();

      expect(screen.getByText('TP-A04A11F9')).toBeInTheDocument();
      expect(document.body).toHaveFocus();
    });

    it('does not pull the focus back from a customer who clicked on blank page after the give-up', async () => {
      const answer = hang();
      await open();
      await advance(30_000);
      const retry = screen.getByRole('button', { name: ticketText.retry });
      retry.focus();
      retry.blur();
      expect(document.body).toHaveFocus();

      await answer();

      expect(screen.getByText('TP-A04A11F9')).toBeInTheDocument();
      expect(document.body).toHaveFocus();
    });

    it('leaves the focus where the customer put it', async () => {
      const answer = hang();
      render(
        <>
          <input aria-label="elsewhere" />
          <TicketPanel bookingId={BOOKING_ID} />
        </>,
        { wrapper: createSession().Wrapper },
      );
      fireEvent.click(screen.getByRole('button', { name: ticketText.open }));
      await advance(30_000);
      const elsewhere = screen.getByLabelText('elsewhere');
      elsewhere.focus();

      await answer();

      expect(screen.getByText('TP-A04A11F9')).toBeInTheDocument();
      expect(elsewhere).toHaveFocus();
    });
  });

  it('sends one request for a double click on the retry button', async () => {
    const fetchMock = serve({ status: 404, body: NOT_YET });
    await open();
    await advance(30_000);
    const asked = fetchMock.mock.calls.length;
    clickTwice(ticketText.retry);
    await advance(0);
    expect(fetchMock).toHaveBeenCalledTimes(asked + 1);
  });
});
