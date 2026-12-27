package dev.ticketpool.realtime.web;

/** The path segment is not an event id. Carries no text: the value is the caller's. */
final class InvalidEventIdException extends RuntimeException {

  InvalidEventIdException() {
    super("not an event id", null, false, false);
  }
}
