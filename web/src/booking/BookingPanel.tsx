import { useId, type FormEvent } from 'react';
import type { CreateBookingBody, PaymentTestToken } from '../api/types';
import { PAYMENT_TEST_MODES } from './paymentModes';
import type { SeatSelection } from './seatSelection';
import { SelectionSummary } from './SelectionSummary';
import { panelText, problemText } from './text';
import type { CreateState } from './useCreateBooking';

interface BookingPanelProps {
  eventId: string;
  selection: SeatSelection;
  paymentToken: PaymentTestToken;
  onPaymentTokenChange: (token: PaymentTestToken) => void;
  createState: CreateState;
  unresolved: CreateBookingBody | null;
  onSubmit: (body: CreateBookingBody) => void;
  extraNotice?: string;
}

export function BookingPanel({
  eventId,
  selection,
  paymentToken,
  onPaymentTokenChange,
  createState,
  unresolved,
  onSubmit,
  extraNotice,
}: BookingPanelProps) {
  const helperId = useId();
  const hintId = useId();
  const submitting = createState.status === 'submitting';
  const shown = unresolved === null ? selection : { seats: unresolved.seats, notice: null };
  const shownToken = unresolved === null ? paymentToken : unresolved.paymentToken;
  const noSeats = shown.seats.length === 0;
  const problem = createState.status === 'failed' ? createState.problem : null;
  const alertText = unresolved === null ? (problem?.text ?? '') : problemText.uncertain.create;

  const submit = (event: FormEvent) => {
    event.preventDefault();
    if (noSeats || submitting) return;
    onSubmit(unresolved ?? { eventId, seats: [...selection.seats], paymentToken });
  };

  return (
    <form aria-label={panelText.formName} className="booking-panel" onSubmit={submit}>
      <SelectionSummary selection={shown} extraNotice={extraNotice} />
      <fieldset aria-describedby={helperId} disabled={submitting || unresolved !== null}>
        <legend>{panelText.paymentLegend}</legend>
        {PAYMENT_TEST_MODES.map((mode) => (
          <label key={mode.token}>
            <input
              type="radio"
              name="paymentToken"
              value={mode.token}
              checked={shownToken === mode.token}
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
        {submitting ? panelText.submitBusy : unresolved === null ? panelText.submit : panelText.retry}
      </button>
      {noSeats && <p id={hintId}>{panelText.submitHint}</p>}
      {!submitting && alertText !== '' && <p role="alert">{alertText}</p>}
    </form>
  );
}
