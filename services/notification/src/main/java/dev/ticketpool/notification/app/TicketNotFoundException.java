package dev.ticketpool.notification.app;

public class TicketNotFoundException extends RuntimeException {

  public TicketNotFoundException() {
    super("No such ticket");
  }
}
