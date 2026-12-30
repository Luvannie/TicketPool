package dev.ticketpool.notification.app;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

public record Ticket(UUID bookingId, UUID eventId, List<String> seats) {

  /** A label for people. It grants nothing: access is decided by owner or admin. */
  public String code() {
    return "TP-" + bookingId.toString().substring(0, 8).toUpperCase(Locale.ROOT);
  }
}
