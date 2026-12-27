import { render, screen, within } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { emptySelection, type SeatSelection } from './seatSelection';
import { SelectionSummary } from './SelectionSummary';
import { selectionText } from './text';

const selection = (seats: string[], notice: SeatSelection['notice'] = null): SeatSelection => ({ seats, notice });

describe('SelectionSummary', () => {
  it('keeps one status region mounted, also with nothing selected', () => {
    render(<SelectionSummary selection={emptySelection} />);

    expect(screen.getByRole('status')).toHaveTextContent(selectionText.none);
    expect(screen.queryByRole('list')).not.toBeInTheDocument();
  });

  it('announces the counter and lists the seats in click order', () => {
    render(<SelectionSummary selection={selection(['A:1:3', 'A:1:1'])} />);

    expect(screen.getByRole('status')).toHaveTextContent(selectionText.counter(2, 8));
    const list = screen.getByRole('list', { name: selectionText.listLabel });
    expect(within(list).getAllByRole('listitem').map((item) => item.textContent)).toEqual(['A:1:3', 'A:1:1']);
  });

  it('puts the limit notice into the status region', () => {
    render(<SelectionSummary selection={selection(['A:1:1'], { kind: 'limit' })} />);

    expect(screen.getByRole('status')).toHaveTextContent(selectionText.limit(8));
  });

  it('puts the lost seats into the status region', () => {
    render(<SelectionSummary selection={selection(['A:1:3'], { kind: 'lost', seats: ['A:1:1', 'A:1:2'] })} />);

    expect(screen.getByRole('status')).toHaveTextContent(selectionText.lost('A:1:1, A:1:2'));
  });

  it('hides the live region from the eye and shows the same text, hidden from assistive technology', () => {
    const { container } = render(<SelectionSummary selection={selection(['A:1:1'], { kind: 'limit' })} />);

    const live = screen.getByRole('status');
    expect(live).toHaveClass('visually-hidden');
    const visible = container.querySelector('[aria-hidden="true"]');
    expect(visible).not.toBeNull();
    expect(visible).not.toHaveClass('visually-hidden');
    expect(visible?.textContent).toBe(live.textContent);
  });

  it('adds nothing that a seat query of the page could match', () => {
    const { container } = render(<SelectionSummary selection={selection(['A:1:1', 'A:1:2'])} />);

    expect(container.querySelectorAll('[data-seat], [data-status]')).toHaveLength(0);
    expect(container.querySelectorAll('[aria-label^="Ghế "]')).toHaveLength(0);
  });
});
