package dev.ticketpool.notification.messaging;

import dev.ticketpool.messaging.LenientTextDeserializer;
import dev.ticketpool.messaging.MalformedMessageException;
import dev.ticketpool.notification.app.ConfirmedBooking;
import dev.ticketpool.notification.app.EmailAddress;
import dev.ticketpool.notification.app.Ticket;
import java.util.List;
import java.util.UUID;
import tools.jackson.databind.annotation.JsonDeserialize;

/** The fields of booking.events this service reads. */
final class BookingEvents {

  static final String TOPIC = "booking.events";
  private static final int MAX_TEXT = 100;
  private static final int MAX_SEATS = 8;

  private BookingEvents() {}

  /** contactEmail never makes a record malformed: whatever is no address means no recipient, and the ticket still exists. */
  record BookingConfirmed(UUID bookingId, UUID eventId, String owner, List<String> seats,
      @JsonDeserialize(using = LenientTextDeserializer.class) String contactEmail) {

    ConfirmedBooking toBooking(String key) {
      if (bookingId == null || !bookingId.toString().equals(key) || eventId == null || !printable(owner)
          || seats == null || seats.isEmpty() || seats.size() > MAX_SEATS || !seats.stream().allMatch(BookingEvents::printable)) {
        throw new MalformedMessageException("BookingConfirmed lacks a field of the ticket");
      }
      return new ConfirmedBooking(new Ticket(bookingId, eventId, List.copyOf(seats)), owner, EmailAddress.parse(contactEmail));
    }
  }

  private static boolean printable(String text) {
    return text != null && !text.isBlank() && text.length() <= MAX_TEXT && text.chars().noneMatch(Character::isISOControl);
  }
}
