package dev.ticketpool.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ticketpool.booking.app.BookingEvent;
import dev.ticketpool.booking.app.BookingOutbox;
import dev.ticketpool.booking.app.Command;
import dev.ticketpool.booking.app.LockedBooking;
import dev.ticketpool.booking.persistence.BookingRepository;
import dev.ticketpool.booking.persistence.BookingRepository.InsertResult;
import dev.ticketpool.booking.persistence.BookingRepository.NewBooking;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Đọc dòng outbox thật do OutboxWriter ghi. Mọi lệnh và sự kiện của một booking mang bookingId làm khóa và traceId của booking. */
class BookingOutboxTest extends BookingIntegrationTest {

  @Autowired BookingOutbox outbox;
  @Autowired BookingRepository repo;

  private final UUID bookingId = UUID.randomUUID();
  private final UUID eventId = UUID.randomUUID();

  private NewBooking booking(String token, String email, List<String> seats) {
    return new NewBooking(bookingId, "alice", "key-" + UUID.randomUUID(), "d".repeat(64), eventId, seats, token, 2500L * seats.size(), "USD", email,
        "trace-outbox");
  }

  private void inBooking(NewBooking n, Consumer<LockedBooking> body) {
    tx.executeWithoutResult(status -> body.accept(((InsertResult.Created) repo.insert(n)).locked()));
  }

  private void inBooking(Consumer<LockedBooking> body) {
    inBooking(booking("test_ok", "alice@example.test", List.of("A:1:1")), body);
  }

  private List<Map<String, Object>> rows() {
    return jdbc.queryForList("""
        select topic, type, message_key, envelope ->> 'traceId' as trace, envelope -> 'payload' ->> 'bookingId' as booking_id,
               (select string_agg(k, ',' order by k) from jsonb_object_keys(envelope -> 'payload') k) as payload_keys
        from outbox order by id
        """);
  }

  private boolean payloadIs(int index, String json) {
    return Boolean.TRUE.equals(jdbc.queryForObject(
        "select (envelope -> 'payload') = cast(? as jsonb) from (select envelope from outbox order by id offset ? limit 1) o",
        Boolean.class, json, index));
  }

  private String payloadField(int index, String expression) {
    return jdbc.queryForObject("select " + expression + " from (select envelope from outbox order by id offset ? limit 1) o", String.class, index);
  }

  @Test
  void everyCommandGoesToTheRightTopicWithTypeKeyAndTrace() {
    inBooking(b -> {
      outbox.send(b, new Command.HoldSeats());
      outbox.send(b, new Command.ChargePayment());
      outbox.send(b, new Command.ConfirmSeats());
      outbox.send(b, new Command.ReleaseSeats());
      outbox.send(b, new Command.RefundPayment("EXPIRED_HOLD"));
    });

    List<Map<String, Object>> rows = rows();
    assertThat(rows).hasSize(5);
    String[][] expected = {
        {"seat-inventory.commands", "HoldSeats"},
        {"payment.commands", "ChargePayment"},
        {"seat-inventory.commands", "ConfirmSeats"},
        {"seat-inventory.commands", "ReleaseSeats"},
        {"payment.commands", "RefundPayment"}};
    for (int i = 0; i < expected.length; i++) {
      assertThat(rows.get(i)).as("message %d", i)
          .containsEntry("topic", expected[i][0]).containsEntry("type", expected[i][1])
          .containsEntry("message_key", bookingId.toString()).containsEntry("trace", "trace-outbox")
          .containsEntry("booking_id", bookingId.toString());
    }
    assertThat(payloadIs(4, "{\"bookingId\":\"" + bookingId + "\",\"reason\":\"EXPIRED_HOLD\"}")).isTrue();
    assertThat(payloadIs(2, "{\"bookingId\":\"" + bookingId + "\"}")).isTrue();
    assertThat(payloadIs(3, "{\"bookingId\":\"" + bookingId + "\"}")).isTrue();
  }

  @Test
  void holdSeatsCarriesOwnerEventAndSeatsInRequestOrder() {
    inBooking(booking("test_ok", null, List.of("B:2:2", "A:1:1", "A:1:3")), b -> outbox.send(b, new Command.HoldSeats()));

    assertThat(payloadIs(0, "{\"bookingId\":\"" + bookingId + "\",\"eventId\":\"" + eventId
        + "\",\"owner\":\"alice\",\"seats\":[\"B:2:2\",\"A:1:1\",\"A:1:3\"]}")).isTrue();
  }

  @Test
  void chargePaymentCarriesAmountAsAJsonIntegerAndTheTokenVerbatim() {
    inBooking(booking("test_slow", null, List.of("A:1:1")), b -> outbox.send(b, new Command.ChargePayment()));

    assertThat(payloadField(0, "jsonb_typeof(envelope -> 'payload' -> 'amountMinor')")).isEqualTo("number");
    assertThat(payloadField(0, "envelope -> 'payload' ->> 'amountMinor'")).as("2500, not 2500.0 and not a string").isEqualTo("2500");
    assertThat(payloadField(0, "envelope -> 'payload' ->> 'currency'")).isEqualTo("USD");
    assertThat(payloadField(0, "envelope -> 'payload' ->> 'paymentToken'")).isEqualTo("test_slow");
    assertThat(payloadField(0, "envelope::text")).as("the stored text has no 2500.0 anywhere").doesNotContain("2500.0");
  }

  @Test
  void aBookingWithoutATokenSendsAJsonNullSoPaymentAppliesItsDefault() {
    inBooking(booking(null, null, List.of("A:1:1")), b -> outbox.send(b, new Command.ChargePayment()));

    assertThat(payloadField(0, "jsonb_typeof(envelope -> 'payload' -> 'paymentToken')")).isEqualTo("null");
  }

  @Test
  void aTokenWithSpacesAndSymbolsIsNotTrimmedOrChanged() {
    String odd = "  Test_OK ~!@#$%^&*()\"'  ";
    inBooking(booking(odd, null, List.of("A:1:1")), b -> outbox.send(b, new Command.ChargePayment()));

    assertThat(payloadField(0, "envelope -> 'payload' ->> 'paymentToken'")).isEqualTo(odd);
  }

  @Test
  void sendingTheSameCommandTwiceUsesTwoDifferentMessageIds() {
    inBooking(b -> {
      outbox.send(b, new Command.ConfirmSeats());
      outbox.send(b, new Command.ConfirmSeats());
      outbox.send(b, new Command.RefundPayment("CANCELLED"));
      outbox.send(b, new Command.RefundPayment("CANCELLED"));
    });

    assertThat(jdbc.queryForObject("select count(*) from outbox", Integer.class)).isEqualTo(4);
    assertThat(jdbc.queryForObject("select count(distinct message_id) from outbox", Integer.class)).isEqualTo(4);
    assertThat(jdbc.queryForObject("select count(distinct envelope ->> 'messageId') from outbox", Integer.class)).isEqualTo(4);
  }

  @Test
  void anEventGoesToBookingEventsInTheSameTransaction() {
    assertThatThrownBy(() -> inBooking(b -> {
      outbox.emit(b, new BookingEvent.Cancelled());
      throw new IllegalStateException("roll back");
    })).isInstanceOf(IllegalStateException.class);
    assertThat(jdbc.queryForObject("select count(*) from outbox", Integer.class)).as("a rolled-back transaction leaves no event").isZero();
    assertThat(jdbc.queryForObject("select count(*) from booking", Integer.class)).isZero();

    inBooking(b -> outbox.emit(b, new BookingEvent.Cancelled()));

    assertThat(rows()).singleElement().satisfies(row -> assertThat(row)
        .containsEntry("topic", "booking.events").containsEntry("type", "BookingCancelled")
        .containsEntry("message_key", bookingId.toString()).containsEntry("trace", "trace-outbox"));
  }

  @Test
  void sendAndEmitWithoutATransactionAreRejected() {
    LockedBooking[] token = new LockedBooking[1];
    inBooking(b -> token[0] = b);

    assertThatThrownBy(() -> outbox.send(token[0], new Command.ConfirmSeats())).isInstanceOf(IllegalStateException.class);
    assertThatThrownBy(() -> outbox.emit(token[0], new BookingEvent.Expired())).isInstanceOf(IllegalStateException.class);
    assertThat(jdbc.queryForObject("select count(*) from outbox", Integer.class)).isZero();
  }

  @Test
  void bookingConfirmedCarriesTheContactEmailAndNothingElseDoes() {
    inBooking(booking("test_ok", "alice@example.test", List.of("A:1:1", "A:1:2")), b -> {
      outbox.send(b, new Command.HoldSeats());
      outbox.send(b, new Command.ChargePayment());
      outbox.send(b, new Command.ConfirmSeats());
      outbox.send(b, new Command.ReleaseSeats());
      outbox.send(b, new Command.RefundPayment("LATE_PAYMENT"));
      outbox.emit(b, new BookingEvent.Confirmed());
      outbox.emit(b, new BookingEvent.Failed("CARD_DECLINED"));
      outbox.emit(b, new BookingEvent.Expired());
      outbox.emit(b, new BookingEvent.Cancelled());
    });

    List<Map<String, Object>> rows = rows();
    assertThat(rows).hasSize(9);
    for (int i = 0; i < 5; i++) {
      assertThat(rows.get(i).get("payload_keys").toString()).as("command %d", i).doesNotContain("mail");
      assertThat(payloadField(i, "envelope::text")).as("command %d", i).doesNotContain("alice@example.test");
    }
    assertThat(rows.get(5)).containsEntry("type", "BookingConfirmed").containsEntry("topic", "booking.events");
    assertThat(payloadIs(5, "{\"bookingId\":\"" + bookingId + "\",\"eventId\":\"" + eventId
        + "\",\"owner\":\"alice\",\"seats\":[\"A:1:1\",\"A:1:2\"],\"contactEmail\":\"alice@example.test\"}")).isTrue();
    assertThat(payloadIs(6, "{\"bookingId\":\"" + bookingId + "\",\"code\":\"CARD_DECLINED\"}")).isTrue();
    assertThat(payloadIs(7, "{\"bookingId\":\"" + bookingId + "\"}")).isTrue();
    assertThat(payloadIs(8, "{\"bookingId\":\"" + bookingId + "\"}")).isTrue();
    assertThat(rows.subList(6, 9)).allSatisfy(r -> assertThat(r.get("payload_keys").toString()).doesNotContain("mail"));
  }

  @Test
  void aConfirmedBookingWithoutAnEmailCarriesAJsonNull() {
    inBooking(booking("test_ok", null, List.of("A:1:1")), b -> outbox.emit(b, new BookingEvent.Confirmed()));

    assertThat(payloadField(0, "jsonb_typeof(envelope -> 'payload' -> 'contactEmail')")).isEqualTo("null");
  }
}
