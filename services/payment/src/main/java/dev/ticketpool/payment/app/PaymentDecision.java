package dev.ticketpool.payment.app;

import java.time.Duration;
import java.util.random.RandomGenerator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/** Token thanh toán giả (ADR 0008 mục 3) thành quyết định. Một hàm duy nhất cho đường trực tiếp và PaymentCompleter. */
@Component
public class PaymentDecision {

  public static final String TEST_OK = "test_ok";
  public static final String TEST_DECLINED = "test_declined";
  public static final String TEST_SLOW = "test_slow";
  public static final String TEST_REFUND_FAILS = "test_refund_fails";
  public static final String TEST_RANDOM = "test_random";

  public record Verdict(boolean approved, PaymentFailure failure) {
    static final Verdict APPROVED = new Verdict(true, null);

    static Verdict declined(PaymentFailure failure) {
      return new Verdict(false, failure);
    }
  }

  private final PaymentProperties properties;
  private final RandomGenerator random;

  @Autowired
  public PaymentDecision(PaymentProperties properties) {
    this(properties, RandomGenerator.getDefault());
  }

  public PaymentDecision(PaymentProperties properties, RandomGenerator random) {
    this.properties = properties;
    this.random = random;
  }

  /** Token thiếu hoặc rỗng nghĩa là test_ok. */
  public static String tokenOrDefault(String token) {
    return token == null || token.isBlank() ? TEST_OK : token;
  }

  public Duration latency(String token) {
    return TEST_SLOW.equals(tokenOrDefault(token)) ? properties.slowLatency() : properties.defaultLatency();
  }

  public Verdict verdict(String token) {
    return switch (tokenOrDefault(token)) {
      case TEST_OK, TEST_SLOW, TEST_REFUND_FAILS -> Verdict.APPROVED;
      case TEST_DECLINED -> Verdict.declined(PaymentFailure.CARD_DECLINED);
      case TEST_RANDOM -> random.nextDouble() < properties.randomFailureRate()
          ? Verdict.declined(PaymentFailure.CARD_DECLINED)
          : Verdict.APPROVED;
      default -> Verdict.declined(PaymentFailure.INVALID_PAYMENT_TOKEN);
    };
  }

  /** Chỉ token test_refund_fails từ chối hoàn tiền. */
  public boolean refundRejected(String token) {
    return TEST_REFUND_FAILS.equals(token);
  }
}
