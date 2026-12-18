import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { describe, expect, it } from 'vitest';
import type { EventSummary } from '../api/types';
import { EventListView } from './EventListPage';

const events: EventSummary[] = [
  { id: 'e1', title: 'Hòa nhạc Mùa Xuân', startsAt: '2027-03-15T19:30:00Z', venueName: 'Nhà hát Lớn' },
  { id: 'e2', title: 'Kịch Romeo và Juliet', startsAt: '2027-04-02T19:00:00Z', venueName: 'Nhà hát Lớn' },
];

describe('EventListView', () => {
  it('links each event to its detail page', () => {
    render(<MemoryRouter><EventListView events={events} /></MemoryRouter>);

    expect(screen.getByRole('link', { name: /Hòa nhạc Mùa Xuân/ })).toHaveAttribute('href', '/events/e1');
    expect(screen.getByRole('link', { name: /Kịch Romeo và Juliet/ })).toHaveAttribute('href', '/events/e2');
  });

  it('shows the venue name for each event', () => {
    render(<MemoryRouter><EventListView events={events} /></MemoryRouter>);

    expect(screen.getAllByText('Nhà hát Lớn')).toHaveLength(2);
  });

  it('does not throw when startsAt is not a valid date', () => {
    const bad: EventSummary[] = [{ id: 'e3', title: 'Lạ', startsAt: 'garbage', venueName: 'Nhà hát Lớn' }];

    render(<MemoryRouter><EventListView events={bad} /></MemoryRouter>);

    expect(screen.getByRole('link', { name: /Lạ/ })).toBeInTheDocument();
    expect(screen.getByText('Không rõ thời gian')).toBeInTheDocument();
  });

  it('says so when there are no events', () => {
    render(<MemoryRouter><EventListView events={[]} /></MemoryRouter>);

    expect(screen.getByText('Chưa có sự kiện nào.')).toBeInTheDocument();
  });
});
