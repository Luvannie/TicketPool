package dev.ticketpool.realtime.app;

public sealed interface StreamEvent {

  record Ready(int heartbeatSeconds) implements StreamEvent {}

  record Seats(SeatChange change) implements StreamEvent {}

  record Ping() implements StreamEvent {}

  record Resync(CloseReason reason) implements StreamEvent {}

  enum CloseReason {
    CLIENT,
    OVERFLOW,
    RESTART,
    TOKEN_EXPIRED,
    SHUTDOWN,
    ERROR
  }
}
