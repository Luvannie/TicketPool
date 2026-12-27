import { formatClock, secondsLeft } from './countdown';
import { countdownText } from './text';

interface PaymentCountdownProps {
  deadline: string;
  nowMs: number;
  skewMs: number;
}

export function PaymentCountdown({ deadline, nowMs, skewMs }: PaymentCountdownProps) {
  const left = secondsLeft(deadline, nowMs, skewMs);
  return (
    <div className="payment-countdown">
      <p>{countdownText.remaining(formatClock(left))}</p>
      {left === 0 && <p>{countdownText.timeUp}</p>}
    </div>
  );
}
