import type { Ref } from 'react';

interface BookingStatusProps {
  headingRef: Ref<HTMLHeadingElement>;
  headline: string;
  detail?: string;
  alert?: { key: string; text: string };
}

export function BookingStatus({ headingRef, headline, detail, alert }: BookingStatusProps) {
  return (
    <>
      <div role="status">
        <h1 ref={headingRef} tabIndex={-1}>
          {headline}
        </h1>
        {detail && <p>{detail}</p>}
      </div>
      {alert && (
        <p role="alert" key={alert.key}>
          {alert.text}
        </p>
      )}
    </>
  );
}
