import { MAX_SEATS, type SeatSelection } from './seatSelection';
import { selectionText } from './text';

function announcement({ seats, notice }: SeatSelection): string {
  const counter = seats.length === 0 ? selectionText.none : selectionText.counter(seats.length, MAX_SEATS);
  if (notice === null) return counter;
  return counter + '. ' + (notice.kind === 'limit' ? selectionText.limit(MAX_SEATS) : selectionText.lost(notice.seats.join(', ')));
}

export function SelectionSummary({ selection }: { selection: SeatSelection }) {
  const text = announcement(selection);
  return (
    <div className="selection-summary">
      <p role="status" className="visually-hidden">
        {text}
      </p>
      <p aria-hidden="true">{text}</p>
      {selection.seats.length > 0 && (
        <ul aria-label={selectionText.listLabel} className="selection-list">
          {selection.seats.map((seat) => (
            <li key={seat}>{seat}</li>
          ))}
        </ul>
      )}
    </div>
  );
}
