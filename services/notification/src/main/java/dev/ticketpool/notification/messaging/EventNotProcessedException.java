package dev.ticketpool.notification.messaging;

/** Carries only a class name and has no cause: spring-kafka logs whatever is thrown, and a database message can quote the row. */
class EventNotProcessedException extends RuntimeException {

  EventNotProcessedException(RuntimeException failure) {
    super("booking.events record not processed: " + failure.getClass().getSimpleName());
  }
}
