package dev.ticketpool.payment;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ticketpool.payment.app.ChargeRequest;
import dev.ticketpool.payment.app.PaymentFailure;
import dev.ticketpool.payment.app.PaymentOutcome;
import dev.ticketpool.payment.app.PaymentOutcome.Failed;
import dev.ticketpool.payment.app.PaymentOutcome.Refunded;
import dev.ticketpool.payment.app.PaymentOutcome.Succeeded;
import dev.ticketpool.payment.app.PaymentService;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Postgres thật, hai luồng thật, không @Transactional. Mỗi vòng dùng một bookingId mới. */
class PaymentConcurrencyTest extends PaymentIntegrationTest {

  private static final int ROUNDS = 25;

  @Autowired PaymentService service;

  private static PaymentOutcome[] race(ExecutorService pool, Callable<PaymentOutcome> a, Callable<PaymentOutcome> b) throws Exception {
    CyclicBarrier start = new CyclicBarrier(2);
    Future<PaymentOutcome> first = pool.submit(() -> {
      start.await();
      return a.call();
    });
    Future<PaymentOutcome> second = pool.submit(() -> {
      start.await();
      return b.call();
    });
    return new PaymentOutcome[] {first.get(30, TimeUnit.SECONDS), second.get(30, TimeUnit.SECONDS)};
  }

  @Test
  void twoSimultaneousChargesForOneBookingProduceOneRowAndOneTerminalOutcome() throws Exception {
    ExecutorService pool = Executors.newFixedThreadPool(2);
    try {
      for (int round = 0; round < ROUNDS; round++) {
        UUID id = UUID.randomUUID();
        Callable<PaymentOutcome> charge = () -> service.charge(new ChargeRequest(id, 2500L, "USD", "test_ok", null));

        PaymentOutcome[] outcomes = race(pool, charge, charge);

        assertThat(outcomes[0]).isInstanceOf(Succeeded.class).isEqualTo(outcomes[1]);
        assertThat(jdbc.queryForObject("select count(*) from payment where booking_id = ?::uuid", Integer.class, id)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select payment_ref from payment where booking_id = ?::uuid", String.class, id))
            .isEqualTo(((Succeeded) outcomes[0]).paymentRef());
      }
    } finally {
      pool.shutdownNow();
    }
  }

  @Test
  void aChargeRacingARefundEndsInOneConsistentState() throws Exception {
    ExecutorService pool = Executors.newFixedThreadPool(2);
    try {
      for (int round = 0; round < ROUNDS; round++) {
        UUID id = UUID.randomUUID();

        PaymentOutcome[] outcomes = race(pool,
            () -> service.charge(new ChargeRequest(id, 2500L, "USD", "test_ok", null)),
            () -> service.refund(id, "CANCELLED"));

        String status = jdbc.queryForObject("select status from payment where booking_id = ?::uuid", String.class, id);
        Refunded refund = (Refunded) outcomes[1];
        if (outcomes[0] instanceof Succeeded charged) {
          assertThat(status).as("the charge won, then the refund returned the money").isEqualTo("REFUNDED");
          assertThat(refund.paymentRef()).isEqualTo(charged.paymentRef());
        } else {
          assertThat(outcomes[0]).isEqualTo(new Failed(id, PaymentFailure.PAYMENT_VOIDED));
          assertThat(status).as("the refund won, the charge found the tombstone").isEqualTo("VOIDED");
          assertThat(refund.paymentRef()).isNull();
        }
      }
    } finally {
      pool.shutdownNow();
    }
  }
}
