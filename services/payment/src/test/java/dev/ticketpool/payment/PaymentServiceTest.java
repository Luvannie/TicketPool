package dev.ticketpool.payment;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ticketpool.payment.app.ChargeRequest;
import dev.ticketpool.payment.app.PaymentOutcome;
import dev.ticketpool.payment.app.PaymentOutcome.Failed;
import dev.ticketpool.payment.app.PaymentOutcome.Pending;
import dev.ticketpool.payment.app.PaymentOutcome.RefundFailed;
import dev.ticketpool.payment.app.PaymentOutcome.Refunded;
import dev.ticketpool.payment.app.PaymentOutcome.Succeeded;
import dev.ticketpool.payment.app.PaymentService;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;

/** Mỗi dòng của hai bảng trong ADR 0008 mục 4 là một test; trạng thái đầu được dựng bằng chính các lệnh của service. */
class PaymentServiceTest extends PaymentIntegrationTest {

  enum Given { NONE, PENDING, CHARGED, DECLINED, TOMBSTONE, VOIDED_FROM_PENDING, REFUNDED }

  record ChargeRow(String name, Given given, Long amount, String currency, String token, String outcome, String status) {
    @Override
    public String toString() {
      return name;
    }
  }

  record RefundRow(String name, Given given, String givenToken, String outcome, String status, boolean carriesRef) {
    @Override
    public String toString() {
      return name;
    }
  }

  static Stream<ChargeRow> chargeRows() {
    return Stream.of(
        new ChargeRow("no row, test_ok", Given.NONE, 2500L, "USD", "test_ok", "Succeeded", "CHARGED"),
        new ChargeRow("no row, empty token means test_ok", Given.NONE, 2500L, "USD", "", "Succeeded", "CHARGED"),
        new ChargeRow("no row, test_declined", Given.NONE, 2500L, "USD", "test_declined", "Failed:CARD_DECLINED", "DECLINED"),
        new ChargeRow("no row, unknown token", Given.NONE, 2500L, "USD", "tok_x", "Failed:INVALID_PAYMENT_TOKEN", "DECLINED"),
        new ChargeRow("no row, test_refund_fails still charges", Given.NONE, 2500L, "USD", "test_refund_fails", "Succeeded", "CHARGED"),
        new ChargeRow("no row, test_slow waits", Given.NONE, 2500L, "USD", "test_slow", "Pending", "PENDING"),
        new ChargeRow("PENDING again", Given.PENDING, 2500L, "USD", "test_slow", "Pending", "PENDING"),
        new ChargeRow("CHARGED again", Given.CHARGED, 2500L, "USD", "test_ok", "Succeeded", "CHARGED"),
        new ChargeRow("DECLINED again with another token", Given.DECLINED, 2500L, "USD", "test_ok", "Failed:CARD_DECLINED", "DECLINED"),
        new ChargeRow("tombstone", Given.TOMBSTONE, 2500L, "USD", "test_ok", "Failed:PAYMENT_VOIDED", "VOIDED"),
        new ChargeRow("voided while pending", Given.VOIDED_FROM_PENDING, 2500L, "USD", "test_slow", "Failed:PAYMENT_VOIDED", "VOIDED"),
        new ChargeRow("refunded", Given.REFUNDED, 2500L, "USD", "test_ok", "Failed:PAYMENT_VOIDED", "REFUNDED"),
        new ChargeRow("other amount", Given.CHARGED, 2600L, "USD", "test_ok", "Failed:PAYMENT_ID_REUSED", "CHARGED"),
        new ChargeRow("other currency", Given.CHARGED, 2500L, "EUR", "test_ok", "Failed:PAYMENT_ID_REUSED", "CHARGED"),
        new ChargeRow("other amount beats voided", Given.VOIDED_FROM_PENDING, 2600L, "USD", "test_slow", "Failed:PAYMENT_ID_REUSED", "VOIDED"),
        new ChargeRow("amount zero", Given.NONE, 0L, "USD", "test_ok", "Failed:INVALID_PAYMENT_REQUEST", "NONE"),
        new ChargeRow("amount negative", Given.NONE, -5L, "USD", "test_ok", "Failed:INVALID_PAYMENT_REQUEST", "NONE"),
        new ChargeRow("amount missing", Given.NONE, null, "USD", "test_ok", "Failed:INVALID_PAYMENT_REQUEST", "NONE"),
        new ChargeRow("currency lowercase", Given.NONE, 2500L, "usd", "test_ok", "Failed:INVALID_PAYMENT_REQUEST", "NONE"),
        new ChargeRow("currency two letters", Given.NONE, 2500L, "US", "test_ok", "Failed:INVALID_PAYMENT_REQUEST", "NONE"),
        new ChargeRow("currency missing", Given.NONE, 2500L, null, "test_ok", "Failed:INVALID_PAYMENT_REQUEST", "NONE"),
        new ChargeRow("token of 51 characters", Given.NONE, 2500L, "USD", "t".repeat(51), "Failed:INVALID_PAYMENT_REQUEST", "NONE"),
        new ChargeRow("token with a NUL character", Given.NONE, 2500L, "USD", "tok\u0000x", "Failed:INVALID_PAYMENT_REQUEST", "NONE"));
  }

  static Stream<RefundRow> refundRows() {
    return Stream.of(
        new RefundRow("no row leaves a tombstone", Given.NONE, "test_ok", "Refunded", "VOIDED", false),
        new RefundRow("PENDING is voided", Given.PENDING, "test_slow", "Refunded", "VOIDED", false),
        new RefundRow("CHARGED is refunded", Given.CHARGED, "test_ok", "Refunded", "REFUNDED", true),
        new RefundRow("CHARGED with test_refund_fails is rejected", Given.CHARGED, "test_refund_fails", "RefundFailed:REFUND_REJECTED", "CHARGED", false),
        new RefundRow("DECLINED is unchanged", Given.DECLINED, "test_declined", "Refunded", "DECLINED", false),
        new RefundRow("VOIDED is unchanged", Given.TOMBSTONE, "test_ok", "Refunded", "VOIDED", false),
        new RefundRow("REFUNDED again", Given.REFUNDED, "test_ok", "Refunded", "REFUNDED", true));
  }

  @Autowired PaymentService service;

  private static ChargeRequest charge(UUID id, Long amount, String currency, String token) {
    return new ChargeRequest(id, amount, currency, token, "trace-1");
  }

  private void given(Given state, UUID id, String token) {
    switch (state) {
      case NONE -> { }
      case PENDING -> service.charge(charge(id, 2500L, "USD", "test_slow"));
      case CHARGED -> service.charge(charge(id, 2500L, "USD", token));
      case DECLINED -> service.charge(charge(id, 2500L, "USD", "test_declined"));
      case TOMBSTONE -> service.refund(id, "CANCELLED");
      case VOIDED_FROM_PENDING -> {
        service.charge(charge(id, 2500L, "USD", "test_slow"));
        service.refund(id, "CANCELLED");
      }
      case REFUNDED -> {
        service.charge(charge(id, 2500L, "USD", token));
        service.refund(id, "CANCELLED");
      }
    }
  }

  private static String key(PaymentOutcome outcome) {
    return switch (outcome) {
      case Succeeded s -> "Succeeded";
      case Failed f -> "Failed:" + f.failure();
      case Refunded r -> "Refunded";
      case RefundFailed f -> "RefundFailed:" + f.failure();
      case Pending p -> "Pending";
    };
  }

  private String column(UUID id, String column) {
    List<String> values = jdbc.queryForList("select " + column + " from payment where booking_id = ?::uuid", String.class, id);
    return values.isEmpty() ? "NONE" : String.valueOf(values.get(0));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("chargeRows")
  void chargeFollowsTheTable(ChargeRow row) {
    UUID id = UUID.randomUUID();
    given(row.given(), id, "test_ok");

    PaymentOutcome outcome = service.charge(charge(id, row.amount(), row.currency(), row.token()));

    assertThat(key(outcome)).isEqualTo(row.outcome());
    assertThat(column(id, "status")).isEqualTo(row.status());
    assertThat(outcome.bookingId()).isEqualTo(id);
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("refundRows")
  void refundFollowsTheTable(RefundRow row) {
    UUID id = UUID.randomUUID();
    given(row.given(), id, row.givenToken());

    PaymentOutcome outcome = service.refund(id, "CANCELLED");

    assertThat(key(outcome)).isEqualTo(row.outcome());
    assertThat(column(id, "status")).isEqualTo(row.status());
    if (outcome instanceof Refunded refunded) {
      assertThat(refunded.paymentRef() != null).isEqualTo(row.carriesRef());
      if (row.carriesRef()) {
        assertThat(refunded.paymentRef()).isEqualTo(column(id, "payment_ref"));
      }
    }
  }

  @Test
  void aRepeatedChargeReturnsTheSamePaymentRefAndChargesOnce() {
    UUID id = UUID.randomUUID();

    Succeeded first = (Succeeded) service.charge(charge(id, 2500L, "USD", "test_ok"));
    Succeeded second = (Succeeded) service.charge(charge(id, 2500L, "USD", "test_ok"));

    assertThat(first.paymentRef()).matches("pay_[0-9a-f]{12}");
    assertThat(second.paymentRef()).isEqualTo(first.paymentRef());
    assertThat(column(id, "payment_ref")).isEqualTo(first.paymentRef());
    assertThat(jdbc.queryForObject("select count(*) from payment", Integer.class)).isEqualTo(1);
  }

  @Test
  void aTraceIdThatTheDatabaseCouldNotStoreIsBoundedBeforeItIsWritten() {
    UUID id = UUID.randomUUID();

    PaymentOutcome outcome = service.charge(new ChargeRequest(id, 2500L, "USD", "test_ok", "t\u0000" + "x".repeat(1_000_000)));

    assertThat(outcome).isInstanceOf(Succeeded.class);
    assertThat(column(id, "trace_id")).hasSize(100).doesNotContain("\u0000");
  }

  @Test
  void aTraceIdCutThroughASurrogatePairStoresNeitherHalfOfIt() {
    UUID id = UUID.randomUUID();

    service.charge(new ChargeRequest(id, 2500L, "USD", "test_ok", "a".repeat(99) + "\uD83D\uDE00" + "zz"));

    assertThat(column(id, "trace_id")).isEqualTo("a".repeat(99));
  }
}
