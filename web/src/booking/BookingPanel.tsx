import { useId, type FormEvent } from 'react';
import type { CreateBookingBody, PaymentTestToken } from '../api/types';
import { PAYMENT_TEST_MODES } from './paymentModes';
import type { SeatSelection } from './seatSelection';
import { SelectionSummary } from './SelectionSummary';
import { panelText } from './text';
import type { CreateState } from './useCreateBooking';

interface BookingPanelProps {
  eventId: string;
  selection: SeatSelection;
  paymentToken: PaymentTestToken;
  onPaymentTokenChange: (token: PaymentTestToken) => void;
  createState: CreateState;
  onSubmit: (body: CreateBookingBody) => void;
  onRetry: () => void;
  extraNotice?: string;
}

export function BookingPanel({
  eventId,
  selection,
  paymentToken,
  onPaymentTokenChange,
  createState,
  onSubmit,
  onRetry,
  extraNotice,
}: BookingPanelProps) {
  const helperId = useId();
  const hintId = useId();
  const submitting = createState.status === 'submitting';
  const noSeats = selection.seats.length === 0;
  const problem = createState.status === 'failed' ? createState.problem : null;
  const canRetry = problem !== null && (problem.kind === 'network' || problem.kind === 'server');

  const submit = (event: FormEvent) => {
    event.preventDefault();
    if (noSeats || submitting) return;
    onSubmit({ eventId, seats: [...selection.seats], paymentToken });
  };

  return (
    <form aria-label={panelText.formName} className="booking-panel" onSubmit={submit}>
      <SelectionSummary selection={selection} extraNotice={extraNotice} />
      <fieldset aria-describedby={helperId} disabled={submitting}>
        <legend>{panelText.paymentLegend}</legend>
        {PAYMENT_TEST_MODES.map((mode) => (
          <label key={mode.token}>
            <input
              type="radio"
              name="paymentToken"
              value={mode.token}
              checked={paymentToken === mode.token}
              onChange={() => onPaymentTokenChange(mode.token)}
            />
            {mode.label}
          </label>
        ))}
      </fieldset>
      <p id={helperId}>{panelText.paymentHelper}</p>
      <button
        type="submit"
        disabled={noSeats || submitting}
        aria-busy={submitting || undefined}
        aria-describedby={noSeats ? hintId : undefined}
      >
        {submitting ? panelText.submitBusy : panelText.submit}
      </button>
      {noSeats && <p id={hintId}>{panelText.submitHint}</p>}
      {problem !== null && problem.text !== '' && <p role="alert">{problem.text}</p>}
      {canRetry && (
        <button type="button" onClick={onRetry}>
          {panelText.retry}
        </button>
      )}
    </form>
  );
}
