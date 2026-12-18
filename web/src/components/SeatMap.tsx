import type { EventLayout } from '../api/types';

export function seatKey(sectionCode: string, rowLabel: string, seatNumber: number): string {
  return sectionCode + ':' + rowLabel + ':' + seatNumber;
}

export function SeatMap({ layout }: { layout: EventLayout }) {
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
                return <span key={key} className="seat" data-seat={key} aria-label={'Ghế ' + key} />;
              })}
            </div>
          ))}
        </section>
      ))}
    </div>
  );
}
