import { formatClock, secondsLeft } from './countdown';
import { countdownText } from './text';

interface HoldCountdownProps {
  expiresAt: string;
  nowMs: number;
  skewMs: number;
}

export function HoldCountdown({ expiresAt, nowMs, skewMs }: HoldCountdownProps) {
  const left = secondsLeft(expiresAt, nowMs, skewMs);
  return (
    <div className="hold-countdown">
      <p>{countdownText.remaining(formatClock(left))}</p>
      {left === 0 && <p>{countdownText.timeUp}</p>}
    </div>
  );
}
