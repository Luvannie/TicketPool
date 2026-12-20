export interface EventSummary {
  id: string;
  title: string;
  startsAt: string;
  venueName: string;
}

export interface Page<T> {
  items: T[];
  page: number;
  size: number;
  total: number;
}

export interface EventDetail {
  id: string;
  title: string;
  startsAt: string;
  venue: { id: string; name: string };
}

export interface RowLayout {
  label: string;
  seatCount: number;
}

export interface SectionLayout {
  code: string;
  name: string;
  rows: RowLayout[];
}

export interface SeatSnapshot {
  eventId: string;
  version: number;
  sections: { code: string; rows: { label: string; seats: string }[] }[];
}

export interface EventLayout {
  eventId: string;
  sections: SectionLayout[];
}
