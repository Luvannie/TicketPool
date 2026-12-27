package dev.ticketpool.booking;

import static dev.ticketpool.booking.PeerSimulator.payment;
import static dev.ticketpool.booking.PeerSimulator.seat;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * SIMULATED: seat-inventory và payment là PeerSimulator. Test này chứng minh đường đi của BOOKING (POST, SeatsHeld, PaymentSucceeded,
 * SeatsConfirmFailed(HOLD_EXPIRED), RefundPayment(EXPIRED_HOLD), PaymentRefunded, EXPIRED); nó KHÔNG chứng minh seat-inventory thật trả
 * HOLD_EXPIRED hay payment thật hoàn tiền như vậy (Pact ở Task 7a và 7b, script verify ở Task 9).
 */
@DisplayName("SIMULATED: a hold that expired before ConfirmSeats")
class SimulatedExpiredHoldRefundTest extends SimulatedPeerTestBase {

  @Test
  @DisplayName("SIMULATED: the refund runs and the booking ends EXPIRED with exactly one BookingExpired")
  void theRefundFollowsAHoldThatExpiredBeforeConfirmSeats() throws Exception {
    peers.on("HoldSeats", c -> seat("SeatsHeld", HELD))
        .on("ChargePayment", c -> payment("PaymentSucceeded", "\"paymentRef\":\"pay_0123456789ab\""))
        .on("ConfirmSeats", c -> seat("SeatsConfirmFailed", "\"code\":\"HOLD_EXPIRED\",\"message\":\"simulated\""))
        .on("RefundPayment", c -> payment("PaymentRefunded", ""));

    UUID id = book("key-expired-hold");

    awaitState(id, "EXPIRED");
    assertThat(sent(id)).as("the commands booking wrote, in the order it wrote them").containsExactly(
        "seat-inventory.commands/HoldSeats", "payment.commands/ChargePayment", "seat-inventory.commands/ConfirmSeats",
        "payment.commands/RefundPayment", "booking.events/BookingExpired");
    assertThat(peers.commands(id, "RefundPayment")).singleElement().satisfies(c -> {
      assertThat(c.topic()).isEqualTo("payment.commands");
      assertThat(c.payload().get("reason").asString()).isEqualTo("EXPIRED_HOLD");
    });
    assertThat(jdbc.queryForObject("select outcome is null and deadline_at is null and not attention from booking where id = ?", Boolean.class, id))
        .as("a terminal row has no outcome, no deadline and no attention").isTrue();
    assertThat(eventTypesOnTheBroker(id, 1)).as("booking.events on the broker").containsExactly("BookingExpired");
  }
}
