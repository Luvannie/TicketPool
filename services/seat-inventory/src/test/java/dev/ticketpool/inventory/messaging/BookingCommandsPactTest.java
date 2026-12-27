package dev.ticketpool.inventory.messaging;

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
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * Ba lệnh của booking mà seat-inventory đọc (E19), chỉ liệt kê trường SeatCommandHandler ĐỌC. File pacts/seat-inventory-booking.json do test này
 * ghi; booking verify nó bằng dòng outbox thật. Mọi ví dụ là hằng cố định: ví dụ sinh ngẫu nhiên làm file pact đổi sau mỗi lần chạy và bước CI
 * "git status --porcelain -- pacts" đỏ. Thông điệp được giải mã bằng EnvelopeCodec và record thật của SeatCommandHandler; handler kiểm khóa của bao thư
 * bằng bookingId trong payload (requireBookingId, private), nên test này kiểm cùng điều đó.
 */
@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "booking", providerType = ProviderType.ASYNCH, pactVersion = PactSpecVersion.V4)
class BookingCommandsPactTest {

  private static final String UUID_RE = "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";
  private static final UUID BOOKING_ID = UUID.fromString("b0000000-0000-4000-8000-000000000001");
  private static final UUID EVENT_ID = UUID.fromString("e0000000-0000-4000-8000-000000000001");
  private static final String MESSAGE_ID = "c0000000-0000-4000-8000-000000000001";
  private static final EnvelopeCodec CODEC = new EnvelopeCodec();

  private static PactDslJsonBody command(String type) {
    return new PactDslJsonBody()
        .stringMatcher("messageId", UUID_RE, MESSAGE_ID)
        .stringValue("type", type)
        .stringMatcher("key", UUID_RE, BOOKING_ID.toString())
        .object("payload")
        .stringMatcher("bookingId", UUID_RE, BOOKING_ID.toString());
  }

  private static Map<String, Object> topic() {
    return Map.of("topic", SeatMessages.COMMANDS);
  }

  private static Envelope consume(List<V4Interaction.AsynchronousMessage> messages, String type) {
    assertThat(messages).hasSize(1);
    V4Interaction.AsynchronousMessage message = messages.get(0);
    assertThat(message.getMetadata().get("topic")).isEqualTo(SeatMessages.COMMANDS);
    Envelope envelope = CODEC.read(message.contentsAsString());
    assertThat(envelope.type()).isEqualTo(type);
    assertThat(envelope.key()).isEqualTo(BOOKING_ID.toString());
    return envelope;
  }

  @Pact(consumer = "seat-inventory", provider = "booking")
  V4Pact holdSeats(MessagePactBuilder builder) {
    return builder.expectsToReceive("a HoldSeats command")
        .withMetadata(topic())
        .withContent(command(SeatMessages.HOLD_SEATS)
            .stringMatcher("eventId", UUID_RE, EVENT_ID.toString())
            .stringType("owner", "alice")
            .eachLike("seats", PactDslJsonRootValue.stringType("A:1:1"))
            .closeObject())
        .toPact(V4Pact.class);
  }

  @Pact(consumer = "seat-inventory", provider = "booking")
  V4Pact confirmSeats(MessagePactBuilder builder) {
    return builder.expectsToReceive("a ConfirmSeats command")
        .withMetadata(topic())
        .withContent(command(SeatMessages.CONFIRM_SEATS).closeObject())
        .toPact(V4Pact.class);
  }

  @Pact(consumer = "seat-inventory", provider = "booking")
  V4Pact releaseSeats(MessagePactBuilder builder) {
    return builder.expectsToReceive("a ReleaseSeats command")
        .withMetadata(topic())
        .withContent(command(SeatMessages.RELEASE_SEATS).closeObject())
        .toPact(V4Pact.class);
  }

  @Test
  @PactTestFor(pactMethod = "holdSeats")
  void holdSeatsCarriesEverythingTheHandlerReads(List<V4Interaction.AsynchronousMessage> messages) {
    Envelope envelope = consume(messages, SeatMessages.HOLD_SEATS);

    SeatMessages.HoldSeats command = CODEC.payload(envelope, SeatMessages.HoldSeats.class);

    assertThat(command.bookingId()).isEqualTo(BOOKING_ID);
    assertThat(command.eventId()).isEqualTo(EVENT_ID);
    assertThat(command.owner()).isEqualTo("alice");
    assertThat(command.seats()).containsExactly("A:1:1");
  }

  @Test
  @PactTestFor(pactMethod = "confirmSeats")
  void confirmSeatsNeedsOnlyTheBookingId(List<V4Interaction.AsynchronousMessage> messages) {
    Envelope envelope = consume(messages, SeatMessages.CONFIRM_SEATS);

    assertThat(CODEC.payload(envelope, SeatMessages.ConfirmSeats.class).bookingId()).isEqualTo(BOOKING_ID);
  }

  @Test
  @PactTestFor(pactMethod = "releaseSeats")
  void releaseSeatsNeedsOnlyTheBookingId(List<V4Interaction.AsynchronousMessage> messages) {
    Envelope envelope = consume(messages, SeatMessages.RELEASE_SEATS);

    assertThat(CODEC.payload(envelope, SeatMessages.ReleaseSeats.class).bookingId()).isEqualTo(BOOKING_ID);
  }
}
