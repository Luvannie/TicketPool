package dev.ticketpool.booking.pact;

import static dev.ticketpool.booking.pact.ReplyPacts.INSTANT_RE;
import static dev.ticketpool.booking.pact.ReplyPacts.consume;
import static dev.ticketpool.booking.pact.ReplyPacts.reply;
import static dev.ticketpool.booking.pact.ReplyPacts.topic;
import static org.assertj.core.api.Assertions.assertThat;

import au.com.dius.pact.consumer.MessagePactBuilder;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.consumer.junit5.ProviderType;
import au.com.dius.pact.core.model.PactSpecVersion;
import au.com.dius.pact.core.model.V4Interaction;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;
import dev.ticketpool.booking.app.SagaInput;
import dev.ticketpool.booking.messaging.BookingMessages;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/** Sáu trả lời của seat-inventory mà booking đọc (E19). File pacts/booking-seat-inventory.json do test này ghi. */
@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "seat-inventory", providerType = ProviderType.ASYNCH, pactVersion = PactSpecVersion.V4)
class SeatInventoryReplyPactTest {

  private static final String TOPIC = BookingMessages.SEAT_REPLIES;

  @Pact(consumer = "booking", provider = "seat-inventory")
  V4Pact seatsHeld(MessagePactBuilder builder) {
    return builder.expectsToReceive("a SeatsHeld reply")
        .withMetadata(topic(TOPIC))
        .withContent(reply(BookingMessages.SEATS_HELD).stringMatcher("expiresAt", INSTANT_RE, "2026-12-27T00:10:00Z").closeObject())
        .toPact(V4Pact.class);
  }

  @Pact(consumer = "booking", provider = "seat-inventory")
  V4Pact seatsHoldFailed(MessagePactBuilder builder) {
    return builder.expectsToReceive("a SeatsHoldFailed reply")
        .withMetadata(topic(TOPIC))
        .withContent(reply(BookingMessages.SEATS_HOLD_FAILED).stringType("code", "SEAT_ALREADY_HELD").closeObject())
        .toPact(V4Pact.class);
  }

  @Pact(consumer = "booking", provider = "seat-inventory")
  V4Pact seatsConfirmed(MessagePactBuilder builder) {
    return builder.expectsToReceive("a SeatsConfirmed reply")
        .withMetadata(topic(TOPIC))
        .withContent(reply(BookingMessages.SEATS_CONFIRMED).closeObject())
        .toPact(V4Pact.class);
  }

  @Pact(consumer = "booking", provider = "seat-inventory")
  V4Pact seatsConfirmFailed(MessagePactBuilder builder) {
    return builder.expectsToReceive("a SeatsConfirmFailed reply")
        .withMetadata(topic(TOPIC))
        .withContent(reply(BookingMessages.SEATS_CONFIRM_FAILED).stringType("code", "HOLD_NOT_FOUND").closeObject())
        .toPact(V4Pact.class);
  }

  @Pact(consumer = "booking", provider = "seat-inventory")
  V4Pact seatsReleased(MessagePactBuilder builder) {
    return builder.expectsToReceive("a SeatsReleased reply")
        .withMetadata(topic(TOPIC))
        .withContent(reply(BookingMessages.SEATS_RELEASED).closeObject())
        .toPact(V4Pact.class);
  }

  @Pact(consumer = "booking", provider = "seat-inventory")
  V4Pact seatsReleaseFailed(MessagePactBuilder builder) {
    return builder.expectsToReceive("a SeatsReleaseFailed reply")
        .withMetadata(topic(TOPIC))
        .withContent(reply(BookingMessages.SEATS_RELEASE_FAILED).stringType("code", "HOLD_ALREADY_CONFIRMED").closeObject())
        .toPact(V4Pact.class);
  }

  @Test
  @PactTestFor(pactMethod = "seatsHeld")
  void seatsHeldCarriesTheHoldExpiry(List<V4Interaction.AsynchronousMessage> messages) {
    assertThat(consume(messages)).isEqualTo(new SagaInput.SeatsHeld(Instant.parse("2026-12-27T00:10:00Z")));
  }

  @Test
  @PactTestFor(pactMethod = "seatsHoldFailed")
  void seatsHoldFailedCarriesItsCode(List<V4Interaction.AsynchronousMessage> messages) {
    assertThat(consume(messages)).isEqualTo(new SagaInput.SeatsHoldFailed("SEAT_ALREADY_HELD"));
  }

  @Test
  @PactTestFor(pactMethod = "seatsConfirmed")
  void seatsConfirmedNeedsNoMoreThanTheBookingId(List<V4Interaction.AsynchronousMessage> messages) {
    assertThat(consume(messages)).isEqualTo(new SagaInput.SeatsConfirmed());
  }

  @Test
  @PactTestFor(pactMethod = "seatsConfirmFailed")
  void seatsConfirmFailedCarriesItsCode(List<V4Interaction.AsynchronousMessage> messages) {
    assertThat(consume(messages)).isEqualTo(new SagaInput.SeatsConfirmFailed("HOLD_NOT_FOUND"));
  }

  @Test
  @PactTestFor(pactMethod = "seatsReleased")
  void seatsReleasedNeedsNoMoreThanTheBookingId(List<V4Interaction.AsynchronousMessage> messages) {
    assertThat(consume(messages)).isEqualTo(new SagaInput.SeatsReleased());
  }

  @Test
  @PactTestFor(pactMethod = "seatsReleaseFailed")
  void seatsReleaseFailedCarriesItsCode(List<V4Interaction.AsynchronousMessage> messages) {
    assertThat(consume(messages)).isEqualTo(new SagaInput.SeatsReleaseFailed("HOLD_ALREADY_CONFIRMED"));
  }
}
