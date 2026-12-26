package dev.ticketpool.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

import dev.ticketpool.messaging.Envelope;
import dev.ticketpool.messaging.EnvelopeCodec;
import dev.ticketpool.messaging.MalformedMessageException;
import dev.ticketpool.payment.app.PaymentCompleter;
import dev.ticketpool.payment.app.PaymentReplyPublisher;
import dev.ticketpool.payment.messaging.PaymentCommandHandler;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

class PaymentCommandHandlerTest extends PaymentIntegrationTest {

  @Autowired PaymentCommandHandler handler;
  @Autowired EnvelopeCodec codec;
  @Autowired PaymentCompleter completer;
  @MockitoSpyBean PaymentReplyPublisher replies;

  private Envelope command(UUID messageId, String type, UUID bookingId, Map<String, Object> payload) {
    return new Envelope(messageId, type, bookingId.toString(), Instant.now(), "trace-1", codec.toTree(payload));
  }

  private Envelope charge(UUID messageId, UUID bookingId, Object amount, String currency, String token) {
    Map<String, Object> payload = new HashMap<>(Map.of("bookingId", bookingId, "currency", currency));
    payload.put("amountMinor", amount);
    if (token != null) {
      payload.put("paymentToken", token);
    }
    return command(messageId, "ChargePayment", bookingId, payload);
  }

  private List<String> replyTypes(UUID bookingId) {
    return jdbc.queryForList("select type from outbox where topic = 'payment.replies' and message_key = ? order by id",
        String.class, bookingId.toString());
  }

  private String replyField(UUID bookingId, String field) {
    return jdbc.queryForObject("select envelope->'payload'->>? from outbox where topic = 'payment.replies' and message_key = ? "
        + "order by id desc limit 1", String.class, field, bookingId.toString());
  }

  private int inboxRows() {
    return jdbc.queryForObject("select count(*) from processed_messages", Integer.class);
  }

  @Test
  void aChargeYieldsOneSucceededReplyThatKeepsTheTraceId() {
    UUID booking = UUID.randomUUID();

    handler.handle(charge(UUID.randomUUID(), booking, 2500, "USD", "test_ok"));

    assertThat(replyTypes(booking)).containsExactly("PaymentSucceeded");
    assertThat(replyField(booking, "paymentRef")).matches("pay_[0-9a-f]{12}");
    assertThat(jdbc.queryForObject("select envelope->>'traceId' from outbox", String.class)).isEqualTo("trace-1");
    assertThat(inboxRows()).isEqualTo(1);
  }

  @Test
  void aBusinessFailureCommitsTheFailureReplyAndTheInboxRow() {
    UUID booking = UUID.randomUUID();

    handler.handle(charge(UUID.randomUUID(), booking, 2500, "USD", "test_declined"));

    assertThat(replyTypes(booking)).containsExactly("PaymentFailed");
    assertThat(replyField(booking, "code")).isEqualTo("CARD_DECLINED");
    assertThat(inboxRows()).isEqualTo(1);
    assertThat(jdbc.queryForObject("select status from payment where booking_id = ?::uuid", String.class, booking)).isEqualTo("DECLINED");
  }

  @Test
  void redeliveringTheSameMessageYieldsNoSecondReply() {
    UUID booking = UUID.randomUUID();
    Envelope cmd = charge(UUID.randomUUID(), booking, 2500, "USD", "test_ok");

    handler.handle(cmd);
    handler.handle(cmd);

    assertThat(replyTypes(booking)).hasSize(1);
    assertThat(inboxRows()).isEqualTo(1);
  }

  @Test
  void aChargePayloadThatDoesNotFitItsSchemaButNamesTheBookingIsAnInvalidRequestReply() {
    UUID booking = UUID.randomUUID();
    Map<String, Object> objectToken = new HashMap<>(Map.of("bookingId", booking, "amountMinor", 2500, "currency", "USD"));
    objectToken.put("paymentToken", Map.of("a", 1));
    Envelope fractional = charge(UUID.randomUUID(), booking, 10.5, "USD", "test_ok");
    Envelope text = charge(UUID.randomUUID(), booking, "100", "USD", "test_ok");
    Envelope badToken = command(UUID.randomUUID(), "ChargePayment", booking, objectToken);

    for (Envelope bad : List.of(fractional, text, badToken)) {
      handler.handle(bad);
    }

    assertThat(replyTypes(booking)).containsExactly("PaymentFailed", "PaymentFailed", "PaymentFailed");
    assertThat(replyField(booking, "code")).isEqualTo("INVALID_PAYMENT_REQUEST");
    assertThat(jdbc.queryForObject("select count(*) from payment", Integer.class)).isZero();
    assertThat(inboxRows()).isEqualTo(3);
  }

  @Test
  void aSlowChargeRepliesNothingUntilTheCompleterRuns() {
    UUID booking = UUID.randomUUID();

    handler.handle(charge(UUID.randomUUID(), booking, 2500, "USD", "test_slow"));

    assertThat(replyTypes(booking)).isEmpty();
    assertThat(inboxRows()).isEqualTo(1);
    await().atMost(Duration.ofSeconds(10)).pollInterval(Duration.ofMillis(100)).until(() -> completer.completeDue() == 1);
    assertThat(replyTypes(booking)).containsExactly("PaymentSucceeded");
  }

  @Test
  void aTechnicalFailureRollsBackTheInboxRowThePaymentRowAndTheReply() {
    UUID booking = UUID.randomUUID();
    doThrow(new IllegalStateException("boom")).when(replies).publish(any(), any());

    assertThatThrownBy(() -> handler.handle(charge(UUID.randomUUID(), booking, 2500, "USD", "test_ok")))
        .isInstanceOf(IllegalStateException.class);

    assertThat(inboxRows()).isZero();
    assertThat(jdbc.queryForObject("select count(*) from payment", Integer.class)).isZero();
    assertThat(jdbc.queryForObject("select count(*) from outbox", Integer.class)).isZero();
  }

  @Test
  void malformedCommandsAreRejectedWithoutATraceInTheInbox() {
    UUID booking = UUID.randomUUID();
    Envelope noBookingId = command(UUID.randomUUID(), "ChargePayment", booking, Map.of("amountMinor", 2500, "currency", "USD"));
    Envelope wrongKey = new Envelope(UUID.randomUUID(), "RefundPayment", UUID.randomUUID().toString(), Instant.now(), null,
        codec.toTree(Map.of("bookingId", booking)));
    Envelope unknownType = command(UUID.randomUUID(), "Bogus", booking, Map.of("bookingId", booking));

    for (Envelope bad : List.of(noBookingId, wrongKey, unknownType)) {
      assertThatThrownBy(() -> handler.handle(bad)).isInstanceOf(MalformedMessageException.class);
    }

    assertThat(inboxRows()).isZero();
    assertThat(replyTypes(booking)).isEmpty();
  }

  /** Giới hạn đã biết (ADR 0006 mục 6, ADR 0007), được ghi lại chứ không sửa: khóa inbox là (message_id, consumer). */
  @Test
  void reusingAMessageIdForAnotherBookingIsIgnoredWithoutAReply() {
    UUID messageId = UUID.randomUUID();
    UUID first = UUID.randomUUID();
    UUID second = UUID.randomUUID();

    handler.handle(charge(messageId, first, 2500, "USD", "test_ok"));
    handler.handle(charge(messageId, second, 2500, "USD", "test_ok"));

    assertThat(replyTypes(first)).containsExactly("PaymentSucceeded");
    assertThat(replyTypes(second)).isEmpty();
    assertThat(jdbc.queryForObject("select count(*) from payment where booking_id = ?::uuid", Integer.class, second)).isZero();
  }
}
