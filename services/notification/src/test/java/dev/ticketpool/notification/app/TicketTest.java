package dev.ticketpool.notification.app;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TicketTest {

  @Test
  void theCodeIsTheFirstEightHexOfTheBookingIdInUpperCase() {
    UUID bookingId = UUID.fromString("ab12cd3e-0000-4000-8000-000000000001");
    assertThat(new Ticket(bookingId, UUID.randomUUID(), List.of("A:1:1")).code()).isEqualTo("TP-AB12CD3E");
  }
}
