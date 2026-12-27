package dev.ticketpool.inventory;

import static org.assertj.core.api.Assertions.assertThat;

import au.com.dius.pact.provider.MessageAndMetadata;
import au.com.dius.pact.provider.PactVerifyProvider;
import au.com.dius.pact.provider.junit5.MessageTestTarget;
import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junit5.PactVerificationInvocationContextProvider;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.loader.PactFolder;
import dev.ticketpool.inventory.app.ExpirySweeper;
import dev.ticketpool.inventory.app.HoldService;
import dev.ticketpool.inventory.messaging.SeatMessages;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * The seat facts realtime reads (pacts/realtime-seat-inventory-facts.json), checked against the outbox rows that the production code writes:
 * each case drives HoldService or ExpirySweeper, which call the real OutboxSeatEventPublisher, and hands the pact the envelope of the row.
 * The provider name is seat-inventory-facts, not seat-inventory: InventoryReplyPactVerificationTest loads every pact of its provider name.
 * The topic of the row travels as metadata, which pact-jvm compares with the topic of the pact.
 */
@Provider("seat-inventory-facts")
@PactFolder("../../pacts")
class SeatFactsPactVerificationTest extends InventoryIntegrationTest {

  @Autowired HoldService holds;
  @Autowired ExpirySweeper sweeper;

  @BeforeEach
  void target(PactVerificationContext context) {
    context.setTarget(new MessageTestTarget());
  }

  @TestTemplate
  @ExtendWith(PactVerificationInvocationContextProvider.class)
  void verify(PactVerificationContext context) {
    context.verifyInteraction();
  }

  @PactVerifyProvider("a SeatsHeld fact")
  MessageAndMetadata seatsHeld() {
    UUID event = openEvent();
    holds.hold(UUID.randomUUID(), event, "alice", List.of("A:1:1", "A:1:2"));
    return fact(event, SeatMessages.SEATS_HELD);
  }

  @PactVerifyProvider("a SeatsSold fact")
  MessageAndMetadata seatsSold() {
    UUID event = openEvent();
    UUID hold = UUID.randomUUID();
    holds.hold(hold, event, "alice", List.of("A:1:1", "A:1:2"));
    holds.confirm(hold);
    return fact(event, SeatMessages.SEATS_SOLD);
  }

  @PactVerifyProvider("a SeatsReleased fact with reason RELEASED")
  MessageAndMetadata seatsReleased() {
    UUID event = openEvent();
    UUID hold = UUID.randomUUID();
    holds.hold(hold, event, "alice", List.of("A:1:1"));
    holds.release(hold);
    return fact(event, SeatMessages.SEATS_RELEASED);
  }

  @PactVerifyProvider("a SeatsReleased fact with reason EXPIRED")
  MessageAndMetadata seatsExpired() {
    UUID event = openEvent();
    UUID hold = UUID.randomUUID();
    holds.hold(hold, event, "alice", List.of("A:1:1", "A:1:2"));
    expireHold(hold);
    assertThat(sweeper.sweepOnce()).isEqualTo(1);
    return fact(event, SeatMessages.SEATS_RELEASED);
  }

  private MessageAndMetadata fact(UUID event, String type) {
    Map<String, Object> row = jdbc.queryForMap(
        "select topic, envelope::text as envelope from outbox where message_key = ? and type = ? order by id desc limit 1",
        event.toString(), type);
    return new MessageAndMetadata(((String) row.get("envelope")).getBytes(StandardCharsets.UTF_8), Map.of("topic", row.get("topic")));
  }
}
