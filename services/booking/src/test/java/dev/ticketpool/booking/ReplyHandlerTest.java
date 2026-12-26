package dev.ticketpool.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import dev.ticketpool.booking.app.BookingOutbox;
import dev.ticketpool.booking.app.ReplyService;
import dev.ticketpool.booking.app.SagaRunner;
import dev.ticketpool.booking.messaging.ReplyHandler;
import dev.ticketpool.messaging.MalformedMessageException;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

/**
 * ReplyHandler gọi trực tiếp, Postgres thật, không qua Kafka. Dòng booking đặt bằng seed (repo.insert chỉ cho PENDING). Mỗi khẳng
 * định về outbox và inbox nhìn theo messageId hoặc bookingId của chính ca đó. Spy chỉ ở lớp này nên context này là của riêng nó.
 */
class ReplyHandlerTest extends BookingKafkaTest {

  @Autowired ReplyHandler handler;
  @MockitoSpyBean BookingOutbox outbox;

  private final Logger serviceLog = (Logger) LoggerFactory.getLogger(ReplyService.class);
  private final Logger handlerLog = (Logger) LoggerFactory.getLogger(ReplyHandler.class);
  private final Logger runnerLog = (Logger) LoggerFactory.getLogger(SagaRunner.class);
  private final ListAppender<ILoggingEvent> logged = new ListAppender<>();

  @BeforeEach
  void captureTheLog() {
    logged.start();
    serviceLog.addAppender(logged);
    handlerLog.addAppender(logged);
    runnerLog.addAppender(logged);
  }

  @AfterEach
  void detachTheLog() {
    serviceLog.detachAppender(logged);
    handlerLog.detachAppender(logged);
    runnerLog.detachAppender(logged);
  }

  private static Supplier<Seed> pending() {
    return () -> new Seed().state("PENDING").deadline(SOON);
  }

  private static Supplier<Seed> paymentPending() {
    return () -> new Seed().state("PAYMENT_PENDING").hold(LATER).deadline(SOON);
  }

  private static Supplier<Seed> confirming() {
    return () -> new Seed().state("CONFIRMING").hold(LATER).deadline(SOON);
  }

  private static Supplier<Seed> refunding(String outcome) {
    return () -> new Seed().state("REFUNDING").outcome(outcome).hold(LATER).deadline(SOON);
  }

  private static Supplier<Seed> failed() {
    return () -> new Seed().state("FAILED").failureCode("CARD_DECLINED");
  }

  private List<String> sent(UUID bookingId) {
    return jdbc.queryForList("select topic || '/' || type from outbox where message_key = ? order by id", String.class, bookingId.toString());
  }

  private int inboxRows(UUID messageId) {
    return jdbc.queryForObject("select count(*) from processed_messages where message_id = ?", Integer.class, messageId);
  }

  private String row(UUID bookingId) {
    return jdbc.queryForObject("select to_jsonb(b)::text from booking b where id = ?", String.class, bookingId);
  }

  private String outboxField(UUID bookingId, String type, String expression) {
    return jdbc.queryForObject("select " + expression + " from outbox where message_key = ? and type = ?", String.class, bookingId.toString(), type);
  }

  static Stream<Arguments> everyKindOfStep() {
    return Stream.of(
        arguments("SeatsHeld moves PENDING to PAYMENT_PENDING and charges", pending(), SEAT_REPLIES, "SeatsHeld",
            "\"expiresAt\":\"2099-01-01T00:00:00Z\"", "PAYMENT_PENDING", null, List.of("payment.commands/ChargePayment")),
        arguments("SeatsHoldFailed fails a PENDING booking and tells the customer", pending(), SEAT_REPLIES, "SeatsHoldFailed",
            "\"code\":\"SEAT_ALREADY_HELD\"", "FAILED", null, List.of("booking.events/BookingFailed")),
        arguments("PaymentSucceeded moves PAYMENT_PENDING to CONFIRMING and confirms the seats", paymentPending(), PAYMENT_REPLIES,
            "PaymentSucceeded", "\"paymentRef\":\"pay_0123456789ab\"", "CONFIRMING", null, List.of("seat-inventory.commands/ConfirmSeats")),
        arguments("PaymentFailed fails PAYMENT_PENDING, releases the seats and tells the customer", paymentPending(), PAYMENT_REPLIES,
            "PaymentFailed", "\"code\":\"CARD_DECLINED\"", "FAILED", null,
            List.of("seat-inventory.commands/ReleaseSeats", "booking.events/BookingFailed")),
        arguments("SeatsConfirmed confirms the booking", confirming(), SEAT_REPLIES, "SeatsConfirmed", "", "CONFIRMED", null,
            List.of("booking.events/BookingConfirmed")),
        arguments("SeatsConfirmFailed(HOLD_EXPIRED) starts the refund of an expired hold", confirming(), SEAT_REPLIES, "SeatsConfirmFailed",
            "\"code\":\"HOLD_EXPIRED\"", "REFUNDING", "EXPIRED", List.of("payment.commands/RefundPayment")),
        arguments("PaymentRefunded ends a REFUNDING(EXPIRED) booking as EXPIRED", refunding("EXPIRED"), PAYMENT_REPLIES, "PaymentRefunded",
            "\"paymentRef\":null", "EXPIRED", null, List.of("booking.events/BookingExpired")),
        arguments("PaymentRefunded ends a REFUNDING(CANCELLED) booking as CANCELLED", refunding("CANCELLED"), PAYMENT_REPLIES, "PaymentRefunded",
            "\"paymentRef\":\"pay_0123456789ab\"", "CANCELLED", null, List.of("booking.events/BookingCancelled")),
        arguments("RefundFailed asks for the refund again", refunding("CANCELLED"), PAYMENT_REPLIES, "RefundFailed",
            "\"code\":\"REFUND_REJECTED\"", "REFUNDING", "CANCELLED", List.of("payment.commands/RefundPayment")));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("everyKindOfStep")
  void eachReplyAdvancesTheSagaAndWritesTheNextCommand(String name, Supplier<Seed> seed, String topic, String type, String fields,
      String state, String outcome, List<String> expectedSent) {
    UUID booking = seed(seed.get());
    UUID messageId = UUID.randomUUID();

    handler.handle(topic, envelope(messageId, type, booking.toString(), payload(booking, fields)));

    assertThat(stateOf(booking)).isEqualTo(state);
    assertThat(jdbc.queryForObject("select outcome from booking where id = ?", String.class, booking)).isEqualTo(outcome);
    assertThat(sent(booking)).containsExactlyElementsOf(expectedSent);
    assertThat(jdbc.queryForObject("select consumer from processed_messages where message_id = ?", String.class, messageId))
        .as("the inbox key is (messageId, topic)").isEqualTo(topic);
  }

  @Test
  void theChargeCarriesTheAmountCurrencyAndTokenStoredWithTheBookingAndTheHoldExpiryIsKept() {
    UUID booking = seed(pending().get().token("test_slow"));

    handler.handle(SEAT_REPLIES, reply("SeatsHeld", booking, "\"expiresAt\":\"2099-01-01T00:00:00Z\""));

    assertThat(outboxField(booking, "ChargePayment", "jsonb_typeof(envelope -> 'payload' -> 'amountMinor')")).isEqualTo("number");
    assertThat(outboxField(booking, "ChargePayment", "envelope -> 'payload' ->> 'amountMinor'")).isEqualTo("5000");
    assertThat(outboxField(booking, "ChargePayment", "envelope -> 'payload' ->> 'currency'")).isEqualTo("USD");
    assertThat(outboxField(booking, "ChargePayment", "envelope -> 'payload' ->> 'paymentToken'")).isEqualTo("test_slow");
    assertThat(jdbc.queryForObject("select hold_expires_at = timestamptz '2099-01-01T00:00:00Z' from booking where id = ?", Boolean.class, booking)).isTrue();
    assertThat(jdbc.queryForObject("select deadline_at > now() and deadline_at <= now() + interval '121 seconds' from booking where id = ?", Boolean.class, booking))
        .as("the payment window is the 120 s timeout, not the hold expiry in 2099").isTrue();
  }

  @Test
  void bookingConfirmedCarriesTheContactEmailAndTheOwner() {
    UUID booking = seed(confirming().get().email("carol@example.test").seats("B:2:1,B:2:2"));

    handler.handle(SEAT_REPLIES, reply("SeatsConfirmed", booking, ""));

    assertThat(outboxField(booking, "BookingConfirmed", "envelope -> 'payload' ->> 'contactEmail'")).isEqualTo("carol@example.test");
    assertThat(outboxField(booking, "BookingConfirmed", "envelope -> 'payload' ->> 'owner'")).isEqualTo("alice");
    assertThat(outboxField(booking, "BookingConfirmed", "(envelope -> 'payload' -> 'seats')::text")).isEqualTo("[\"B:2:1\", \"B:2:2\"]");
  }

  @Test
  void anExpiredHoldRefundsWithReasonExpiredHoldAndAFailedPaymentCarriesItsCodeToTheRowAndTheEvent() {
    UUID expired = seed(confirming().get());
    UUID declined = seed(paymentPending().get());

    handler.handle(SEAT_REPLIES, reply("SeatsConfirmFailed", expired, "\"code\":\"HOLD_NOT_FOUND\""));
    handler.handle(PAYMENT_REPLIES, reply("PaymentFailed", declined, "\"code\":\"CARD_DECLINED\""));

    assertThat(outboxField(expired, "RefundPayment", "envelope -> 'payload' ->> 'reason'")).isEqualTo("EXPIRED_HOLD");
    assertThat(jdbc.queryForObject("select failure_code from booking where id = ?", String.class, declined)).isEqualTo("CARD_DECLINED");
    assertThat(outboxField(declined, "BookingFailed", "envelope -> 'payload' ->> 'code'")).isEqualTo("CARD_DECLINED");
  }

  /** Mã dài hơn 40 ký tự từng làm UPDATE failure_code varchar(40) ném lỗi: transaction hủy, ba lần thử, DLT, không ai biết. */
  @ParameterizedTest
  @MethodSource("longCodeCases")
  void anOverlongFailureCodeIsCutSoTheStepStillCommitsAndTheEventCarriesTheCutCode(Supplier<Seed> seed, String topic, String type) {
    for (int length : new int[] {41, 300}) {
      UUID booking = seed(seed.get());
      UUID messageId = UUID.randomUUID();

      handler.handle(topic, envelope(messageId, type, booking.toString(), payload(booking, "\"code\":\"" + "Z".repeat(length) + "\"")));

      assertThat(stateOf(booking)).as("code of %d characters", length).isEqualTo("FAILED");
      assertThat(jdbc.queryForObject("select failure_code from booking where id = ?", String.class, booking)).isEqualTo("Z".repeat(40));
      assertThat(outboxField(booking, "BookingFailed", "envelope -> 'payload' ->> 'code'")).isEqualTo("Z".repeat(40));
      assertThat(inboxRows(messageId)).isEqualTo(1);
    }
  }

  static Stream<Arguments> longCodeCases() {
    return Stream.of(arguments(pending(), SEAT_REPLIES, "SeatsHoldFailed"), arguments(paymentPending(), PAYMENT_REPLIES, "PaymentFailed"));
  }

  @Test
  void aFailureCodeWithANulCharacterIsMalformedAndLeavesNoTrace() {
    UUID booking = seed(paymentPending().get());
    UUID messageId = UUID.randomUUID();
    String before = row(booking);

    assertThatThrownBy(() -> handler.handle(PAYMENT_REPLIES,
        envelope(messageId, "PaymentFailed", booking.toString(), payload(booking, "\"code\":\"A" + JSON_NUL + "B\""))))
        .isInstanceOf(MalformedMessageException.class);

    assertThat(row(booking)).isEqualTo(before);
    assertThat(inboxRows(messageId)).isZero();
    assertThat(sent(booking)).isEmpty();
  }

  /** PaymentSucceeded muộn là cặp mà saga TRẢ LỜI mỗi lần giao (hoàn tiền); một cặp bị bỏ qua sẽ không phân biệt được có inbox hay không. */
  @Test
  void aDuplicateDeliveryIsIgnoredAndDoesNotSendTwice() {
    UUID booking = seed(failed().get());
    UUID messageId = UUID.randomUUID();

    handler.handle(PAYMENT_REPLIES, envelope(messageId, "PaymentSucceeded", booking.toString(), payload(booking, "\"paymentRef\":\"pay_0123456789ab\"")));
    handler.handle(PAYMENT_REPLIES, envelope(messageId, "PaymentSucceeded", booking.toString(), payload(booking, "\"paymentRef\":\"pay_0123456789ab\"")));

    assertThat(sent(booking)).containsExactly("payment.commands/RefundPayment");
    assertThat(inboxRows(messageId)).isEqualTo(1);
    assertThat(logged.list).filteredOn(e -> e.getLevel() == Level.INFO && e.getFormattedMessage().contains("Duplicate"))
        .singleElement().satisfies(e -> assertThat(e.getFormattedMessage()).contains(messageId.toString()).contains("PaymentSucceeded"));
  }

  @Test
  void aReplyForAnUnknownBookingIsConsumedWithoutAnError() {
    UUID unknown = UUID.randomUUID();
    UUID messageId = UUID.randomUUID();

    handler.handle(SEAT_REPLIES, envelope(messageId, "SeatsHoldFailed", unknown.toString(), payload(unknown, "\"code\":\"SECRET-CODE-IN-A-REPLY\"")));

    assertThat(inboxRows(messageId)).isEqualTo(1);
    assertThat(jdbc.queryForObject("select count(*) from outbox", Integer.class)).isZero();
    assertThat(jdbc.queryForObject("select count(*) from booking", Integer.class)).isZero();
    assertThat(logged.list).filteredOn(e -> e.getLevel() == Level.INFO).singleElement().satisfies(e -> assertThat(e.getFormattedMessage())
        .contains(unknown.toString()).contains("SeatsHoldFailed").doesNotContain("SECRET"));
  }

  @Test
  void anIgnoredPairIsConsumedAndLoggedAndChangesNothing() {
    UUID booking = seed(failed().get());
    UUID messageId = UUID.randomUUID();
    String before = row(booking);

    handler.handle(SEAT_REPLIES, envelope(messageId, "SeatsHeld", booking.toString(), payload(booking, "\"expiresAt\":\"2099-01-01T00:00:00Z\"")));

    assertThat(row(booking)).as("not even updated_at moves").isEqualTo(before);
    assertThat(sent(booking)).isEmpty();
    assertThat(inboxRows(messageId)).as("an ignored pair is still a processed message").isEqualTo(1);
    assertThat(logged.list).filteredOn(e -> e.getLevel() == Level.INFO).singleElement().satisfies(e -> assertThat(e.getFormattedMessage())
        .isEqualTo("Ignored SeatsHeld in state FAILED for booking " + booking));
  }

  @Test
  void aLatePaymentSucceededAfterFailureSendsRefundPaymentLatePayment() {
    UUID booking = seed(failed().get());

    handler.handle(PAYMENT_REPLIES, reply("PaymentSucceeded", booking, "\"paymentRef\":\"pay_0123456789ab\""));
    handler.handle(PAYMENT_REPLIES, reply("PaymentSucceeded", booking, "\"paymentRef\":\"pay_0123456789ab\""));

    assertThat(sent(booking)).containsExactly("payment.commands/RefundPayment", "payment.commands/RefundPayment");
    assertThat(jdbc.queryForList("select envelope -> 'payload' ->> 'reason' from outbox where message_key = ?", String.class, booking.toString()))
        .containsExactly("LATE_PAYMENT", "LATE_PAYMENT");
    assertThat(jdbc.queryForObject("select count(distinct message_id) from outbox where message_key = ?", Integer.class, booking.toString())).isEqualTo(2);
    assertThat(stateOf(booking)).isEqualTo("FAILED");
  }

  @Test
  void aKeyThatIsNotTheBookingIdIsMalformed() {
    UUID booking = seed(paymentPending().get());
    UUID other = UUID.randomUUID();
    UUID messageId = UUID.randomUUID();
    String before = row(booking);

    assertThatThrownBy(() -> handler.handle(PAYMENT_REPLIES, envelope(messageId, "PaymentSucceeded", other.toString(), payload(booking, ""))))
        .isInstanceOf(MalformedMessageException.class);
    assertThatThrownBy(() -> handler.handle(PAYMENT_REPLIES, envelope(messageId, "PaymentSucceeded", booking.toString(), "{\"paymentRef\":\"x\"}")))
        .as("a payload without bookingId").isInstanceOf(MalformedMessageException.class);

    assertThat(row(booking)).isEqualTo(before);
    assertThat(inboxRows(messageId)).isZero();
    assertThat(sent(booking)).isEmpty();
  }

  /** Spy gọi emit THẬT rồi mới ném: dòng outbox đã được ghi lúc lỗi xảy ra, nên chỉ transaction chung mới xóa được nó. */
  @Test
  void aTechnicalFailureRollsBackTheInboxRowAndTheStateChange() {
    UUID booking = seed(confirming().get());
    UUID messageId = UUID.randomUUID();
    String before = row(booking);
    doAnswer(invocation -> {
      invocation.callRealMethod();
      throw new IllegalStateException("boom");
    }).when(outbox).emit(any(), any());

    assertThatThrownBy(() -> handler.handle(SEAT_REPLIES, envelope(messageId, "SeatsConfirmed", booking.toString(), payload(booking, ""))))
        .isInstanceOf(IllegalStateException.class).hasMessage("boom");

    verify(outbox).emit(any(), any());
    assertThat(inboxRows(messageId)).isZero();
    assertThat(row(booking)).isEqualTo(before);
    assertThat(jdbc.queryForObject("select count(*) from outbox", Integer.class)).as("the event written before the failure is rolled back with it").isZero();
  }

  /** E7: attention chỉ chặn job quét, không chặn trả lời đến muộn; mọi lần chuyển đặt attention = false. */
  @Test
  void aReplyAfterAttentionStillTransitionsAndClearsIt() {
    UUID booking = seed(new Seed().state("REFUNDING").outcome("EXPIRED").attempts(5).attention().hold(LATER));

    handler.handle(PAYMENT_REPLIES, reply("PaymentRefunded", booking, "\"paymentRef\":null"));

    assertThat(jdbc.queryForObject("select state || '/' || attention || '/' || (deadline_at is null) from booking where id = ?", String.class, booking))
        .isEqualTo("EXPIRED/false/true");
    assertThat(sent(booking)).containsExactly("booking.events/BookingExpired");
  }
}
