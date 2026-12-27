package dev.ticketpool.booking.app;

public record SagaTimeouts(int maxAttempts) {
  public SagaTimeouts {
    if (maxAttempts < 0) {
      throw new IllegalArgumentException("maxAttempts must not be negative: " + maxAttempts);
    }
  }
}
