package dev.ticketpool.realtime.pact;

import static org.assertj.core.api.Assertions.assertThat;

import au.com.dius.pact.consumer.MessagePactBuilder;
import au.com.dius.pact.consumer.dsl.PactDslJsonBody;
import au.com.dius.pact.consumer.dsl.PactDslJsonRootValue;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.consumer.junit5.ProviderType;
import au.com.dius.pact.core.model.PactSpecVersion;
import au.com.dius.pact.core.model.V4Interaction;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;
import dev.ticketpool.messaging.Envelope;
import dev.ticketpool.messaging.EnvelopeCodec;
import dev.ticketpool.realtime.app.SeatChange;
import dev.ticketpool.realtime.app.SeatStatus;
import dev.ticketpool.realtime.messaging.FactMapper;
import dev.ticketpool.realtime.messaging.RealtimeMessages;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * The seat facts realtime reads from seat-inventory.facts. pacts/realtime-seat-inventory-facts.json is written by this test; seat-inventory
 * verifies it against the outbox rows its own code writes. Every example is a fixed constant, a random one would change the file on every run.
 * Each message goes through the real EnvelopeCodec and the real FactMapper, so a field the mapper stops reading or starts reading differently fails here.
 */
@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "seat-inventory-facts", providerType = ProviderType.ASYNCH, pactVersion = PactSpecVersion.V4)
class SeatFactsPactTest {

  private static final String UUID_RE = "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";
  private static final String EVENT_ID = "e0000000-0000-4000-8000-000000000001";
  private static final String MESSAGE_ID = "c0000000-0000-4000-8000-000000000001";
  private static final String SEAT = "A:1:1";
  private static final EnvelopeCodec CODEC = new EnvelopeCodec();
  private static final FactMapper MAPPER = new FactMapper();

  private static PactDslJsonBody fact(String type, long version) {
    return new PactDslJsonBody()
        .stringMatcher("messageId", UUID_RE, MESSAGE_ID)
        .stringValue("type", type)
        .stringMatcher("key", UUID_RE, EVENT_ID)
        .object("payload")
        .stringMatcher("eventId", UUID_RE, EVENT_ID)
        .minArrayLike("seats", 1, PactDslJsonRootValue.stringType(SEAT), 1)
        .integerType("version", version);
  }

  private static Map<String, Object> topic() {
    return Map.of("topic", RealtimeMessages.FACTS);
  }

  private static Optional<SeatChange> consume(List<V4Interaction.AsynchronousMessage> messages) {
    assertThat(messages).hasSize(1);
    V4Interaction.AsynchronousMessage message = messages.get(0);
    assertThat(message.getMetadata().get("topic")).isEqualTo(RealtimeMessages.FACTS);
    Envelope envelope = CODEC.read(message.contentsAsString());
    assertThat(envelope.key()).isEqualTo(EVENT_ID);
    return MAPPER.toChange(envelope);
  }

  @Pact(consumer = "realtime", provider = "seat-inventory-facts")
  V4Pact seatsHeld(MessagePactBuilder builder) {
    return builder.expectsToReceive("a SeatsHeld fact")
        .withMetadata(topic())
        .withContent(fact(RealtimeMessages.SEATS_HELD, 5921).closeObject())
        .toPact(V4Pact.class);
  }

  @Pact(consumer = "realtime", provider = "seat-inventory-facts")
  V4Pact seatsSold(MessagePactBuilder builder) {
    return builder.expectsToReceive("a SeatsSold fact")
        .withMetadata(topic())
        .withContent(fact(RealtimeMessages.SEATS_SOLD, 5922).closeObject())
        .toPact(V4Pact.class);
  }

  @Pact(consumer = "realtime", provider = "seat-inventory-facts")
  V4Pact seatsReleased(MessagePactBuilder builder) {
    return builder.expectsToReceive("a SeatsReleased fact with reason RELEASED")
        .withMetadata(topic())
        .withContent(fact(RealtimeMessages.SEATS_RELEASED, 6342).stringValue("reason", "RELEASED").closeObject())
        .toPact(V4Pact.class);
  }

  @Pact(consumer = "realtime", provider = "seat-inventory-facts")
  V4Pact seatsExpired(MessagePactBuilder builder) {
    return builder.expectsToReceive("a SeatsReleased fact with reason EXPIRED")
        .withMetadata(topic())
        .withContent(fact(RealtimeMessages.SEATS_RELEASED, 6343).stringValue("reason", "EXPIRED").closeObject())
        .toPact(V4Pact.class);
  }

  @Test
  @PactTestFor(pactMethod = "seatsHeld")
  void aSeatsHeldFactBecomesHeldWithItsVersionAndNoReason(List<V4Interaction.AsynchronousMessage> messages) {
    assertThat(consume(messages)).contains(new SeatChange(UUID.fromString(EVENT_ID), SeatStatus.HELD, List.of(SEAT), 5921, null));
  }

  @Test
  @PactTestFor(pactMethod = "seatsSold")
  void aSeatsSoldFactBecomesSoldWithItsVersionAndNoReason(List<V4Interaction.AsynchronousMessage> messages) {
    assertThat(consume(messages)).contains(new SeatChange(UUID.fromString(EVENT_ID), SeatStatus.SOLD, List.of(SEAT), 5922, null));
  }

  @Test
  @PactTestFor(pactMethod = "seatsReleased")
  void aSeatsReleasedFactBecomesAvailableAndKeepsTheReasonReleased(List<V4Interaction.AsynchronousMessage> messages) {
    assertThat(consume(messages)).contains(new SeatChange(UUID.fromString(EVENT_ID), SeatStatus.AVAILABLE, List.of(SEAT), 6342, "RELEASED"));
  }

  @Test
  @PactTestFor(pactMethod = "seatsExpired")
  void aSeatsReleasedFactBecomesAvailableAndKeepsTheReasonExpired(List<V4Interaction.AsynchronousMessage> messages) {
    assertThat(consume(messages)).contains(new SeatChange(UUID.fromString(EVENT_ID), SeatStatus.AVAILABLE, List.of(SEAT), 6343, "EXPIRED"));
  }
}
