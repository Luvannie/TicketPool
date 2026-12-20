import type { SeatStatus } from './seatStatus';

const ITEMS: { status: SeatStatus; text: string }[] = [
  { status: 'available', text: 'Trống' },
  { status: 'held', text: 'Đang giữ' },
  { status: 'sold', text: 'Đã bán' },
  { status: 'unknown', text: 'Chưa rõ' },
];

export function SeatLegend({ showUnknown }: { showUnknown: boolean }) {
  return (
    <ul className="seat-legend" aria-label="Chú thích">
      {ITEMS.filter((item) => item.status !== 'unknown' || showUnknown).map((item) => (
        <li key={item.status}>
          <span className={'seat seat-' + item.status} aria-hidden="true" /> {item.text}
        </li>
      ))}
    </ul>
  );
}
