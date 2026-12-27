package dev.ticketpool.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.ticketpool.booking.app.Booking;
import dev.ticketpool.booking.app.BookingProperties;
import dev.ticketpool.booking.app.BookingService;
import dev.ticketpool.booking.app.CreateBooking;
import dev.ticketpool.booking.app.SagaRunner;
import dev.ticketpool.booking.persistence.BookingRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** POST /api/bookings: 202, Location, dòng PENDING, đúng MỘT HoldSeats (ADR 0008 mục 5; E4, E11, E17). */
class CreateBookingTest extends BookingRestTest {

  @Autowired BookingRepository repo;
  @Autowired SagaRunner runner;
  @Autowired BookingProperties props;

  @Test
  void createReturns202WithLocationAndAPendingView() throws Exception {
    MvcResult result = create("alice", "key-1", body("A:1:1", "A:1:2")).andExpect(status().isAccepted()).andReturn();

    JsonNode view = json(result);
    String id = view.get("id").asString();
    assertThat(result.getResponse().getHeader("Location")).isEqualTo("/api/bookings/" + id);
    assertThat(result.getResponse().getContentType()).startsWith("application/json");
    assertThat(view.get("eventId").asString()).isEqualTo(EVENT.toString());
    assertThat(strings(view.get("seats"))).containsExactly("A:1:1", "A:1:2");
    assertThat(view.get("state").asString()).isEqualTo("PENDING");
    assertThat(view.get("outcome").isNull()).isTrue();
    assertThat(view.get("failureCode").isNull()).isTrue();
    assertThat(view.get("amountMinor").asLong()).isEqualTo(5000L);
    assertThat(view.get("currency").asString()).isEqualTo("USD");
    assertThat(Instant.parse(view.get("createdAt").asString())).isNotNull();
    assertThat(Instant.parse(view.get("updatedAt").asString())).isNotNull();
    assertThat(view.properties().stream().map(Map.Entry::getKey))
        .as("the view never carries owner, token, email, trace id, attention or attempts")
        .containsExactlyInAnyOrder("id", "eventId", "seats", "state", "outcome", "failureCode", "paymentDeadline", "amountMinor", "currency", "createdAt", "updatedAt");
    assertThat(bookings()).isEqualTo(1);
  }

  @Test
  void itWritesExactlyOneHoldSeatsWithTheOwnerSeatsAndTrace() throws Exception {
    String id = json(create("alice", "key-1", body("B:2:2", "A:1:1", "A:1:3")).andReturn()).get("id").asString();

    assertThat(outboxRows()).as("one HoldSeats and nothing else").isEqualTo(1);
    Map<String, Object> row = jdbc.queryForMap("select topic, type, message_key, envelope ->> 'traceId' as trace from outbox");
    assertThat(row).containsEntry("topic", "seat-inventory.commands").containsEntry("type", "HoldSeats").containsEntry("message_key", id);
    String traceId = jdbc.queryForObject("select trace_id from booking where id = ?::uuid", String.class, id);
    assertThat(row.get("trace")).isEqualTo(traceId);
    assertThat(traceId).as("a UUID without dashes (E4)").matches("[0-9a-f]{32}");
    assertThat(jdbc.queryForObject("select (envelope -> 'payload') = cast(? as jsonb) from outbox", Boolean.class,
        "{\"bookingId\":\"" + id + "\",\"eventId\":\"" + EVENT + "\",\"owner\":\"alice\",\"seats\":[\"B:2:2\",\"A:1:1\",\"A:1:3\"]}"))
        .as("owner is jwt.sub and the seats keep the order of the request (E17)").isTrue();
  }

  @Test
  void amountIsUnitPriceTimesSeatsAndCurrencyComesFromConfig() throws Exception {
    JsonNode view = json(create("alice", "key-1", body("A:1:1", "A:1:2")).andExpect(status().isAccepted()).andReturn());

    assertThat(view.get("amountMinor").asLong()).isEqualTo(5000L);
    assertThat(view.get("currency").asString()).isEqualTo("USD");
    assertThat(jdbc.queryForObject("select amount_minor from booking", Long.class)).isEqualTo(5000L);
    assertThat(jdbc.queryForObject("select currency from booking", String.class)).isEqualTo("USD");

    BookingProperties other = new BookingProperties(1000, "EUR", props.holdReplyTimeout(), props.paymentTimeout(), props.paymentMargin(),
        props.confirmReplyTimeout(), props.refundReplyTimeout(), props.maxAttempts(), props.maxSeats(), props.deadline());
    BookingService service = new BookingService(repo, runner, other);
    Booking elsewhere = tx.execute(s -> service.create(new CreateBooking("alice", null, "key-eur", EVENT, List.of("A:1:1", "A:1:2", "A:1:3"), null)));
    assertThat(elsewhere.amountMinor()).as("another unit price and seat count").isEqualTo(3000L);
    assertThat(elsewhere.currency()).isEqualTo("EUR");
    assertThat(jdbc.queryForObject("select amount_minor from booking where id = ?", Long.class, elsewhere.id())).isEqualTo(3000L);
  }

  @Test
  void paymentTokenIsCopiedVerbatimAndEmailComesFromTheClaim() throws Exception {
    String odd = "  Test_OK ~!@#$%^&*()\"'  ";

    create("alice", "key-1", body(List.of("A:1:1"), odd)).andExpect(status().isAccepted());

    assertThat(jdbc.queryForObject("select payment_token from booking", String.class)).isEqualTo(odd);
    assertThat(jdbc.queryForObject("select contact_email from booking", String.class)).isEqualTo("alice@example.test");
    assertThat(jdbc.queryForObject("select owner from booking", String.class)).isEqualTo("alice");
  }

  @Test
  void aMissingEmailClaimStillCreatesTheBooking() throws Exception {
    create("bob", "key-1", body("A:1:1")).andExpect(status().isAccepted());

    assertThat(jdbc.queryForObject("select contact_email from booking", String.class)).isNull();
    assertThat(jdbc.queryForObject("select owner from booking", String.class)).isEqualTo("bob");
    assertThat(outboxRows("HoldSeats")).isEqualTo(1);
  }

  @Test
  void ownerAndEmailInTheBodyAreIgnored() throws Exception {
    String forged = "{\"eventId\":\"" + EVENT + "\",\"seats\":[\"A:1:1\"],\"owner\":\"mallory\",\"contactEmail\":\"mallory@example.test\",\"email\":\"mallory@example.test\"}";

    create("alice", "key-1", forged).andExpect(status().isAccepted());

    assertThat(jdbc.queryForObject("select owner from booking", String.class)).isEqualTo("alice");
    assertThat(jdbc.queryForObject("select contact_email from booking", String.class)).isEqualTo("alice@example.test");
  }

  @Test
  void theFirstDeadlineIsThirtySecondsOnThePostgresClock() throws Exception {
    create("alice", "key-1", body("A:1:1")).andExpect(status().isAccepted());

    assertThat(jdbc.queryForObject("select deadline_at = created_at + interval '30 seconds' from booking", Boolean.class))
        .as("now() of the creating transaction plus booking.hold-reply-timeout, both from Postgres").isTrue();
    assertThat(jdbc.queryForObject("select state from booking", String.class)).isEqualTo("PENDING");
  }
}
