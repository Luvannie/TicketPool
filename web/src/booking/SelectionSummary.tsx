import { MAX_SEATS, type SeatSelection } from './seatSelection';
import { selectionText } from './text';

function announcement({ seats, notice }: SeatSelection): string {
  const counter = seats.length === 0 ? selectionText.none : selectionText.counter(seats.length, MAX_SEATS);
  if (notice === null) return counter;
  return counter + '. ' + (notice.kind === 'limit' ? selectionText.limit(MAX_SEATS) : selectionText.lost(notice.seats.join(', ')));
}

interface SelectionSummaryProps {
  selection: SeatSelection;
  extraNotice?: string;
}

export function SelectionSummary({ selection, extraNotice }: SelectionSummaryProps) {
  return (
    <div className="selection-summary">
      <div role="status">
        <p>{announcement(selection)}</p>
        {extraNotice && <p>{extraNotice}</p>}
      </div>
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
