package dev.ticketpool.booking.web;

import dev.ticketpool.booking.app.Booking;
import dev.ticketpool.booking.app.BookingState;
import dev.ticketpool.booking.app.Outcome;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Cái khách được thấy của một booking. Không có owner, token thanh toán, email, trace id, attention và attempts. */
record BookingView(
    UUID id,
    UUID eventId,
    List<String> seats,
    BookingState state,
    Outcome outcome,
    String failureCode,
    Instant holdExpiresAt,
    long amountMinor,
    String currency,
    Instant createdAt,
    Instant updatedAt) {

  static BookingView of(Booking b) {
    return new BookingView(b.id(), b.eventId(), b.seats(), b.state(), b.outcome(), b.failureCode(), b.holdExpiresAt(), b.amountMinor(),
        b.currency(), b.createdAt(), b.updatedAt());
  }
}
