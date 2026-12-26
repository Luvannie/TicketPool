package dev.ticketpool.payment;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ticketpool.payment.app.PaymentFailure;
import dev.ticketpool.payment.app.PaymentOutcome;
import dev.ticketpool.payment.app.PaymentOutcome.Failed;
import dev.ticketpool.payment.app.PaymentOutcome.Pending;
import dev.ticketpool.payment.app.PaymentOutcome.RefundFailed;
import dev.ticketpool.payment.app.PaymentOutcome.Refunded;
import dev.ticketpool.payment.app.PaymentOutcome.Succeeded;
import dev.ticketpool.payment.app.PaymentReplyPublisher;
import dev.ticketpool.payment.messaging.PaymentMessages;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class ReplyPublisherTest extends PaymentIntegrationTest {

  @Autowired PaymentReplyPublisher replies;
  @Autowired PlatformTransactionManager tm;

  private void publish(PaymentOutcome outcome, String traceId) {
    new TransactionTemplate(tm).executeWithoutResult(status -> replies.publish(outcome, traceId));
  }

  private Map<String, Object> only() {
    return jdbc.queryForMap("select type, message_key, topic, envelope->>'traceId' as trace_id, envelope->'payload'->>'code' as code, "
        + "envelope->'payload'->>'paymentRef' as ref from outbox");
  }

  @Test
  void everyOutcomeBecomesItsReplyTypeWithTheBookingIdAsKey() {
    UUID id = UUID.randomUUID();
    record Row(PaymentOutcome outcome, String type, String code, String ref) {}
    List<Row> rows = List.of(
        new Row(new Succeeded(id, "pay_0123456789ab"), "PaymentSucceeded", null, "pay_0123456789ab"),
        new Row(new Failed(id, PaymentFailure.CARD_DECLINED), "PaymentFailed", "CARD_DECLINED", null),
        new Row(new Refunded(id, "pay_0123456789ab"), "PaymentRefunded", null, "pay_0123456789ab"),
        new Row(new Refunded(id, null), "PaymentRefunded", null, null),
        new Row(new RefundFailed(id, PaymentFailure.REFUND_REJECTED), "RefundFailed", "REFUND_REJECTED", null));
    for (Row row : rows) {
      jdbc.execute("truncate table outbox");

      publish(row.outcome(), "trace-9");

      Map<String, Object> written = only();
      assertThat(written).containsEntry("type", row.type()).containsEntry("message_key", id.toString())
          .containsEntry("topic", "payment.replies").containsEntry("trace_id", "trace-9")
          .containsEntry("code", row.code()).containsEntry("ref", row.ref());
    }
  }

  @Test
  void aPendingOutcomeWritesNothing() {
    publish(new Pending(UUID.randomUUID()), "trace-9");

    assertThat(jdbc.queryForObject("select count(*) from outbox", Integer.class)).isZero();
  }

  @Test
  void aHugeOrNulTraceIdIsBoundedBeforeItReachesTheOutbox() {
    publish(new Succeeded(UUID.randomUUID(), "pay_0123456789ab"), "t\u0000" + "x".repeat(1_000_000));

    assertThat((String) only().get("trace_id")).hasSize(100).doesNotContain("\u0000");
  }

  @Test
  void aTraceIdCutThroughASurrogatePairIsRepliedWithNeitherHalfOfIt() {
    publish(new Succeeded(UUID.randomUUID(), "pay_0123456789ab"), "a".repeat(99) + "\uD83D\uDE00" + "zz");

    assertThat((String) only().get("trace_id")).isEqualTo("a".repeat(99));
  }

  @Test
  void aReplyMessageCutThroughASurrogatePairKeepsNeitherHalfOfIt() {
    PaymentMessages.Failure failure = PaymentMessages.failure(UUID.randomUUID(), "CODE", "x".repeat(199) + "\uD83D\uDE00" + "yy");

    assertThat(failure.message()).isEqualTo("x".repeat(199));
  }

  @Test
  void aReplyMessageIsCutToTwoHundredCharacters() {
    UUID id = UUID.randomUUID();

    PaymentMessages.Failure failure = PaymentMessages.failure(id, "CODE", "x".repeat(5_000));

    assertThat(failure.message()).hasSize(200);
    assertThat(PaymentMessages.failure(id, PaymentFailure.CARD_DECLINED).message()).isEqualTo("The card was declined");
  }
}
