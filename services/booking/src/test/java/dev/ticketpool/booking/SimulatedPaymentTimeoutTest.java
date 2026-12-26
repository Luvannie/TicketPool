package dev.ticketpool.booking;

import static dev.ticketpool.booking.PeerSimulator.payment;
import static dev.ticketpool.booking.PeerSimulator.seat;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * SIMULATED: payment không bao giờ trả lời ChargePayment (kịch bản của test, không phải hành vi đã đo của payment thật). Chứng minh phần
 * của BOOKING: job hạn đưa PAYMENT_PENDING sang REFUNDING(FAILED, PAYMENT_TIMEOUT) với ReleaseSeats và RefundPayment(PAYMENT_TIMEOUT), một
 * PaymentRefunded sang FAILED, và một PaymentSucceeded đến muộn bị hoàn tiền (LATE_PAYMENT) mà booking vẫn FAILED.
 */
@DisplayName("SIMULATED: a payment that never answers")
class SimulatedPaymentTimeoutTest extends SimulatedPeerTestBase {

  @Test
  @DisplayName("SIMULATED: the deadline starts the refund, the refund ends FAILED, and a late payment is refunded again")
  void thePaymentTimeoutRefundsAndALatePaymentIsRefundedToo() throws Exception {
    peers.on("HoldSeats", c -> seat("SeatsHeld", HELD))
        .on("ReleaseSeats", c -> seat("SeatsReleased", ""));

    UUID id = book("key-payment-timeout");

    awaitState(id, "PAYMENT_PENDING");
    peers.awaitCommands(id, "ChargePayment", 1);
    assertThat(jdbc.queryForObject("select deadline_at > now() from booking where id = ?", Boolean.class, id))
        .as("the payment window is open and nobody answered").isTrue();

    forceDue(id);
    assertThat(deadlines.runOnce()).isEqualTo(1);

    assertThat(jdbc.queryForMap("select state, outcome, failure_code from booking where id = ?", id))
        .as("the peer has no script for RefundPayment, so nothing can move the booking on yet")
        .containsEntry("state", "REFUNDING").containsEntry("outcome", "FAILED").containsEntry("failure_code", "PAYMENT_TIMEOUT");
    peers.awaitCommands(id, "RefundPayment", 1);
    assertThat(peers.commands(id, "RefundPayment")).singleElement()
        .satisfies(c -> assertThat(c.payload().get("reason").asString()).isEqualTo("PAYMENT_TIMEOUT"));

    peers.send(id, payment("PaymentRefunded", ""));

    awaitState(id, "FAILED");
    assertThat(sent(id)).containsExactly("seat-inventory.commands/HoldSeats", "payment.commands/ChargePayment", "seat-inventory.commands/ReleaseSeats",
        "payment.commands/RefundPayment", "booking.events/BookingFailed");
    assertThat(jdbc.queryForMap("select state, outcome, failure_code from booking where id = ?", id))
        .containsEntry("state", "FAILED").containsEntry("outcome", null).containsEntry("failure_code", "PAYMENT_TIMEOUT");
    assertThat(eventTypesOnTheBroker(id, 1)).containsExactly("BookingFailed");

    peers.send(id, payment("PaymentSucceeded", "\"paymentRef\":\"pay_0123456789ab\""));

    peers.awaitCommands(id, "RefundPayment", 2);
    assertThat(peers.commands(id, "RefundPayment").stream().map(c -> c.payload().get("reason").asString()).toList())
        .containsExactly("PAYMENT_TIMEOUT", "LATE_PAYMENT");
    assertThat(sent(id).subList(5, sent(id).size())).as("the late payment adds exactly one refund and nothing else")
        .isEqualTo(List.of("payment.commands/RefundPayment"));
    assertThat(jdbc.queryForMap("select state, failure_code from booking where id = ?", id))
        .containsEntry("state", "FAILED").containsEntry("failure_code", "PAYMENT_TIMEOUT");
    assertThat(eventTypesOnTheBroker(id, 1)).as("no second BookingFailed").containsExactly("BookingFailed");
  }
}
