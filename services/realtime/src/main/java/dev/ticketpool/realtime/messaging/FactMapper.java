package dev.ticketpool.realtime.messaging;

import dev.ticketpool.messaging.Envelope;
import dev.ticketpool.realtime.app.SeatChange;
import dev.ticketpool.realtime.app.SeatStatus;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import tools.jackson.databind.JsonNode;

public final class FactMapper {

  static final int MAX_SEATS = 100;
  static final int MAX_SEAT_KEY_LENGTH = 100;

  private static final Set<String> RELEASE_REASONS = Set.of("RELEASED", "EXPIRED");

  public Optional<SeatChange> toChange(Envelope envelope) {
    if (envelope == null || envelope.type() == null || envelope.payload() == null || !envelope.payload().isObject()) {
      return Optional.empty();
    }
    SeatStatus status = switch (envelope.type()) {
      case RealtimeMessages.SEATS_HELD -> SeatStatus.HELD;
      case RealtimeMessages.SEATS_SOLD -> SeatStatus.SOLD;
      case RealtimeMessages.SEATS_RELEASED -> SeatStatus.AVAILABLE;
      default -> null;
    };
    JsonNode payload = envelope.payload();
    Optional<UUID> eventId = eventId(payload.path("eventId"));
    Optional<List<String>> seats = seats(payload.path("seats"));
    JsonNode version = payload.path("version");
    if (status == null || eventId.isEmpty() || seats.isEmpty() || !version.isIntegralNumber() || !version.canConvertToLong()) {
      return Optional.empty();
    }
    return Optional.of(new SeatChange(eventId.get(), status, seats.get(), version.longValue(), reason(status, payload.path("reason"))));
  }

  private static Optional<UUID> eventId(JsonNode node) {
    if (!node.isString() || node.stringValue().length() != 36) {
      return Optional.empty();
    }
    try {
      UUID id = UUID.fromString(node.stringValue());
      return id.toString().equals(node.stringValue()) ? Optional.of(id) : Optional.empty();
    } catch (IllegalArgumentException e) {
      return Optional.empty();
    }
  }

  private static Optional<List<String>> seats(JsonNode node) {
    if (!node.isArray() || node.size() == 0 || node.size() > MAX_SEATS) {
      return Optional.empty();
    }
    List<String> seats = new ArrayList<>(node.size());
    for (JsonNode element : node) {
      if (!element.isString() || element.stringValue().length() > MAX_SEAT_KEY_LENGTH) {
        return Optional.empty();
      }
      seats.add(element.stringValue());
    }
    return Optional.of(seats);
  }

  private static String reason(SeatStatus status, JsonNode node) {
    return status == SeatStatus.AVAILABLE && node.isString() && RELEASE_REASONS.contains(node.stringValue()) ? node.stringValue() : null;
  }
}
