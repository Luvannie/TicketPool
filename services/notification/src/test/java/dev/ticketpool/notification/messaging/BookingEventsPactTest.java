package dev.ticketpool.notification.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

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
import dev.ticketpool.notification.app.ConfirmedBooking;
import dev.ticketpool.notification.app.EmailAddress;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/** Writes pacts/notification-booking-events.json. Every example is a constant: a random one would change the file on every run. */
@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "booking-events", providerType = ProviderType.ASYNCH, pactVersion = PactSpecVersion.V4)
class BookingEventsPactTest {

  private static final String UUID_RE = "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";
  private static final String BOOKING_ID = "b0000000-0000-4000-8000-000000000001";
  private static final String EVENT_ID = "e0000000-0000-4000-8000-000000000001";
  private static final String MESSAGE_ID = "c0000000-0000-4000-8000-000000000001";
  private static final EnvelopeCodec CODEC = new EnvelopeCodec();

  private static PactDslJsonBody event(String type) {
    return new PactDslJsonBody()
        .stringMatcher("messageId", UUID_RE, MESSAGE_ID)
        .stringValue("type", type)
        .stringMatcher("key", UUID_RE, BOOKING_ID)
        .object("payload")
        .stringMatcher("bookingId", UUID_RE, BOOKING_ID);
  }

  private static PactDslJsonBody confirmed() {
    return event("BookingConfirmed")
        .stringMatcher("eventId", UUID_RE, EVENT_ID)
        .stringType("owner", "alice")
        .minArrayLike("seats", 1, PactDslJsonRootValue.stringType("A:1:1"), 1);
  }

  private static V4Pact pact(MessagePactBuilder builder, String description, PactDslJsonBody payload) {
    return builder.expectsToReceive(description).withMetadata(Map.of("topic", BookingEvents.TOPIC)).withContent(payload.closeObject()).toPact(V4Pact.class);
  }

  private static Envelope envelope(List<V4Interaction.AsynchronousMessage> messages) {
    assertThat(messages).hasSize(1);
    assertThat(messages.getFirst().getMetadata().get("topic")).isEqualTo(BookingEvents.TOPIC);
    return CODEC.read(messages.getFirst().contentsAsString());
  }

  private static ConfirmedBooking read(List<V4Interaction.AsynchronousMessage> messages) {
    Envelope envelope = envelope(messages);
    return CODEC.payload(envelope, BookingEvents.BookingConfirmed.class).toBooking(envelope.key());
  }

  @Pact(consumer = "notification", provider = "booking-events")
  V4Pact withAddress(MessagePactBuilder builder) {
    return pact(builder, "a BookingConfirmed event with a contact address", confirmed().stringType("contactEmail", "alice@example.test"));
  }

  @Pact(consumer = "notification", provider = "booking-events")
  V4Pact withoutAddress(MessagePactBuilder builder) {
    return pact(builder, "a BookingConfirmed event without a contact address", confirmed().nullValue("contactEmail"));
  }

  @Pact(consumer = "notification", provider = "booking-events")
  V4Pact failed(MessagePactBuilder builder) {
    return pact(builder, "a BookingFailed event", event("BookingFailed"));
  }

  @Test
  @PactTestFor(pactMethod = "withAddress")
  void aConfirmedBookingWithAnAddressHasARecipient(List<V4Interaction.AsynchronousMessage> messages) {
    ConfirmedBooking booking = read(messages);
    assertThat(booking.owner()).isEqualTo("alice");
    assertThat(booking.ticket().bookingId()).hasToString(BOOKING_ID);
    assertThat(booking.ticket().eventId()).hasToString(EVENT_ID);
    assertThat(booking.ticket().seats()).containsExactly("A:1:1");
    assertThat(booking.recipient()).map(EmailAddress::value).contains("alice@example.test");
  }

  @Test
  @PactTestFor(pactMethod = "withoutAddress")
  void aConfirmedBookingWithoutAnAddressHasNone(List<V4Interaction.AsynchronousMessage> messages) {
    assertThat(read(messages).recipient()).isEmpty();
  }

  /** The handler gets no inbox and no repository here: touching either would throw. */
  @Test
  @PactTestFor(pactMethod = "failed")
  void aFailedBookingIsIgnored(List<V4Interaction.AsynchronousMessage> messages) {
    assertThatCode(() -> new BookingEventHandler(CODEC, null, null, null).handle(envelope(messages))).doesNotThrowAnyException();
  }
}
