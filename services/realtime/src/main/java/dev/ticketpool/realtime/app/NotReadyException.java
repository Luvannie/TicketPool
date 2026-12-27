package dev.ticketpool.realtime.app;

public final class NotReadyException extends RuntimeException {

  public NotReadyException() {
    super("the fact consumer is not positioned");
  }
}
