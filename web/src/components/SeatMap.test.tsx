import { render, screen, within } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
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
