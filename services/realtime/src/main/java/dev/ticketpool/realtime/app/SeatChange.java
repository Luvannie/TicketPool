package dev.ticketpool.realtime.app;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record SeatChange(UUID eventId, SeatStatus status, List<String> seats, long version, String reason) {

  public SeatChange {
    Objects.requireNonNull(eventId, "eventId");
    Objects.requireNonNull(status, "status");
    seats = List.copyOf(seats);
  }
}
