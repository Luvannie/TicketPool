package dev.ticketpool.booking;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ticketpool.booking.app.BookingProperties;
import java.time.Duration;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

/**
 * Cấu hình sai phải làm service không khởi động, không làm một dòng SQL ném lỗi lúc chạy: V1 chỉ cho attempts 0..5 và
 * 1..8 ghế, nên một max-attempts = 6 sẽ chỉ lộ ra ở booking thứ sáu đến trần. Context chạy không có DB và không có Kafka.
 */
class BookingPropertiesTest {

  @Configuration
  @EnableConfigurationProperties(BookingProperties.class)
  static class Props {}

  private final ApplicationContextRunner runner = new ApplicationContextRunner()
      .withInitializer(new ConfigDataApplicationContextInitializer())
      .withUserConfiguration(Props.class);

  @Test
  void theShippedApplicationYamlBindsToTheDocumentedValues() {
    runner.run(ctx -> {
      assertThat(ctx).hasNotFailed();
      BookingProperties p = ctx.getBean(BookingProperties.class);
      assertThat(p.unitPriceMinor()).isEqualTo(2500);
      assertThat(p.currency()).isEqualTo("USD");
      assertThat(p.holdReplyTimeout()).isEqualTo(Duration.ofSeconds(30));
      assertThat(p.paymentTimeout()).isEqualTo(Duration.ofSeconds(120));
      assertThat(p.paymentMargin()).isEqualTo(Duration.ofSeconds(30));
      assertThat(p.confirmReplyTimeout()).isEqualTo(Duration.ofSeconds(30));
      assertThat(p.refundReplyTimeout()).isEqualTo(Duration.ofSeconds(30));
      assertThat(p.maxAttempts()).isEqualTo(5);
      assertThat(p.maxSeats()).isEqualTo(8);
      assertThat(p.deadline().interval()).isEqualTo(Duration.ofSeconds(5));
      assertThat(p.deadline().batch()).isEqualTo(50);
      assertThat(p.deadline().retryDelay()).isEqualTo(Duration.ofSeconds(60));
      assertThat(p.deadline().enabled()).isTrue();
    });
  }

  @ParameterizedTest(name = "{0}={1} is accepted")
  @MethodSource("accepted")
  void valuesAtTheEdgeOfTheSchemaAreAccepted(String key, String value) {
    runner.withPropertyValues(key + "=" + value).run(ctx -> assertThat(ctx).hasNotFailed());
  }

  static Stream<Arguments> accepted() {
    return Stream.of(
        Arguments.of("booking.max-attempts", "1"),
        Arguments.of("booking.max-attempts", "5"),
        Arguments.of("booking.max-seats", "1"),
        Arguments.of("booking.max-seats", "8"),
        Arguments.of("booking.payment-margin", "0s"));
  }

  @ParameterizedTest(name = "{0}={1} stops the startup")
  @MethodSource("rejected")
  void aValueTheSchemaOrTheJobCannotUseStopsTheStartupAndNamesTheKey(String key, String value) {
    runner.withPropertyValues(key + "=" + value).run(ctx -> {
      assertThat(ctx).hasFailed();
      assertThat(ctx).getFailure().rootCause().hasMessageContaining(key);
    });
  }

  static Stream<Arguments> rejected() {
    return Stream.of(
        Arguments.of("booking.max-attempts", "0"),
        Arguments.of("booking.max-attempts", "6"),
        Arguments.of("booking.max-attempts", "-1"),
        Arguments.of("booking.max-seats", "0"),
        Arguments.of("booking.max-seats", "9"),
        Arguments.of("booking.unit-price-minor", "0"),
        Arguments.of("booking.currency", "usd"),
        Arguments.of("booking.hold-reply-timeout", "0s"),
        Arguments.of("booking.hold-reply-timeout", "-5s"),
        Arguments.of("booking.payment-timeout", "0s"),
        Arguments.of("booking.payment-timeout", "-1s"),
        Arguments.of("booking.payment-margin", "-1s"),
        Arguments.of("booking.confirm-reply-timeout", "0s"),
        Arguments.of("booking.refund-reply-timeout", "-30s"),
        Arguments.of("booking.deadline.interval", "0s"),
        Arguments.of("booking.deadline.batch", "0"),
        Arguments.of("booking.deadline.retry-delay", "0s"),
        Arguments.of("booking.deadline.retry-delay", "-60s"));
  }
}
