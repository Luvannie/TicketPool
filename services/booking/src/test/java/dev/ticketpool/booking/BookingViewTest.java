package dev.ticketpool.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.JsonNode;

/**
 * ADR 0011 Task 7b: view REST công bố hạn thanh toán THẬT (deadline_at) để UI đếm ngược, và chỉ trong PAYMENT_PENDING. Ở PENDING, CONFIRMING
 * và REFUNDING deadline_at là hạn chờ trả lời hoặc giờ gửi lại: người dùng không làm được gì trước nó, nên view giấu nó (null). Hạn giữ ghế
 * (hold_expires_at) không còn trong view.
 */
class BookingViewTest extends BookingRestTest {

  private JsonNode view(UUID id) throws Exception {
    return json(read("alice", id.toString()).andExpect(status().isOk()).andReturn());
  }

  @Test
  void paymentDeadlineIsTheStoredDeadlineWhileThePaymentIsPending() throws Exception {
    UUID paying = seed(new Seed().state("PAYMENT_PENDING").hold(LATER).deadline(SOON));
    Instant stored = jdbc.queryForObject("select deadline_at from booking where id = ?", Timestamp.class, paying).toInstant();

    JsonNode view = view(paying);

    assertThat(view.has("paymentDeadline")).as("the key is present").isTrue();
    assertThat(view.get("paymentDeadline").isNull()).as("the stored instant is not hidden").isFalse();
    assertThat(Instant.parse(view.get("paymentDeadline").asString())).isEqualTo(stored);
  }

  @ParameterizedTest(name = "paymentDeadline is null in {0} although deadline_at is set")
  @ValueSource(strings = {"PENDING", "CONFIRMING", "REFUNDING"})
  void paymentDeadlineIsNullWhereDeadlineAtIsNotSomethingTheCustomerCanActOn(String state) throws Exception {
    Seed seed = new Seed().state(state).deadline(SOON);
    if (!state.equals("PENDING")) {
      seed.hold(LATER);
    }
    if (state.equals("REFUNDING")) {
      seed.outcome("CANCELLED");
    }
    UUID id = seed(seed);
    assertThat(jdbc.queryForObject("select deadline_at is not null from booking where id = ?", Boolean.class, id))
        .as("the seed really has a deadline, so the null below is a decision of the view").isTrue();

    JsonNode view = view(id);

    assertThat(view.has("paymentDeadline")).as("the key is present").isTrue();
    assertThat(view.get("paymentDeadline").isNull()).as("a resend or reply deadline is not a payment deadline").isTrue();
  }

  @Test
  void paymentDeadlineIsNullAfterTheBookingEnded() throws Exception {
    JsonNode view = view(seed(new Seed().state("CONFIRMED").hold(LATER)));

    assertThat(view.has("paymentDeadline")).as("the key is present").isTrue();
    assertThat(view.get("paymentDeadline").isNull()).isTrue();
  }

  @Test
  void theViewNoLongerCarriesTheHoldExpiry() throws Exception {
    JsonNode view = view(seed(new Seed().state("PAYMENT_PENDING").hold(LATER).deadline(SOON)));

    assertThat(view.has("holdExpiresAt")).as("the seat hold lasts longer than the payment window and is not what the customer waits for").isFalse();
  }
}
