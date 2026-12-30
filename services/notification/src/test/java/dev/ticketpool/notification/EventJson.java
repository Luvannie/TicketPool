package dev.ticketpool.notification;

import java.util.UUID;

/** Raw JSON as booking writes it (ADR 0006), not built from this module's records, so a renamed field is noticed. */
final class EventJson {

  static final String TOPIC = "booking.events";

  private EventJson() {}

  static String confirmed(UUID messageId, UUID bookingId, String emailJson) {
    return envelope(messageId, "BookingConfirmed", bookingId, """
        "bookingId":"%s","eventId":"%s","owner":"alice","seats":["A:1:1","A:1:2"],"contactEmail":%s"""
        .formatted(bookingId, UUID.randomUUID(), emailJson));
  }

  static String envelope(UUID messageId, String type, UUID bookingId, String payloadFields) {
    return """
        {"messageId":"%s","type":"%s","key":"%s","occurredAt":"2026-12-30T08:00:00Z","traceId":"trace-test","payload":{%s}}"""
        .formatted(messageId, type, bookingId, payloadFields);
  }
}
