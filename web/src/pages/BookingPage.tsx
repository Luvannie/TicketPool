import { useEffect, useRef, useState, type ReactNode } from 'react';
import { Link, useParams } from 'react-router';
import { toBookingProblem } from '../booking/bookingErrors';
import { BookingStatus } from '../booking/BookingStatus';
import { CancelControl } from '../booking/CancelControl';
import { idempotencyStore } from '../booking/idempotencyKeys';
import { PaymentCountdown } from '../booking/PaymentCountdown';
import { isTerminal, presentBooking } from '../booking/presentBooking';
import { bookingPageText, nextText, sessionText, stateText } from '../booking/text';
import { TicketPanel } from '../booking/TicketPanel';
import { useBookingFeed } from '../booking/useBookingFeed';
import { useCancelBooking } from '../booking/useCancelBooking';

const CLOCK_TICK_MS = 1000;

export function BookingPage() {
  const { id = '' } = useParams();
  return <BookingScreen key={id} id={id} />;
}

function BookingScreen({ id }: { id: string }) {
  const { booking, error, skewMs, refresh } = useBookingFeed(id);
  const cancel = useCancelBooking(id, refresh);
  const headingRef = useRef<HTMLHeadingElement>(null);

  const loadProblem = error === undefined ? null : toBookingProblem(error, 'load');
  const cancelProblem = typeof cancel.state === 'object' ? cancel.state.failed : null;
  const hidden = loadProblem?.kind === 'not-found' || loadProblem?.kind === 'session' || loadProblem?.kind === 'refused';
  const current = booking !== undefined && !hidden ? booking : null;
  const ended = current !== null && isTerminal(current.state);

  const [nowMs, setNowMs] = useState(() => Date.now());
  useEffect(() => {
    if (ended) return;
    const timer = setInterval(() => setNowMs(Date.now()), CLOCK_TICK_MS);
    return () => clearInterval(timer);
  }, [ended]);

  const presentation = current === null ? null : presentBooking(current, nowMs + skewMs);
  const canCancel = presentation?.canCancel ?? false;
  const endedId = current !== null && ended ? current.id : null;

  useEffect(() => {
    headingRef.current?.focus();
  }, []);
  useEffect(() => {
    if (!canCancel && document.activeElement === document.body) headingRef.current?.focus();
  }, [canCancel]);
  useEffect(() => {
    if (endedId !== null) idempotencyStore.forgetBooking(endedId);
  }, [endedId]);

  let headline: string;
  let detail: string | undefined;
  let alert: { key: string; text: string } | undefined;
  let below: ReactNode = null;

  if (loadProblem?.kind === 'not-found') {
    headline = stateText.notFound.headline;
    alert = { key: 'not-found', text: loadProblem.text };
    below = <Link to="/">{nextText.backToEvents}</Link>;
  } else if (loadProblem?.kind === 'refused') {
    headline = stateText.refused.headline;
    alert = { key: 'refused', text: loadProblem.text };
    below = (
      <>
        <button
          type="button"
          onClick={() => {
            headingRef.current?.focus();
            refresh();
          }}
        >
          {bookingPageText.retry}
        </button>
        <Link to="/">{nextText.backToEvents}</Link>
      </>
    );
  } else if (loadProblem?.kind === 'session') {
    headline = sessionText.headline;
    detail = sessionText.detail;
  } else if (current === null || presentation === null) {
    headline = bookingPageText.loading;
    if (loadProblem !== null && loadProblem.text !== '') alert = { key: 'load:' + loadProblem.kind, text: loadProblem.text };
  } else {
    headline = presentation.headline;
    if (presentation.live === 'status') detail = presentation.detail;
    const cancelNotice =
      cancelProblem !== null && (cancelProblem.kind === 'not-cancellable' || canCancel) ? cancelProblem : null;
    if (presentation.live === 'alert') {
      alert = { key: current.state + ':' + (current.failureCode ?? ''), text: presentation.detail };
    } else if (cancelNotice !== null && cancelNotice.text !== '') {
      alert = { key: 'cancel:' + cancelNotice.kind, text: cancelNotice.text };
    } else if (loadProblem !== null && loadProblem.text !== '') {
      alert = { key: 'load:' + loadProblem.kind, text: loadProblem.text };
    }
    below = (
      <>
        {current.state === 'PAYMENT_PENDING' && current.paymentDeadline && (
          <PaymentCountdown deadline={current.paymentDeadline} nowMs={nowMs} skewMs={skewMs} />
        )}
        {presentation.canCancel && (
          <CancelControl
            state={cancel.state}
            onConfirm={() => {
              headingRef.current?.focus();
              void cancel.cancel();
            }}
          />
        )}
        {presentation.next && (
          <Link to={presentation.next.to === 'event' ? '/events/' + encodeURIComponent(current.eventId) : '/'}>
            {presentation.next.label}
          </Link>
        )}
        {current.state === 'CONFIRMED' && <TicketPanel bookingId={current.id} />}
      </>
    );
  }

  return (
    <>
      <BookingStatus headingRef={headingRef} headline={headline} detail={detail} alert={alert} />
      {below}
    </>
  );
}
