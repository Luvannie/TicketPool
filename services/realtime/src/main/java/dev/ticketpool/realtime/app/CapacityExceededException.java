package dev.ticketpool.realtime.app;

public final class CapacityExceededException extends RuntimeException {

  public CapacityExceededException(String message) {
    super(message);
  }
}
