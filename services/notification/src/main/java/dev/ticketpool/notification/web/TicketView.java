package dev.ticketpool.notification.web;

import dev.ticketpool.notification.app.Ticket;
import java.util.List;
import java.util.UUID;

record TicketView(UUID bookingId, UUID eventId, String ticketCode, List<String> seats) {

  static TicketView of(Ticket ticket) {
    return new TicketView(ticket.bookingId(), ticket.eventId(), ticket.code(), ticket.seats());
  }
}
