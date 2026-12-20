import type { EventLayout } from '../api/types';
import { seatKey } from './seatKey';
import type { SeatStatus } from './seatStatus';

export function SeatMap({ layout, statuses }: { layout: EventLayout; statuses?: Record<string, SeatStatus> }) {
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
                return (
                  <span
                    key={key}
                    className={'seat seat-' + status}
                    data-seat={key}
                    data-status={status}
                    aria-label={'Ghế ' + key}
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
