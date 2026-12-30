package dev.ticketpool.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ticketpool.messaging.EnvelopeCodec;
import dev.ticketpool.messaging.MalformedMessageException;
import dev.ticketpool.notification.messaging.BookingEventHandler;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;

class BookingEventHandlerTest extends NotificationIntegrationTest {

  private static final String EVENT = "\"eventId\":\"" + UUID.randomUUID() + "\"";

  @Autowired BookingEventHandler handler;
  @Autowired EnvelopeCodec codec;

  private void handle(String json) {
    handler.handle(codec.read(json));
  }

  private int count(String table) {
    return jdbc.queryForObject("select count(*) from " + table, Integer.class);
  }

  @Test
  void aConfirmedBookingBecomesAPendingRow() {
    UUID id = UUID.randomUUID();
    handle(EventJson.confirmed(UUID.randomUUID(), id, "\"alice@example.test\""));
    assertThat(column(id, "state || ':' || owner || ':' || array_to_string(seats, ',')")).isEqualTo("PENDING:alice:A:1:1,A:1:2");
  }

  @ParameterizedTest
  @ValueSource(strings = {"null", "\"\"", "\"  \"", "\"not an address\"", "\"a@example.test\\r\\nBcc: b@example.test\"", "42", "{\"a\":1}"})
  void anUnusableAddressIsNoRecipientAndNotAPoisonRecord(String emailJson) {
    UUID id = UUID.randomUUID();
    handle(EventJson.confirmed(UUID.randomUUID(), id, emailJson));
    assertThat(column(id, "state")).isEqualTo("NO_RECIPIENT");
  }

  @Test
  void theSameMessageTwiceIsOneRow() {
    UUID id = UUID.randomUUID();
    String json = EventJson.confirmed(UUID.randomUUID(), id, "\"alice@example.test\"");
    handle(json);
    handle(json);
    assertThat(count("notification")).isEqualTo(1);
    assertThat(count("processed_messages")).isEqualTo(1);
  }

  @Test
  void anotherMessageForTheSameBookingIsANoOp() {
    UUID id = UUID.randomUUID();
    handle(EventJson.confirmed(UUID.randomUUID(), id, "\"alice@example.test\""));
    String before = column(id, "notification");
    handle(EventJson.confirmed(UUID.randomUUID(), id, "\"bob@example.test\""));
    assertThat(column(id, "notification")).isEqualTo(before);
    assertThat(count("processed_messages")).isEqualTo(2);
  }

  @ParameterizedTest
  @ValueSource(strings = {"BookingFailed", "BookingExpired", "BookingCancelled"})
  void theOtherThreeEventsAreIgnored(String type) {
    UUID id = UUID.randomUUID();
    handle(EventJson.envelope(UUID.randomUUID(), type, id, "\"bookingId\":\"" + id + "\",\"code\":\"CARD_DECLINED\""));
    assertThat(count("notification")).isZero();
    assertThat(count("processed_messages")).isZero();
  }

  @Test
  void aRecordWithoutTheFieldsOfATicketIsMalformedAndLeavesNothing() {
    UUID id = UUID.randomUUID();
    String booking = "\"bookingId\":\"" + id + "\",";
    String seats = ",\"seats\":[\"A:1:1\"]";
    for (String payload : new String[] {
        EVENT + ",\"owner\":\"alice\"" + seats,
        "\"bookingId\":\"" + UUID.randomUUID() + "\"," + EVENT + ",\"owner\":\"alice\"" + seats,
        booking + "\"owner\":\"alice\"" + seats,
        booking + EVENT + seats,
        booking + EVENT + ",\"owner\":\"" + "o".repeat(101) + "\"" + seats,
        booking + EVENT + ",\"owner\":\"alice\"",
        booking + EVENT + ",\"owner\":\"alice\",\"seats\":[]",
        booking + EVENT + ",\"owner\":\"alice\",\"seats\":[null]",
        booking + EVENT + ",\"owner\":\"alice\",\"seats\":[\"A:1:1\\r\\n\"]",
        booking + EVENT + ",\"owner\":\"alice\",\"seats\":[\"1\",\"2\",\"3\",\"4\",\"5\",\"6\",\"7\",\"8\",\"9\"]"}) {
      assertThatThrownBy(() -> handle(EventJson.envelope(UUID.randomUUID(), "BookingConfirmed", id, payload)))
          .as(payload).isInstanceOf(MalformedMessageException.class);
    }
    assertThatThrownBy(() -> handle(EventJson.envelope(UUID.randomUUID(), "Bogus", id, booking + EVENT)))
        .isInstanceOf(MalformedMessageException.class);
    assertThat(count("notification")).isZero();
    assertThat(count("processed_messages")).isZero();
  }
}
