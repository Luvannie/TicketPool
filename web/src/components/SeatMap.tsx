import type { EventLayout } from '../api/types';
import { seatKey } from './seatKey';
import type { SeatStatus } from './seatStatus';

interface SeatMapProps {
  layout: EventLayout;
  statuses?: Record<string, SeatStatus>;
  selected?: ReadonlySet<string>;
  onToggle?: (seat: string) => void;
}

export function SeatMap({ layout, statuses, selected, onToggle }: SeatMapProps) {
  return (
    <div className="seat-map">
      {layout.sections.map((section) => (
        <section key={section.code} aria-label={section.name} className="seat-section">
          <h3>{section.name}</h3>
          {section.rows.map((row) => (
            <div key={row.label} className="seat-row">
              <span className="row-label">{row.label}</span>
              {Array.from({ length: row.seatCount }, (_, i) => {
                const key = seatKey(section.code, row.label, i + 1);
                const status = statuses?.[key] ?? 'unknown';
                const shared = {
                  className: 'seat seat-' + status,
                  'data-seat': key,
                  'data-status': status,
                  'aria-label': 'Ghế ' + key,
                };
                if (!onToggle) return <span key={key} {...shared} />;
                return (
                  <button
                    key={key}
                    type="button"
                    {...shared}
                    aria-pressed={selected?.has(key) ?? false}
                    disabled={status !== 'available'}
                    onClick={() => onToggle(key)}
                  />
                );
              })}
            </div>
          ))}
        </section>
      ))}
    </div>
  );
}
