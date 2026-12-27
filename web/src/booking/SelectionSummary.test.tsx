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

  it('renders the counter and the notice once, in one visible status region', () => {
    const { container } = render(<SelectionSummary selection={selection(['A:1:1'], { kind: 'limit' })} />);

    expect(screen.getByRole('status')).not.toHaveClass('visually-hidden');
    expect(screen.getAllByText(selectionText.limit(8), { exact: false })).toHaveLength(1);
    expect(screen.getAllByText(selectionText.counter(1, 8), { exact: false })).toHaveLength(1);
    expect(container.querySelector('[aria-hidden="true"]')).toBeNull();
  });

  it('puts an extra notice into the same status region as its own element', () => {
    render(<SelectionSummary selection={emptySelection} extraNotice="Không cập nhật được" />);

    expect(screen.getAllByRole('status')).toHaveLength(1);
    expect(within(screen.getByRole('status')).getByText('Không cập nhật được')).toBeInTheDocument();
    expect(within(screen.getByRole('status')).getByText(selectionText.none)).toBeInTheDocument();
  });

  it('adds nothing that a seat query of the page could match', () => {
    const { container } = render(<SelectionSummary selection={selection(['A:1:1', 'A:1:2'])} />);

    expect(container.querySelectorAll('[data-seat], [data-status]')).toHaveLength(0);
    expect(container.querySelectorAll('[aria-label^="Ghế "]')).toHaveLength(0);
  });
});
