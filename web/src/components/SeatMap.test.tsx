import { render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, expect, it, vi } from 'vitest';
import type { EventLayout } from '../api/types';
import { SeatMap } from './SeatMap';
import { seatKey } from './seatKey';

const layout: EventLayout = {
  eventId: 'e1',
  sections: [
    { code: 'A', name: 'Khu A', rows: [{ label: '1', seatCount: 3 }, { label: '2', seatCount: 2 }] },
    { code: 'B', name: 'Khu B', rows: [{ label: '1', seatCount: 4 }] },
  ],
};

describe('seatKey', () => {
  it('joins section code, row label and seat number', () => {
    expect(seatKey('A', '3', 12)).toBe('A:3:12');
  });
});

describe('SeatMap', () => {
  it('renders one seat per seat in the layout, labelled by seat key', () => {
    render(<SeatMap layout={layout} />);

    expect(screen.getAllByLabelText(/^Ghế /)).toHaveLength(9);
    expect(screen.getByLabelText('Ghế A:1:1')).toBeInTheDocument();
    expect(screen.getByLabelText('Ghế A:2:2')).toBeInTheDocument();
    expect(screen.getByLabelText('Ghế B:1:4')).toBeInTheDocument();
    expect(screen.queryByLabelText('Ghế A:2:3')).not.toBeInTheDocument();
  });

  it('groups seats under their section heading', () => {
    render(<SeatMap layout={layout} />);

    const sectionB = screen.getByRole('region', { name: 'Khu B' });
    expect(within(sectionB).getAllByLabelText(/^Ghế /)).toHaveLength(4);
  });

  it('marks each seat with its status when statuses are given', () => {
    render(<SeatMap layout={layout} statuses={{ 'A:1:1': 'sold', 'A:1:2': 'held' }} />);

    expect(screen.getByLabelText('Ghế A:1:1')).toHaveAttribute('data-status', 'sold');
    expect(screen.getByLabelText('Ghế A:1:2')).toHaveAttribute('data-status', 'held');
    expect(screen.getByLabelText('Ghế A:1:3')).toHaveAttribute('data-status', 'unknown');
  });

  it('shows seats as unknown when no statuses are available', () => {
    render(<SeatMap layout={layout} />);

    expect(screen.getByLabelText('Ghế A:1:1')).toHaveAttribute('data-status', 'unknown');
  });
});

describe('SeatMap selection', () => {
  const statuses = { 'A:1:1': 'available', 'A:1:2': 'held', 'A:1:3': 'sold', 'B:1:1': 'available' } as const;

  it('an available seat is a button named "Ghế A:1:1" with aria-pressed=false', () => {
    render(<SeatMap layout={layout} statuses={statuses} onToggle={() => {}} />);

    const seat = screen.getByRole('button', { name: 'Ghế A:1:1' });
    expect(seat).toBeEnabled();
    expect(seat).toHaveAttribute('type', 'button');
    expect(seat).toHaveAttribute('aria-pressed', 'false');
  });

  it('keeps the data attributes and class names of the read-only map on the buttons', () => {
    render(<SeatMap layout={layout} statuses={statuses} onToggle={() => {}} />);

    const seat = screen.getByRole('button', { name: 'Ghế A:1:1' });
    expect(seat).toHaveAttribute('data-seat', 'A:1:1');
    expect(seat).toHaveAttribute('data-status', 'available');
    expect(seat).toHaveClass('seat', 'seat-available');
  });

  it('clicking an available seat reports its key', async () => {
    const onToggle = vi.fn();
    render(<SeatMap layout={layout} statuses={statuses} onToggle={onToggle} />);

    await userEvent.setup().click(screen.getByRole('button', { name: 'Ghế B:1:1' }));

    expect(onToggle).toHaveBeenCalledExactlyOnceWith('B:1:1');
  });

  it('Space and Enter on a focused seat call onToggle', async () => {
    const onToggle = vi.fn();
    const user = userEvent.setup();
    render(<SeatMap layout={layout} statuses={statuses} onToggle={onToggle} />);

    await user.tab();
    expect(screen.getByRole('button', { name: 'Ghế A:1:1' })).toHaveFocus();
    await user.keyboard(' ');
    await user.keyboard('{Enter}');

    expect(onToggle).toHaveBeenCalledTimes(2);
    expect(onToggle).toHaveBeenNthCalledWith(1, 'A:1:1');
    expect(onToggle).toHaveBeenNthCalledWith(2, 'A:1:1');
  });

  it('a selected seat has aria-pressed=true', () => {
    render(<SeatMap layout={layout} statuses={statuses} selected={new Set(['A:1:1'])} onToggle={() => {}} />);

    expect(screen.getByRole('button', { name: 'Ghế A:1:1' })).toHaveAttribute('aria-pressed', 'true');
    expect(screen.getByRole('button', { name: 'Ghế B:1:1' })).toHaveAttribute('aria-pressed', 'false');
  });

  it('held, sold and unknown seats are disabled and never call onToggle', async () => {
    const onToggle = vi.fn();
    render(<SeatMap layout={layout} statuses={statuses} onToggle={onToggle} />);
    const user = userEvent.setup();

    for (const key of ['A:1:2', 'A:1:3', 'A:2:1']) {
      const seat = screen.getByRole('button', { name: 'Ghế ' + key });
      expect(seat).toBeDisabled();
      await user.click(seat);
    }

    expect(onToggle).not.toHaveBeenCalled();
  });

  it('without onToggle no seat is a button', () => {
    render(<SeatMap layout={layout} statuses={statuses} selected={new Set(['A:1:1'])} />);

    expect(screen.queryAllByRole('button')).toHaveLength(0);
    expect(screen.getAllByLabelText(/^Ghế /)).toHaveLength(9);
  });
});
