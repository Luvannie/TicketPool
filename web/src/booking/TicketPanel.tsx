import { useEffect, useRef, useState } from 'react';
import { ticketText } from './text';
import { useTicket } from './useTicket';

export function TicketPanel({ bookingId }: { bookingId: string }) {
  const [attempt, setAttempt] = useState(0);
  if (attempt === 0) {
    return (
      <button type="button" onClick={() => setAttempt(1)}>
        {ticketText.open}
      </button>
    );
  }
  return <TicketDetails key={attempt} bookingId={bookingId} onRetry={() => setAttempt(attempt + 1)} />;
}

function TicketDetails({ bookingId, onRetry }: { bookingId: string; onRetry: () => void }) {
  const { ticket, gaveUp } = useTicket(bookingId);
  const headingRef = useRef<HTMLHeadingElement>(null);
  useEffect(() => {
    headingRef.current?.focus();
  }, []);
  const arrived = ticket !== undefined;
  useEffect(() => {
    if (arrived && document.activeElement === document.body) headingRef.current?.focus();
  }, [arrived]);

  return (
    <section>
      <h2 ref={headingRef} tabIndex={-1}>
        {ticketText.heading}
      </h2>
      <div aria-live="polite">
        {ticket ? (
          <>
            <p>
              {ticketText.code} <strong>{ticket.ticketCode}</strong>
            </p>
            <p>{ticketText.seats}</p>
            <ul>
              {ticket.seats.map((seat) => (
                <li key={seat}>{seat}</li>
              ))}
            </ul>
          </>
        ) : (
          <p>{gaveUp ? ticketText.unavailable : ticketText.loading}</p>
        )}
      </div>
      {gaveUp && (
        <button type="button" onClick={onRetry}>
          {ticketText.retry}
        </button>
      )}
    </section>
  );
}
