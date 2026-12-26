package dev.ticketpool.payment;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ticketpool.payment.app.PaymentDecision;
import dev.ticketpool.payment.app.PaymentFailure;
import dev.ticketpool.payment.app.PaymentProperties;
import java.time.Duration;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class PaymentDecisionTest {

  private static final PaymentProperties PROPERTIES = new PaymentProperties(Duration.ZERO, Duration.ofSeconds(15), 0.3);

  private static PaymentDecision decisionDrawing(double draw) {
    return new PaymentDecision(PROPERTIES, new RandomGenerator() {
      @Override
      public long nextLong() {
        return 0;
      }

      @Override
      public double nextDouble() {
        return draw;
      }
    });
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {"test_ok", "test_slow", "test_refund_fails"})
  void approvedTokens(String token) {
    assertThat(decisionDrawing(0).verdict(token).approved()).isTrue();
  }

  @ParameterizedTest
  @CsvSource({"test_declined,CARD_DECLINED", "tok_whatever,INVALID_PAYMENT_TOKEN", "TEST_OK,INVALID_PAYMENT_TOKEN"})
  void declinedTokens(String token, PaymentFailure expected) {
    PaymentDecision.Verdict verdict = decisionDrawing(0).verdict(token);
    assertThat(verdict.approved()).isFalse();
    assertThat(verdict.failure()).isEqualTo(expected);
  }

  @Test
  void testRandomDeclinesOnlyWhenTheDrawIsBelowTheFailureRate() {
    assertThat(decisionDrawing(0.29).verdict("test_random").failure()).isEqualTo(PaymentFailure.CARD_DECLINED);
    assertThat(decisionDrawing(0.30).verdict("test_random").approved()).isTrue();
  }

  @Test
  void onlyTestSlowUsesTheSlowLatency() {
    PaymentDecision decision = decisionDrawing(0);
    assertThat(decision.latency("test_slow")).isEqualTo(Duration.ofSeconds(15));
    assertThat(decision.latency("test_ok")).isEqualTo(Duration.ZERO);
    assertThat(decision.latency(null)).isEqualTo(Duration.ZERO);
    assertThat(decision.latency("tok_whatever")).isEqualTo(Duration.ZERO);
  }

  @Test
  void onlyTestRefundFailsRejectsRefunds() {
    PaymentDecision decision = decisionDrawing(0);
    assertThat(decision.refundRejected("test_refund_fails")).isTrue();
    assertThat(decision.refundRejected("test_ok")).isFalse();
    assertThat(decision.refundRejected(null)).isFalse();
  }
}
