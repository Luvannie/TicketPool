package dev.ticketpool.booking;

import static dev.ticketpool.booking.PeerSimulator.payment;
import static dev.ticketpool.booking.PeerSimulator.seat;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * SIMULATED: một peer không bao giờ trả SeatsConfirmed, và một peer luôn trả RefundFailed (kịch bản của test, không phải hành vi đã đo của
 * peer thật). Chứng minh phần của BOOKING: trần gửi lại (E5, E6), attention cùng một dòng ERROR, không còn lệnh nào, và trả lời đến muộn
 * vẫn chuyển trạng thái và xóa attention (E7).
 */
@DisplayName("SIMULATED: peers that stop answering")
class SimulatedAttentionTest extends SimulatedPeerTestBase {

  @Test
  @DisplayName("SIMULATED: a peer that never confirms the seats ends in attention after six ConfirmSeats, and a late SeatsConfirmed still confirms")
  void sixConfirmSeatsLaterTheBookingNeedsAttentionAndALateConfirmationClearsIt() throws Exception {
    peers.on("HoldSeats", c -> seat("SeatsHeld", HELD)).on("ChargePayment", c -> payment("PaymentSucceeded", "\"paymentRef\":\"pay_0123456789ab\""));

    UUID id = book("key-attention-confirm");

    awaitState(id, "CONFIRMING");
    peers.awaitCommands(id, "ConfirmSeats", 1);
    for (int resend = 1; resend <= 5; resend++) {
      forceDue(id);
      assertThat(deadlines.runOnce()).isEqualTo(1);
      peers.awaitCommands(id, "ConfirmSeats", resend + 1);
      assertThat(jdbc.queryForObject("select attempts from booking where id = ?", Integer.class, id)).isEqualTo(resend);
    }
    assertThat(errorsAbout(id)).as("no ERROR before the cap").isEmpty();

    forceDue(id);
    assertThat(deadlines.runOnce()).isEqualTo(1);

    assertThat(jdbc.queryForMap("select state, attempts, attention, deadline_at is null as no_deadline from booking where id = ?", id))
        .containsEntry("state", "CONFIRMING").containsEntry("attempts", 5).containsEntry("attention", true).containsEntry("no_deadline", true);
    assertThat(errorsAbout(id)).as("one ERROR line when the cap is reached").hasSize(1);
    assertThat(distinctMessageIds(id, "ConfirmSeats")).as("six commands, six message ids").isEqualTo(6);
    assertNothingMoreIsSent(id, "ConfirmSeats", 6);
    forceDue(id);
    assertThat(deadlines.runOnce()).as("an attention row is never picked").isZero();
    assertNothingMoreIsSent(id, "ConfirmSeats", 6);

    peers.send(id, seat("SeatsConfirmed", ""));

    awaitState(id, "CONFIRMED");
    assertThat(jdbc.queryForMap("select attention, deadline_at is null as no_deadline from booking where id = ?", id))
        .containsEntry("attention", false).containsEntry("no_deadline", true);
    assertThat(eventTypesOnTheBroker(id, 1)).containsExactly("BookingConfirmed");
  }

  @Test
  @DisplayName("SIMULATED: a peer that rejects every refund ends in attention after six RefundPayment, sent back to back")
  void aPeerThatRejectsEveryRefundReachesTheCapAfterFiveImmediateResends() throws Exception {
    peers.on("HoldSeats", c -> seat("SeatsHeld", HELD))
        .on("ChargePayment", c -> payment("PaymentSucceeded", "\"paymentRef\":\"pay_0123456789ab\""))
        .on("ConfirmSeats", c -> seat("SeatsConfirmFailed", "\"code\":\"HOLD_EXPIRED\""))
        .on("RefundPayment", c -> payment("RefundFailed", "\"code\":\"REFUND_REJECTED\",\"message\":\"simulated\""));

    UUID id = book("key-attention-refund");

    await().atMost(Duration.ofSeconds(60)).pollInterval(Duration.ofMillis(100)).alias("booking " + id + " needs attention")
        .until(() -> jdbc.queryForObject("select attention from booking where id = ?", Boolean.class, id));
    assertThat(jdbc.queryForMap("select state, outcome, attempts, deadline_at is null as no_deadline from booking where id = ?", id))
        .containsEntry("state", "REFUNDING").containsEntry("outcome", "EXPIRED").containsEntry("attempts", 5).containsEntry("no_deadline", true);
    assertThat(errorsAbout(id)).as("one ERROR line when the cap is reached").hasSize(1);
    assertThat(distinctMessageIds(id, "RefundPayment")).as("six commands, six message ids").isEqualTo(6);
    assertNothingMoreIsSent(id, "RefundPayment", 6);
    assertThat(peers.commands(id, "RefundPayment").stream().map(c -> c.payload().get("reason").asString()).distinct().toList())
        .containsExactly("EXPIRED_HOLD");
    assertThat(deadlines.runOnce()).as("nothing is due and the attention row is never picked").isZero();
  }
}
