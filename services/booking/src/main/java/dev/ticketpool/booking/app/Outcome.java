package dev.ticketpool.booking.app;

/** Đích cuối của một booking đang REFUNDING: trạng thái cuối chỉ được vào sau khi PaymentRefunded đến. */
public enum Outcome {
  EXPIRED, CANCELLED, FAILED;

  public BookingState terminalState() {
    return switch (this) {
      case EXPIRED -> BookingState.EXPIRED;
      case CANCELLED -> BookingState.CANCELLED;
      case FAILED -> BookingState.FAILED;
    };
  }
}
