package dev.ticketpool.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import dev.ticketpool.messaging.KafkaTestSupport;
import dev.ticketpool.payment.app.PaymentReplyPublisher;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.apache.kafka.clients.admin.TopicDescription;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Kafka thật, Postgres thật. Payload dựng bằng JSON thô để đổi tên trường làm test đỏ (ADR 0006 mục 10). */
class PaymentCommandKafkaTest extends PaymentIntegrationTest {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  @MockitoSpyBean PaymentReplyPublisher publisher;

  @AfterEach
  void resetSpy() {
    reset(publisher);
  }

  private static String envelope(UUID messageId, String type, UUID bookingId, String payload) {
    return """
        {"messageId":"%s","type":"%s","key":"%s","occurredAt":"2026-12-22T10:00:00Z","traceId":"trace-1","payload":%s}
        """.formatted(messageId, type, bookingId, payload);
  }

  private static String chargePayload(UUID bookingId, String amountJson, String currency, String token) {
    String tokenPart = token == null ? "" : ",\"paymentToken\":\"" + token + "\"";
    return "{\"bookingId\":\"" + bookingId + "\",\"amountMinor\":" + amountJson + ",\"currency\":\"" + currency + "\"" + tokenPart + "}";
  }

  private static String refundPayload(UUID bookingId) {
    return refundPayload(bookingId, "\"CANCELLED\"");
  }

  private static String refundPayload(UUID bookingId, String reasonJson) {
    return "{\"bookingId\":\"" + bookingId + "\",\"reason\":" + reasonJson + "}";
  }

  private static void sendWithTrace(UUID bookingId, String type, String traceJson, String payload) {
    KafkaTestSupport.send("payment.commands", bookingId.toString(), """
        {"messageId":"%s","type":"%s","key":"%s","occurredAt":"2026-12-22T10:00:00Z","traceId":%s,"payload":%s}
        """.formatted(UUID.randomUUID(), type, bookingId, traceJson, payload));
  }

  private static void send(UUID bookingId, String type, String payload) {
    KafkaTestSupport.send("payment.commands", bookingId.toString(), envelope(UUID.randomUUID(), type, bookingId, payload));
  }

  private static JsonNode parse(ConsumerRecord<String, String> record) {
    return JSON.readTree(record.value());
  }

  private static List<String> types(List<ConsumerRecord<String, String>> records) {
    return records.stream().map(r -> parse(r).get("type").asString()).toList();
  }

  private static String codeOf(ConsumerRecord<String, String> record) {
    return parse(record).get("payload").get("code").asString();
  }

  private List<ConsumerRecord<String, String>> replies(UUID bookingId, int atLeast) {
    return KafkaTestSupport.consumeKey("payment.replies", bookingId.toString(), atLeast, Duration.ofSeconds(1));
  }

  private static List<ConsumerRecord<String, String>> deadLetters(UUID bookingId, Duration quiet) {
    return KafkaTestSupport.consumeKey("payment.commands.DLT", bookingId.toString(), 0, quiet);
  }

  private void awaitInboxRows(int expected) {
    await().atMost(Duration.ofSeconds(10)).until(() -> jdbc.queryForObject("select count(*) from processed_messages", Integer.class) == expected);
  }

  @Test
  void aChargeCommandYieldsOnePaymentSucceededReplyThatKeepsTheTraceId() {
    UUID booking = UUID.randomUUID();

    send(booking, "ChargePayment", chargePayload(booking, "2500", "USD", "test_ok"));

    List<ConsumerRecord<String, String>> reply = replies(booking, 1);
    assertThat(reply).hasSize(1);
    JsonNode env = parse(reply.get(0));
    assertThat(env.get("type").asString()).isEqualTo("PaymentSucceeded");
    assertThat(env.get("traceId").asString()).isEqualTo("trace-1");
    assertThat(env.get("payload").get("bookingId").asString()).isEqualTo(booking.toString());
    assertThat(env.get("payload").get("paymentRef").asString()).matches("pay_[0-9a-f]{12}");
  }

  @Test
  void theLifecycleOfOneBookingChargeRefundRefundAgainThenALateCharge() {
    UUID booking = UUID.randomUUID();

    send(booking, "ChargePayment", chargePayload(booking, "2500", "USD", "test_ok"));
    send(booking, "RefundPayment", refundPayload(booking));
    send(booking, "RefundPayment", refundPayload(booking));
    send(booking, "ChargePayment", chargePayload(booking, "2500", "USD", "test_ok"));

    List<ConsumerRecord<String, String>> all = replies(booking, 4);
    assertThat(types(all)).containsExactly("PaymentSucceeded", "PaymentRefunded", "PaymentRefunded", "PaymentFailed");
    String ref = parse(all.get(0)).get("payload").get("paymentRef").asString();
    assertThat(parse(all.get(1)).get("payload").get("paymentRef").asString()).isEqualTo(ref);
    assertThat(parse(all.get(2)).get("payload").get("paymentRef").asString()).isEqualTo(ref);
    assertThat(codeOf(all.get(3))).isEqualTo("PAYMENT_VOIDED");
  }

  @Test
  void aRefundBeforeAnyChargeRepliesRefundedAndTheChargeThatFollowsIsVoided() {
    UUID booking = UUID.randomUUID();

    send(booking, "RefundPayment", refundPayload(booking));
    send(booking, "ChargePayment", chargePayload(booking, "2500", "USD", "test_ok"));

    List<ConsumerRecord<String, String>> all = replies(booking, 2);
    assertThat(types(all)).containsExactly("PaymentRefunded", "PaymentFailed");
    assertThat(codeOf(all.get(1))).isEqualTo("PAYMENT_VOIDED");
    assertThat(jdbc.queryForObject("select status from payment where booking_id = ?::uuid", String.class, booking)).isEqualTo("VOIDED");
  }

  @Test
  void aRejectedRefundIsARefundFailedReplyAndTheMoneyStaysCharged() {
    UUID booking = UUID.randomUUID();

    send(booking, "ChargePayment", chargePayload(booking, "2500", "USD", "test_refund_fails"));
    send(booking, "RefundPayment", refundPayload(booking));

    List<ConsumerRecord<String, String>> all = replies(booking, 2);
    assertThat(types(all)).containsExactly("PaymentSucceeded", "RefundFailed");
    assertThat(codeOf(all.get(1))).isEqualTo("REFUND_REJECTED");
    assertThat(jdbc.queryForObject("select status from payment where booking_id = ?::uuid", String.class, booking)).isEqualTo("CHARGED");
  }

  @Test
  void theSameMessageDeliveredTwiceProducesOneReply() {
    UUID booking = UUID.randomUUID();
    String cmd = envelope(UUID.randomUUID(), "ChargePayment", booking, chargePayload(booking, "2500", "USD", "test_ok"));

    KafkaTestSupport.send("payment.commands", booking.toString(), cmd);
    KafkaTestSupport.send("payment.commands", booking.toString(), cmd);

    assertThat(replies(booking, 1)).hasSize(1);
    awaitInboxRows(1);
  }

  /** Quy tắc nghiệp vụ (ADR 0006 mục 7): lỗi nghiệp vụ là trả lời, không bao giờ sang DLT. Quiet 6 s dài hơn toàn bộ backoff (2 x 1 s). */
  @Test
  void everyBusinessFailureIsOneReplyAndNeverReachesTheDeadLetterTopic() {
    UUID declined = UUID.randomUUID();
    UUID unknown = UUID.randomUUID();
    UUID invalid = UUID.randomUUID();
    UUID nulToken = UUID.randomUUID();
    UUID voided = UUID.randomUUID();
    UUID reused = UUID.randomUUID();
    send(declined, "ChargePayment", chargePayload(declined, "2500", "USD", "test_declined"));
    send(unknown, "ChargePayment", chargePayload(unknown, "2500", "USD", "tok_made_up"));
    send(invalid, "ChargePayment", chargePayload(invalid, "-123456789", "usd", "test_ok"));
    send(nulToken, "ChargePayment", chargePayload(nulToken, "2500", "USD", "tok\\u0000x"));
    send(voided, "RefundPayment", refundPayload(voided));
    send(voided, "ChargePayment", chargePayload(voided, "2500", "USD", "test_ok"));
    send(reused, "ChargePayment", chargePayload(reused, "2500", "USD", "test_ok"));
    send(reused, "ChargePayment", chargePayload(reused, "2600", "USD", "test_ok"));

    assertThat(codeOf(replies(declined, 1).get(0))).isEqualTo("CARD_DECLINED");
    assertThat(codeOf(replies(unknown, 1).get(0))).isEqualTo("INVALID_PAYMENT_TOKEN");
    assertThat(codeOf(replies(invalid, 1).get(0))).isEqualTo("INVALID_PAYMENT_REQUEST");
    assertThat(replies(invalid, 1).get(0).value()).doesNotContain("123456789").doesNotContain("usd");
    assertThat(codeOf(replies(nulToken, 1).get(0))).isEqualTo("INVALID_PAYMENT_REQUEST");
    assertThat(types(replies(voided, 2))).containsExactly("PaymentRefunded", "PaymentFailed");
    List<ConsumerRecord<String, String>> reusedReplies = replies(reused, 2);
    assertThat(types(reusedReplies)).containsExactly("PaymentSucceeded", "PaymentFailed");
    assertThat(codeOf(reusedReplies.get(1))).isEqualTo("PAYMENT_ID_REUSED");

    for (UUID booking : List.of(declined, unknown, invalid, nulToken, voided, reused)) {
      assertThat(deadLetters(booking, Duration.ofSeconds(6))).as("DLT records for booking %s", booking).isEmpty();
    }
    assertThat(jdbc.queryForObject("select count(*) from processed_messages", Integer.class)).isEqualTo(8);
  }

  /** Một paymentToken ~1 MB (lệnh vẫn lọt broker) không được phản chiếu vào trả lời: dòng outbox không gửi được sẽ chặn relay mãi mãi (ADR 0006 mục 6). */
  @Test
  void anOversizedTokenYieldsOneSmallReplyThatIsSentAndDoesNotBlockTheOutbox() {
    UUID huge = UUID.randomUUID();
    send(huge, "ChargePayment", chargePayload(huge, "2500", "USD", "x".repeat(1_048_000)));

    List<ConsumerRecord<String, String>> hugeReply = replies(huge, 1);
    assertThat(types(hugeReply)).containsExactly("PaymentFailed");
    assertThat(codeOf(hugeReply.get(0))).isEqualTo("INVALID_PAYMENT_REQUEST");
    assertThat(hugeReply.get(0).value().length()).isLessThan(2_000);

    UUID next = UUID.randomUUID();
    send(next, "ChargePayment", chargePayload(next, "2500", "USD", "test_ok"));
    assertThat(types(replies(next, 1))).containsExactly("PaymentSucceeded");
    await().atMost(Duration.ofSeconds(10)).until(() ->
        jdbc.queryForObject("select count(*) from outbox where sent_at is null", Integer.class) == 0);
    assertThat(jdbc.queryForObject("select count(*) from outbox", Integer.class)).isEqualTo(2);
  }

  @Test
  void commandsThatCannotBeUnderstoodGoStraightToTheDeadLetterTopicWithNoReplyAndDoNotBlockTheNextOne() {
    UUID notJson = UUID.randomUUID();
    UUID noBookingId = UUID.randomUUID();
    UUID noBookingIdAndWrongAmount = UUID.randomUUID();
    UUID unknownType = UUID.randomUUID();
    UUID good = UUID.randomUUID();

    KafkaTestSupport.send("payment.commands", notJson.toString(), "this is not json");
    KafkaTestSupport.send("payment.commands", noBookingId.toString(), envelope(UUID.randomUUID(), "ChargePayment", noBookingId,
        "{\"amountMinor\":2500,\"currency\":\"USD\"}"));
    KafkaTestSupport.send("payment.commands", noBookingIdAndWrongAmount.toString(), envelope(UUID.randomUUID(), "ChargePayment",
        noBookingIdAndWrongAmount, "{\"amountMinor\":\"abc\",\"currency\":\"USD\"}"));
    send(unknownType, "Bogus", "{\"bookingId\":\"" + unknownType + "\"}");
    send(good, "ChargePayment", chargePayload(good, "2500", "USD", "test_ok"));

    assertThat(types(replies(good, 1))).containsExactly("PaymentSucceeded");
    for (UUID bad : List.of(notJson, noBookingId, noBookingIdAndWrongAmount, unknownType)) {
      assertThat(KafkaTestSupport.consumeKey("payment.commands.DLT", bad.toString(), 1, Duration.ZERO)).as("DLT for %s", bad).hasSize(1);
      assertThat(replies(bad, 0)).as("reply for %s", bad).isEmpty();
    }
    assertThat(jdbc.queryForObject("select count(*) from processed_messages", Integer.class)).isEqualTo(1);
  }

  /** ADR 0008 mục 4: đầu vào sai là lỗi nghiệp vụ. Số tiền không phải số nguyên từng được ép thành số nguyên rồi tính tiền (10.5 thành 10, "100" thành 100, 1e3 thành 1000). */
  @Test
  void anAmountThatIsNotAnIntegerLiteralIsAnInvalidRequestReplyAndNeverACharge() {
    List<String> amounts = List.of("10.5", "100.99", "\"100\"", "1e3", "10.0", "\"abc\"", "true", "[1]", "1e19", "9223372036854775808");
    List<UUID> bookings = amounts.stream().map(a -> UUID.randomUUID()).toList();
    for (int i = 0; i < amounts.size(); i++) {
      send(bookings.get(i), "ChargePayment", chargePayload(bookings.get(i), amounts.get(i), "USD", "test_ok"));
    }

    for (int i = 0; i < amounts.size(); i++) {
      List<ConsumerRecord<String, String>> reply = replies(bookings.get(i), 1);
      assertThat(types(reply)).as("replies for amountMinor %s", amounts.get(i)).containsExactly("PaymentFailed");
      assertThat(codeOf(reply.get(0))).as("code for amountMinor %s", amounts.get(i)).isEqualTo("INVALID_PAYMENT_REQUEST");
      assertThat(parse(reply.get(0)).get("traceId").asString()).isEqualTo("trace-1");
    }
    for (UUID booking : bookings) {
      assertThat(deadLetters(booking, Duration.ofSeconds(1))).as("DLT records for booking %s", booking).isEmpty();
    }
    assertThat(jdbc.queryForObject("select count(*) from payment", Integer.class)).isZero();
    assertThat(jdbc.queryForObject("select count(*) from processed_messages", Integer.class)).isEqualTo(amounts.size());
  }

  @Test
  void aSecondChargeForTheSameBookingWithAFractionalOrTextAmountIsNotASuccess() {
    UUID booking = UUID.randomUUID();

    send(booking, "ChargePayment", chargePayload(booking, "2500", "USD", "test_ok"));
    send(booking, "ChargePayment", chargePayload(booking, "2500.99", "USD", "test_ok"));
    send(booking, "ChargePayment", chargePayload(booking, "\"2500\"", "USD", "test_ok"));
    send(booking, "ChargePayment", chargePayload(booking, "2501", "USD", "test_ok"));

    List<ConsumerRecord<String, String>> all = replies(booking, 4);
    assertThat(types(all)).containsExactly("PaymentSucceeded", "PaymentFailed", "PaymentFailed", "PaymentFailed");
    assertThat(all.stream().skip(1).map(PaymentCommandKafkaTest::codeOf).toList())
        .containsExactly("INVALID_PAYMENT_REQUEST", "INVALID_PAYMENT_REQUEST", "PAYMENT_ID_REUSED");
    assertThat(jdbc.queryForObject("select amount_minor from payment where booking_id = ?::uuid", Long.class, booking)).isEqualTo(2500L);
  }

  /** reason chỉ để log (ADR 0008 Errata 5): sai kiểu từng là thông điệp hỏng, lệnh hoàn tiền sang DLT không trả lời và tiền không bao giờ được hoàn. */
  @Test
  void aRefundWhoseReasonIsNotTextIsStillProcessedAndRepliedOnce() {
    List<String> reasons = List.of("{\"a\":1}", "[1,2]", "5", "true", "1.5", "null", "{\"deep\":{\"x\":[1,2,{\"y\":\"" + "z".repeat(5_000) + "\"}]}}");
    List<UUID> bookings = reasons.stream().map(r -> UUID.randomUUID()).toList();
    for (int i = 0; i < reasons.size(); i++) {
      send(bookings.get(i), "RefundPayment", refundPayload(bookings.get(i), reasons.get(i)));
    }

    for (int i = 0; i < reasons.size(); i++) {
      assertThat(types(replies(bookings.get(i), 1))).as("replies for reason %s", reasons.get(i).substring(0, Math.min(20, reasons.get(i).length())))
          .containsExactly("PaymentRefunded");
    }
    for (UUID booking : bookings) {
      assertThat(deadLetters(booking, Duration.ofSeconds(1))).as("DLT records for booking %s", booking).isEmpty();
      assertThat(jdbc.queryForObject("select status from payment where booking_id = ?::uuid", String.class, booking)).isEqualTo("VOIDED");
    }
    assertThat(jdbc.queryForObject("select count(*) from processed_messages", Integer.class)).isEqualTo(reasons.size());
  }

  /** traceId chỉ để đối chiếu log: object hoặc mảng từng làm hỏng MỌI lệnh. Trả lời mang dạng chuỗi bị cắt của nó. */
  @Test
  void aTraceIdThatIsNotTextIsStillProcessedAndTheReplyCarriesItsBoundedForm() {
    UUID charge = UUID.randomUUID();
    UUID refund = UUID.randomUUID();
    UUID number = UUID.randomUUID();

    sendWithTrace(charge, "ChargePayment", "{\"a\":1}", chargePayload(charge, "2500", "USD", "test_ok"));
    sendWithTrace(refund, "RefundPayment", "[1,2]", refundPayload(refund));
    sendWithTrace(number, "ChargePayment", "12345", chargePayload(number, "2500", "USD", "test_ok"));

    List<ConsumerRecord<String, String>> chargeReply = replies(charge, 1);
    assertThat(types(chargeReply)).containsExactly("PaymentSucceeded");
    assertThat(parse(chargeReply.get(0)).get("traceId").asString()).isEqualTo("{\"a\":1}");
    List<ConsumerRecord<String, String>> refundReply = replies(refund, 1);
    assertThat(types(refundReply)).containsExactly("PaymentRefunded");
    assertThat(parse(refundReply.get(0)).get("traceId").asString()).isEqualTo("[1,2]");
    assertThat(parse(replies(number, 1).get(0)).get("traceId").asString()).isEqualTo("12345");
    for (UUID booking : List.of(charge, refund, number)) {
      assertThat(deadLetters(booking, Duration.ofSeconds(1))).as("DLT records for booking %s", booking).isEmpty();
    }
    assertThat(jdbc.queryForObject("select trace_id from payment where booking_id = ?::uuid", String.class, charge)).isEqualTo("{\"a\":1}");
  }

  @Test
  void aTechnicalFailureIsRetriedAndRolledBackSoTheReplyAppearsOnce() {
    UUID booking = UUID.randomUUID();
    doThrow(new IllegalStateException("boom 1")).doThrow(new IllegalStateException("boom 2")).doCallRealMethod()
        .when(publisher).publish(any(), any());

    send(booking, "ChargePayment", chargePayload(booking, "2500", "USD", "test_ok"));

    assertThat(types(replies(booking, 1))).containsExactly("PaymentSucceeded");
    verify(publisher, times(3)).publish(any(), any());
    assertThat(jdbc.queryForObject("select count(*) from processed_messages", Integer.class)).isEqualTo(1);
    assertThat(jdbc.queryForObject("select count(*) from payment where booking_id = ?::uuid", Integer.class, booking)).isEqualTo(1);
  }

  @Test
  void aTechnicalFailureThatNeverClearsEndsInTheDeadLetterTopicWithNoSideEffects() {
    UUID booking = UUID.randomUUID();
    doThrow(new IllegalStateException("always")).when(publisher).publish(any(), any());

    send(booking, "ChargePayment", chargePayload(booking, "2500", "USD", "test_ok"));

    assertThat(KafkaTestSupport.consumeKey("payment.commands.DLT", booking.toString(), 1, Duration.ZERO)).hasSize(1);
    assertThat(jdbc.queryForObject("select count(*) from payment", Integer.class)).isZero();
    assertThat(jdbc.queryForObject("select count(*) from processed_messages", Integer.class)).isZero();
    assertThat(jdbc.queryForObject("select count(*) from outbox", Integer.class)).isZero();
    verify(publisher, times(3)).publish(any(), any());
  }

  @Test
  void topicsAreDeclaredWithReplicationFactorOneAndNothingAutoCreates() throws Exception {
    try (var admin = KafkaTestSupport.admin()) {
      var described = admin.describeTopics(List.of("payment.commands", "payment.replies", "payment.commands.DLT")).allTopicNames().get();
      for (TopicDescription d : described.values()) {
        assertThat(d.partitions().get(0).replicas()).as(d.name()).hasSize(1);
      }
      assertThat(described.get("payment.commands").partitions()).hasSize(3);
      assertThat(described.get("payment.replies").partitions()).hasSize(3);
      assertThat(described.get("payment.commands.DLT").partitions()).hasSize(1);
    }
  }
}
