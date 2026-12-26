package dev.ticketpool.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ticketpool.booking.app.SagaInput;
import dev.ticketpool.booking.messaging.ReplyHandler;
import dev.ticketpool.messaging.Envelope;
import dev.ticketpool.messaging.EnvelopeCodec;
import dev.ticketpool.messaging.MalformedMessageException;
import java.time.Instant;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

/** ReplyHandler.toInput là hàm thuần (topic, envelope) sang SagaInput; Task 7a gọi lại đúng hàm này cho pact. Không Spring, không DB. */
class ReplyMappingTest {

  private static final String SEAT = "seat-inventory.replies";
  private static final String PAYMENT = "payment.replies";
  private static final EnvelopeCodec CODEC = new EnvelopeCodec();
  /** Dạng thoát JSON của ký tự NUL (sáu ký tự: dấu gạch chéo ngược, u, 0, 0, 0, 0). */
  private static final String JSON_NUL = "\\u0000";

  private static Envelope envelope(String type, String fields) {
    UUID booking = UUID.randomUUID();
    return CODEC.read("""
        {"messageId":"%s","type":"%s","key":"%s","occurredAt":"2026-12-22T10:00:00Z","traceId":"t","payload":{"bookingId":"%s"%s}}
        """.formatted(UUID.randomUUID(), type, booking, booking, fields.isEmpty() ? "" : "," + fields));
  }

  private static String codeField(String code) {
    return "\"code\":\"" + code + "\"";
  }

  /** Năm kiểu trả lời lỗi: topic, type và cách dựng SagaInput từ mã. */
  private record FailureType(String topic, String type, Function<String, SagaInput> input) {}

  private static final FailureType[] FAILURES = {
      new FailureType(SEAT, "SeatsHoldFailed", SagaInput.SeatsHoldFailed::new),
      new FailureType(SEAT, "SeatsConfirmFailed", SagaInput.SeatsConfirmFailed::new),
      new FailureType(SEAT, "SeatsReleaseFailed", SagaInput.SeatsReleaseFailed::new),
      new FailureType(PAYMENT, "PaymentFailed", SagaInput.PaymentFailed::new),
      new FailureType(PAYMENT, "RefundFailed", SagaInput.RefundFailed::new)};

  static Stream<Arguments> failureTypes() {
    return Stream.of(FAILURES).map(f -> Arguments.of(f.type(), f));
  }

  static Stream<Arguments> everyReply() {
    return Stream.of(
        Arguments.of(SEAT, "SeatsHeld", "\"expiresAt\":\"2026-12-27T10:00:00Z\"", new SagaInput.SeatsHeld(Instant.parse("2026-12-27T10:00:00Z"))),
        Arguments.of(SEAT, "SeatsHeld", "\"expiresAt\":\"2026-12-27T10:00:00.123456789Z\"", new SagaInput.SeatsHeld(Instant.parse("2026-12-27T10:00:00.123456789Z"))),
        Arguments.of(SEAT, "SeatsHoldFailed", codeField("SEAT_ALREADY_HELD"), new SagaInput.SeatsHoldFailed("SEAT_ALREADY_HELD")),
        Arguments.of(SEAT, "SeatsConfirmed", "", new SagaInput.SeatsConfirmed()),
        Arguments.of(SEAT, "SeatsConfirmFailed", codeField("HOLD_EXPIRED"), new SagaInput.SeatsConfirmFailed("HOLD_EXPIRED")),
        Arguments.of(SEAT, "SeatsReleased", "", new SagaInput.SeatsReleased()),
        Arguments.of(SEAT, "SeatsReleaseFailed", codeField("HOLD_ALREADY_CONFIRMED"), new SagaInput.SeatsReleaseFailed("HOLD_ALREADY_CONFIRMED")),
        Arguments.of(PAYMENT, "PaymentSucceeded", "\"paymentRef\":\"pay_0123456789ab\"", new SagaInput.PaymentSucceeded()),
        Arguments.of(PAYMENT, "PaymentFailed", codeField("CARD_DECLINED"), new SagaInput.PaymentFailed("CARD_DECLINED")),
        Arguments.of(PAYMENT, "PaymentRefunded", "\"paymentRef\":null", new SagaInput.PaymentRefunded()),
        Arguments.of(PAYMENT, "RefundFailed", codeField("REFUND_REJECTED"), new SagaInput.RefundFailed("REFUND_REJECTED")));
  }

  @ParameterizedTest
  @MethodSource("everyReply")
  void eachKnownTypeOnItsTopicMapsToItsSagaInputAndIgnoresFieldsItDoesNotRead(String topic, String type, String fields, SagaInput expected) {
    String unread = "\"message\":\"free text\",\"eventId\":\"" + UUID.randomUUID() + "\"";

    assertThat(ReplyHandler.toInput(topic, envelope(type, fields.isEmpty() ? unread : fields + "," + unread))).isEqualTo(expected);
  }

  @ParameterizedTest
  @ValueSource(strings = {"PaymentSucceeded", "PaymentFailed", "PaymentRefunded", "RefundFailed"})
  void aPaymentTypeOnTheSeatTopicIsMalformed(String type) {
    assertThatThrownBy(() -> ReplyHandler.toInput(SEAT, envelope(type, codeField("X")))).isInstanceOf(MalformedMessageException.class);
  }

  @ParameterizedTest
  @ValueSource(strings = {"SeatsHeld", "SeatsHoldFailed", "SeatsConfirmed", "SeatsConfirmFailed", "SeatsReleased", "SeatsReleaseFailed"})
  void aSeatTypeOnThePaymentTopicIsMalformed(String type) {
    assertThatThrownBy(() -> ReplyHandler.toInput(PAYMENT, envelope(type, codeField("X") + ",\"expiresAt\":\"2026-12-27T10:00:00Z\"")))
        .isInstanceOf(MalformedMessageException.class);
  }

  @ParameterizedTest
  @ValueSource(strings = {"Bogus", "seatsheld", "HoldSeats", "BookingConfirmed", " SeatsHeld"})
  void anUnknownTypeOnEitherTopicIsMalformedAndItsMessageDoesNotEchoIt(String type) {
    for (String topic : new String[] {SEAT, PAYMENT}) {
      assertThatThrownBy(() -> ReplyHandler.toInput(topic, envelope(type, "")))
          .isInstanceOf(MalformedMessageException.class).hasNoCause().message().doesNotContain(type.trim());
    }
  }

  @Test
  void aTopicThatIsNotAReplyTopicIsMalformed() {
    assertThatThrownBy(() -> ReplyHandler.toInput("seat-inventory.facts", envelope("SeatsHeld", "\"expiresAt\":\"2026-12-27T10:00:00Z\"")))
        .isInstanceOf(MalformedMessageException.class);
    assertThatThrownBy(() -> ReplyHandler.toInput("payment.commands", envelope("PaymentSucceeded", "")))
        .isInstanceOf(MalformedMessageException.class);
  }

  /** Thiếu, null, rỗng, chữ, số epoch (cả số lẫn chuỗi số), chỉ ngày, thiếu múi giờ, object, boolean: không dạng nào là một thời điểm ISO-8601. */
  @ParameterizedTest
  @ValueSource(strings = {
      "", "\"expiresAt\":null", "\"expiresAt\":\"\"", "\"expiresAt\":\"  \"", "\"expiresAt\":\"tomorrow\"", "\"expiresAt\":1735300000",
      "\"expiresAt\":\"1735300000\"", "\"expiresAt\":1735300000.5", "\"expiresAt\":\"2026-12-27\"", "\"expiresAt\":\"2026-12-27T10:00:00\"",
      "\"expiresAt\":{\"a\":1}", "\"expiresAt\":[\"2026-12-27T10:00:00Z\"]", "\"expiresAt\":true", "\"expires\":\"2026-12-27T10:00:00Z\""})
  void aSeatsHeldWithoutAnIsoInstantInExpiresAtIsMalformed(String fields) {
    assertThatThrownBy(() -> ReplyHandler.toInput(SEAT, envelope("SeatsHeld", fields))).isInstanceOf(MalformedMessageException.class);
  }

  @Test
  void theMessageOfARejectedExpiresAtDoesNotCarryTheTextThatWasSentAndHasNoCause() {
    assertThatThrownBy(() -> ReplyHandler.toInput(SEAT, envelope("SeatsHeld", "\"expiresAt\":\"SECRET-TEXT-IN-THE-TIME\"")))
        .isInstanceOf(MalformedMessageException.class).hasNoCause().message().doesNotContain("SECRET");
  }

  @ParameterizedTest
  @MethodSource("failureTypes")
  void aFailureReplyWithoutATextCodeIsMalformed(String type, FailureType f) {
    for (String fields : new String[] {"", "\"code\":null", "\"code\":\"\"", "\"code\":\"   \"", "\"code\":\"\\t\\n\"", "\"code\":{\"a\":1}", "\"code\":[\"X\"]",
        "\"codee\":\"CARD_DECLINED\""}) {
      assertThatThrownBy(() -> ReplyHandler.toInput(f.topic(), envelope(type, fields)))
          .as("%s with %s", type, fields).isInstanceOf(MalformedMessageException.class);
    }
  }

  @ParameterizedTest
  @MethodSource("failureTypes")
  void aCodeLongerThanFortyCharactersIsCutToFortyAndAShorterOneIsKept(String type, FailureType f) {
    String forty = "C".repeat(40);
    assertThat(ReplyHandler.toInput(f.topic(), envelope(type, codeField(forty)))).isEqualTo(f.input().apply(forty));
    assertThat(ReplyHandler.toInput(f.topic(), envelope(type, codeField(forty + "D")))).isEqualTo(f.input().apply(forty));
    assertThat(ReplyHandler.toInput(f.topic(), envelope(type, codeField("D".repeat(5_000))))).isEqualTo(f.input().apply("D".repeat(40)));
    assertThat(ReplyHandler.toInput(f.topic(), envelope(type, codeField("HOLD_EXPIRED")))).isEqualTo(f.input().apply("HOLD_EXPIRED"));
  }

  @ParameterizedTest
  @MethodSource("failureTypes")
  void aCutThroughASurrogatePairKeepsNeitherHalf(String type, FailureType f) {
    String emoji = new String(Character.toChars(0x1F600));
    String code = "a".repeat(39) + emoji + "tail";

    SagaInput input = ReplyHandler.toInput(f.topic(), envelope(type, codeField(code)));

    assertThat(input).isEqualTo(f.input().apply("a".repeat(39)));
  }

  @Test
  void aCodeThatIsBlankOnlyAfterTheCutIsMalformedBecauseItWouldStoreNothingUseful() {
    assertThatThrownBy(() -> ReplyHandler.toInput(PAYMENT, envelope("PaymentFailed", codeField(" ".repeat(40) + "X"))))
        .isInstanceOf(MalformedMessageException.class);
  }

  /** Một NUL không lưu được vào varchar hay jsonb: UPDATE ném lỗi và transaction rơi vào DLT sau ba lần thử. */
  @ParameterizedTest
  @MethodSource("failureTypes")
  void aCodeWithANulCharacterIsMalformedButOneBeyondTheCutIsNot(String type, FailureType f) {
    assertThatThrownBy(() -> ReplyHandler.toInput(f.topic(), envelope(type, codeField("A" + JSON_NUL + "B"))))
        .isInstanceOf(MalformedMessageException.class);
    assertThat(ReplyHandler.toInput(f.topic(), envelope(type, codeField("A".repeat(40) + JSON_NUL + "B")))).isEqualTo(f.input().apply("A".repeat(40)));
  }
}
