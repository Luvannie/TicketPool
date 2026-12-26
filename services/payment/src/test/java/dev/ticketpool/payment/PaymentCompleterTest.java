package dev.ticketpool.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import dev.ticketpool.payment.app.ChargeRequest;
import dev.ticketpool.payment.app.PaymentCompleter;
import dev.ticketpool.payment.app.PaymentOutcome;
import dev.ticketpool.payment.app.PaymentOutcome.Pending;
import dev.ticketpool.payment.app.PaymentService;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Scheduler tắt trong bộ test này; test gọi completeDue() tay. test_slow dùng độ trễ PT1S của PaymentIntegrationTest. */
class PaymentCompleterTest extends PaymentIntegrationTest {

  @Autowired PaymentService service;
  @Autowired PaymentCompleter completer;

  private UUID slowCharge() {
    UUID id = UUID.randomUUID();
    PaymentOutcome outcome = service.charge(new ChargeRequest(id, 2500L, "USD", "test_slow", "trace-slow"));
    assertThat(outcome).isEqualTo(new Pending(id));
    return id;
  }

  private String status(UUID id) {
    return jdbc.queryForObject("select status from payment where booking_id = ?::uuid", String.class, id);
  }

  private boolean due(UUID id) {
    return Boolean.TRUE.equals(jdbc.queryForObject("select complete_at <= now() from payment where booking_id = ?::uuid", Boolean.class, id));
  }

  private List<String> replyTypes() {
    return jdbc.queryForList("select type from outbox where topic = 'payment.replies' order by id", String.class);
  }

  @Test
  void aSlowChargeCompletesOnlyAfterItsLatencyAndRepliesOnce() {
    UUID id = slowCharge();

    assertThat(completer.completeDue()).isZero();
    assertThat(status(id)).isEqualTo("PENDING");
    assertThat(replyTypes()).isEmpty();

    await().atMost(Duration.ofSeconds(10)).pollInterval(Duration.ofMillis(100)).until(() -> completer.completeDue() == 1);

    String paymentRef = jdbc.queryForObject("select payment_ref from payment where booking_id = ?::uuid", String.class, id);
    assertThat(status(id)).isEqualTo("CHARGED");
    assertThat(replyTypes()).containsExactly("PaymentSucceeded");
    assertThat(jdbc.queryForObject("select envelope->'payload'->>'paymentRef' from outbox where topic = 'payment.replies'", String.class))
        .isEqualTo(paymentRef);
    assertThat(jdbc.queryForObject("select envelope->>'traceId' from outbox where topic = 'payment.replies'", String.class))
        .as("the asynchronous reply keeps the traceId of the command").isEqualTo("trace-slow");
    assertThat(completer.completeDue()).isZero();
    assertThat(replyTypes()).hasSize(1);
  }

  @Test
  void aRefundWhilePendingVoidsTheRowAndTheCompleterNeverChargesIt() {
    UUID id = slowCharge();
    assertThat(service.refund(id, "CANCELLED")).isInstanceOf(PaymentOutcome.Refunded.class);
    await().atMost(Duration.ofSeconds(10)).pollInterval(Duration.ofMillis(100)).until(() -> due(id));

    assertThat(completer.completeDue()).isZero();

    assertThat(status(id)).isEqualTo("VOIDED");
    assertThat(jdbc.queryForObject("select payment_ref from payment where booking_id = ?::uuid", String.class, id)).isNull();
    assertThat(replyTypes()).isEmpty();
  }
}
