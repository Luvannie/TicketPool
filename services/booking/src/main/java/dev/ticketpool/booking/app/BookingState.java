package dev.ticketpool.booking.app;

public enum BookingState {
  PENDING, PAYMENT_PENDING, CONFIRMING, REFUNDING, CONFIRMED, FAILED, EXPIRED, CANCELLED;

  public boolean isTerminal() {
    return switch (this) {
      case CONFIRMED, FAILED, EXPIRED, CANCELLED -> true;
      case PENDING, PAYMENT_PENDING, CONFIRMING, REFUNDING -> false;
    };
  }
}
