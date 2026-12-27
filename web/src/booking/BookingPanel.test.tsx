import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import type { ComponentProps } from 'react';
import { describe, expect, it, vi } from 'vitest';
import { ApiError } from '../api/client';
import { BookingPanel } from './BookingPanel';
import { toBookingProblem } from './bookingErrors';
import type { CreateBookingBody } from '../api/types';
import { EVENT_ID } from './fixtures';
import { PAYMENT_TEST_MODES } from './paymentModes';
import { panelText, problemText, selectionText } from './text';
import type { CreateState } from './useCreateBooking';

type Props = ComponentProps<typeof BookingPanel>;

function renderPanel(overrides: Partial<Props> = {}) {
  const props: Props = {
    eventId: EVENT_ID,
    selection: { seats: ['A:1:1', 'A:1:3'], notice: null },
    paymentToken: 'test_ok',
    onPaymentTokenChange: vi.fn(),
    createState: { status: 'idle' },
    unresolved: null,
    onSubmit: vi.fn(),
    ...overrides,
  };
  const view = render(<BookingPanel {...props} />);
  return { props, ...view };
}

const failed = (error: unknown, operation: 'create' = 'create'): CreateState => ({
  status: 'failed',
  problem: toBookingProblem(error, operation),
  cause: error,
});
const submitButton = () => screen.getByRole('button', { name: panelText.submit });

describe('BookingPanel form', () => {
  it('is a form named "Đặt ghế" with a payment test mode fieldset of five radios, the first checked', () => {
    renderPanel();

    const form = screen.getByRole('form', { name: panelText.formName });
    const group = within(form).getByRole('group', { name: panelText.paymentLegend });
    const radios = within(group).getAllByRole('radio');
    expect(radios.map((radio) => radio.getAttribute('value'))).toEqual(PAYMENT_TEST_MODES.map((mode) => mode.token));
    expect(radios.map((radio) => radio.getAttribute('aria-label') ?? radio.closest('label')?.textContent)).toEqual(
      PAYMENT_TEST_MODES.map((mode) => mode.label),
    );
    expect(within(group).getByRole('radio', { name: PAYMENT_TEST_MODES[0].label })).toBeChecked();
    expect(radios.filter((radio) => (radio as HTMLInputElement).checked)).toHaveLength(1);
  });

  it('says that no real card is used or stored, and attaches the sentence to the fieldset', () => {
    renderPanel();

    expect(screen.getByText(panelText.paymentHelper)).toBeInTheDocument();
    expect(screen.getByRole('group', { name: panelText.paymentLegend })).toHaveAccessibleDescription(panelText.paymentHelper);
  });

  it('reports the radio the user picks and checks the one it is given', async () => {
    const { props } = renderPanel({ paymentToken: 'test_slow' });

    expect(screen.getByRole('radio', { name: PAYMENT_TEST_MODES[2].label })).toBeChecked();
    await userEvent.click(screen.getByRole('radio', { name: PAYMENT_TEST_MODES[1].label }));

    expect(props.onPaymentTokenChange).toHaveBeenCalledExactlyOnceWith('test_declined');
  });
});

describe('BookingPanel submit', () => {
  it('is disabled with no seats and described by the hint', () => {
    renderPanel({ selection: { seats: [], notice: null } });

    expect(submitButton()).toBeDisabled();
    expect(submitButton()).toHaveAccessibleDescription(panelText.submitHint);
  });

  it('is enabled and has no hint once a seat is selected', () => {
    renderPanel();

    expect(submitButton()).toBeEnabled();
    expect(submitButton()).not.toHaveAccessibleDescription();
    expect(screen.queryByText(panelText.submitHint)).not.toBeInTheDocument();
  });

  it('posts the selected seats and the token once', async () => {
    const { props } = renderPanel({ paymentToken: 'test_declined' });

    await userEvent.click(submitButton());

    expect(props.onSubmit).toHaveBeenCalledExactlyOnceWith({
      eventId: EVENT_ID,
      seats: ['A:1:1', 'A:1:3'],
      paymentToken: 'test_declined',
    });
  });

  it('is disabled and aria-busy while the request runs, and cannot be clicked', async () => {
    const { props } = renderPanel({ createState: { status: 'submitting' } });

    const button = screen.getByRole('button', { name: panelText.submitBusy });
    expect(button).toBeDisabled();
    expect(button).toHaveAttribute('aria-busy', 'true');
    await userEvent.click(button);
    expect(props.onSubmit).not.toHaveBeenCalled();
  });

  it('is not aria-busy when idle', () => {
    renderPanel();

    expect(submitButton()).not.toHaveAttribute('aria-busy', 'true');
  });
});

describe('BookingPanel failure', () => {
  it('shows the problem in role=alert and enables the button again', () => {
    renderPanel({ createState: failed(new ApiError(400, null)) });

    expect(screen.getByRole('alert')).toHaveTextContent(problemText.rejected);
    expect(submitButton()).toBeEnabled();
    expect(submitButton()).not.toHaveAttribute('aria-busy', 'true');
  });

  it.each([
    ['400', new ApiError(400, null)],
    ['422', new ApiError(422, null)],
    ['403', new ApiError(403, null)],
  ])('keeps the live selection and the submit button after a %s', (_name, error) => {
    renderPanel({ createState: failed(error) });

    expect(submitButton()).toBeEnabled();
    expect(screen.queryByRole('button', { name: panelText.retry })).not.toBeInTheDocument();
    expect(screen.getByRole('alert')).toBeInTheDocument();
  });

  it('renders no alert for a 401, which the session guard handles', () => {
    renderPanel({ createState: failed(new ApiError(401, null)) });

    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  it('shows no alert and no retry while idle or submitting', () => {
    const { rerender, props } = renderPanel();
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();

    rerender(<BookingPanel {...props} createState={{ status: 'submitting' }} />);

    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: panelText.retry })).not.toBeInTheDocument();
  });
});

describe('BookingPanel while the outcome of a request is unknown', () => {
  const frozen: CreateBookingBody = { eventId: EVENT_ID, seats: ['C:4:13', 'C:4:14'], paymentToken: 'test_declined' };
  const unknown = (overrides: Partial<Props> = {}) =>
    renderPanel({
      unresolved: frozen,
      createState: failed(new ApiError(504, null)),
      selection: { seats: ['A:1:1'], notice: null },
      paymentToken: 'test_ok',
      ...overrides,
    });
  const resend = () => screen.getByRole('button', { name: panelText.retry });
  const listed = () =>
    within(screen.getByRole('list', { name: selectionText.listLabel }))
      .getAllByRole('listitem')
      .map((item) => item.textContent);

  it('shows the frozen seats and the frozen test mode, not the live selection', () => {
    unknown();

    expect(listed()).toEqual(['C:4:13', 'C:4:14']);
    expect(screen.getByRole('status')).toHaveTextContent(selectionText.counter(2, 8));
    expect(screen.getByRole('radio', { name: PAYMENT_TEST_MODES[1].label })).toBeChecked();
    expect(screen.getByRole('radio', { name: PAYMENT_TEST_MODES[0].label })).not.toBeChecked();
  });

  it('disables the payment modes, so they cannot be changed until the request is resolved', () => {
    unknown();

    expect(screen.getByRole('group', { name: panelText.paymentLegend })).toBeDisabled();
  });

  it('has one submit button, which says it resends the same request, and no button that starts another one', () => {
    unknown();

    expect(screen.getAllByRole('button')).toEqual([resend()]);
    expect(resend()).toHaveAttribute('type', 'submit');
    expect(resend()).toBeEnabled();
    expect(panelText.retry).toMatch(/đúng yêu cầu/);
  });

  it('resends the frozen request, whatever the live selection and mode are', async () => {
    const { props } = unknown();

    await userEvent.click(resend());

    expect(props.onSubmit).toHaveBeenCalledExactlyOnceWith(frozen);
  });

  it('resends even when nothing is selected, as after a reload', async () => {
    const { props } = unknown({ selection: { seats: [], notice: null } });

    expect(resend()).toBeEnabled();
    expect(screen.queryByText(panelText.submitHint)).not.toBeInTheDocument();
    await userEvent.click(resend());

    expect(props.onSubmit).toHaveBeenCalledExactlyOnceWith(frozen);
  });

  it('says in the alert that the previous request has no known result and that sending it again cannot create a second booking', () => {
    unknown();

    expect(screen.getByRole('alert')).toHaveTextContent(problemText.uncertain.create);
  });

  it('says it too after a reload, when there is no failure to report', () => {
    unknown({ createState: { status: 'idle' } });

    expect(screen.getByRole('alert')).toHaveTextContent(problemText.uncertain.create);
    expect(resend()).toBeEnabled();
  });

  it('shows the busy label and no alert while the resend runs, so a second failure is announced again', () => {
    unknown({ createState: { status: 'submitting' } });

    expect(screen.getByRole('button', { name: panelText.submitBusy })).toBeDisabled();
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
    expect(listed()).toEqual(['C:4:13', 'C:4:14']);
  });

  it('keeps the live notice out of the panel while the frozen request is shown', () => {
    unknown({ selection: { seats: ['A:1:1'], notice: { kind: 'limit' } } });

    expect(screen.queryByText(selectionText.limit(8), { exact: false })).not.toBeInTheDocument();
  });
});

describe('BookingPanel selection summary', () => {
  it('has exactly one status region, with the counter and the notice in it once', () => {
    renderPanel({ selection: { seats: ['A:1:1'], notice: { kind: 'limit' } } });

    expect(screen.getAllByRole('status')).toHaveLength(1);
    expect(screen.getByRole('status')).toHaveTextContent(selectionText.counter(1, 8));
    expect(screen.getAllByText(selectionText.limit(8), { exact: false })).toHaveLength(1);
    expect(screen.getAllByText(selectionText.counter(1, 8), { exact: false })).toHaveLength(1);
  });

  it('puts the seat refresh notice into the same status region', () => {
    renderPanel({ extraNotice: 'Không cập nhật được trạng thái ghế.' });

    expect(screen.getAllByRole('status')).toHaveLength(1);
    expect(within(screen.getByRole('status')).getByText('Không cập nhật được trạng thái ghế.')).toBeInTheDocument();
  });
});
