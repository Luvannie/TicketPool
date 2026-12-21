package dev.ticketpool.inventory.messaging;

import dev.ticketpool.inventory.app.SeatEventPublisher;
import dev.ticketpool.messaging.OutboxWriter;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Ghi sự kiện ghế vào outbox, key = eventId (ADR 0006 mục 3.3). Facts không mang bookingId hay owner. */
@Component
class OutboxSeatEventPublisher implements SeatEventPublisher {

  private final OutboxWriter outbox;

  OutboxSeatEventPublisher(OutboxWriter outbox) {
    this.outbox = outbox;
  }

  @Override
  public void seatsHeld(UUID eventId, List<String> seats, long version) {
    outbox.write(SeatMessages.FACTS, SeatMessages.SEATS_HELD, eventId.toString(),
        new SeatMessages.SeatFact(eventId, seats, version), null);
  }

  @Override
  public void seatsSold(UUID eventId, List<String> seats, long version) {
    outbox.write(SeatMessages.FACTS, SeatMessages.SEATS_SOLD, eventId.toString(),
        new SeatMessages.SeatFact(eventId, seats, version), null);
  }

  @Override
  public void seatsReleased(UUID eventId, List<String> seats, long version, ReleaseReason reason) {
    outbox.write(SeatMessages.FACTS, SeatMessages.SEATS_RELEASED, eventId.toString(),
        new SeatMessages.SeatReleasedFact(eventId, seats, version, reason.name()), null);
  }
}
