package dev.ticketpool.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/** E13 (ADR 0008 mục 5). Trạng thái được đặt thẳng bằng SQL, rồi gọi REST: chỉ cổng HTTP và saga được thử, không đường dẫn tới trạng thái. */
class CancelTest extends BookingRestTest {

  private record Start(String name, Seed seed) {
    @Override
    public String toString() {
      return name;
    }
  }

  private List<Map<String, Object>> outbox() {
    return jdbc.queryForList("select topic, type, message_key, envelope -> 'payload' ->> 'reason' as reason from outbox order by id");
  }

  @Test
  void pendingGoesToCancelledWithReleaseSeatsAndBookingCancelled() throws Exception {
    UUID id = seed(new Seed().state("PENDING").deadline(SOON));

    JsonNode view = json(cancel("alice", id.toString()).andExpect(status().isOk()).andReturn());

    assertThat(view.get("state").asString()).isEqualTo("CANCELLED");
    assertThat(view.get("outcome").isNull()).isTrue();
    assertThat(jdbc.queryForObject("select state from booking where id = ?", String.class, id)).isEqualTo("CANCELLED");
    assertThat(jdbc.queryForObject("select deadline_at is null from booking where id = ?", Boolean.class, id)).isTrue();
    assertThat(outbox()).extracting(r -> r.get("topic") + "/" + r.get("type") + "/" + r.get("message_key"))
        .containsExactly("seat-inventory.commands/ReleaseSeats/" + id, "booking.events/BookingCancelled/" + id);
  }

  @Test
  void paymentPendingGoesToRefundingWithOutcomeCancelledAndSendsReleaseSeatsAndRefundPayment() throws Exception {
    UUID id = seed(new Seed().state("PAYMENT_PENDING").hold(LATER).deadline(SOON));

    JsonNode view = json(cancel("alice", id.toString()).andExpect(status().isOk()).andReturn());

    assertThat(view.get("state").asString()).isEqualTo("REFUNDING");
    assertThat(view.get("outcome").asString()).isEqualTo("CANCELLED");
    assertThat(jdbc.queryForObject("select outcome from booking where id = ?", String.class, id)).isEqualTo("CANCELLED");
    assertThat(jdbc.queryForObject("select deadline_at > now() from booking where id = ?", Boolean.class, id))
        .as("a refund reply is awaited").isTrue();
    List<Map<String, Object>> sent = outbox();
    assertThat(sent).extracting(r -> r.get("topic") + "/" + r.get("type")).containsExactly("seat-inventory.commands/ReleaseSeats", "payment.commands/RefundPayment");
    assertThat(sent.get(1)).containsEntry("reason", "CANCELLED").containsEntry("message_key", id.toString());
  }

  static Stream<Start> alreadyCancelling() {
    return Stream.of(
        new Start("CANCELLED", new Seed().state("CANCELLED")),
        new Start("REFUNDING with outcome CANCELLED", new Seed().state("REFUNDING").outcome("CANCELLED").deadline(SOON)));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("alreadyCancelling")
  void aBookingThatIsAlreadyBeingCancelledIs200WithNothingSentAndNothingChanged(Start start) throws Exception {
    UUID id = seed(start.seed());
    String before = rowOf(id.toString());

    JsonNode view = json(cancel("alice", id.toString()).andExpect(status().isOk()).andReturn());

    assertThat(view.get("id").asString()).isEqualTo(id.toString());
    assertThat(view.get("state").asString()).isEqualTo(start.seed().state);
    assertThat(outboxRows()).as("no new command and no new event").isZero();
    assertThat(rowOf(id.toString())).isEqualTo(before);
  }

  static Stream<Start> notCancellable() {
    return Stream.of(
        new Start("CONFIRMING", new Seed().state("CONFIRMING").deadline(SOON)),
        new Start("CONFIRMED", new Seed().state("CONFIRMED")),
        new Start("FAILED", new Seed().state("FAILED").failureCode("CARD_DECLINED")),
        new Start("EXPIRED", new Seed().state("EXPIRED")),
        new Start("REFUNDING with outcome EXPIRED", new Seed().state("REFUNDING").outcome("EXPIRED").deadline(SOON)),
        new Start("REFUNDING with outcome FAILED", new Seed().state("REFUNDING").outcome("FAILED").failureCode("PAYMENT_TIMEOUT").deadline(SOON)));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("notCancellable")
  void aBookingThatCannotBeCancelledIs409AndNothingChanges(Start start) throws Exception {
    UUID id = seed(start.seed());
    String before = rowOf(id.toString());

    cancel("alice", id.toString()).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("BOOKING_NOT_CANCELLABLE"));

    assertThat(outboxRows()).isZero();
    assertThat(rowOf(id.toString())).isEqualTo(before);
  }

  @Test
  void cancellingTwiceSendsTheCommandsOnce() throws Exception {
    UUID id = seed(new Seed().state("PENDING").deadline(SOON));

    cancel("alice", id.toString()).andExpect(status().isOk());
    MvcResult second = cancel("alice", id.toString()).andExpect(status().isOk()).andReturn();

    assertThat(json(second).get("state").asString()).isEqualTo("CANCELLED");
    assertThat(outboxRows()).as("ReleaseSeats and BookingCancelled, once").isEqualTo(2);
  }

  @Test
  void aBookingThatDoesNotExistIs404() throws Exception {
    cancel("alice", UUID.randomUUID().toString()).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("BOOKING_NOT_FOUND"));
    assertThat(outboxRows()).isZero();
  }
}
