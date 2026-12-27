package dev.ticketpool.booking.app;

import java.time.Duration;
import java.util.Objects;
import java.util.regex.Pattern;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Khóa `booking.*` (ADR 0008 mục 3 và 5). Thời lượng của quy tắc hạn nằm ở đây; saga thuần chỉ trả tên quy tắc.
 * Hàm dựng kiểm các giới hạn của V1 (attempts 0..5, 1..8 ghế, amount_minor > 0, currency varchar(3)) và thời lượng dương:
 * giá trị sai làm service không khởi động, thay vì làm một dòng SQL ném lỗi ở booking thứ sáu đến trần.
 */
@ConfigurationProperties("booking")
public record BookingProperties(
    long unitPriceMinor,
    String currency,
    Duration holdReplyTimeout,
    Duration paymentTimeout,
    Duration paymentMargin,
    Duration confirmReplyTimeout,
    Duration refundReplyTimeout,
    int maxAttempts,
    int maxSeats,
    Deadline deadline) {

  private static final Pattern CURRENCY = Pattern.compile("[A-Z]{3}");

  public BookingProperties {
    require(unitPriceMinor >= 1, "booking.unit-price-minor must be positive (booking.amount_minor > 0): " + unitPriceMinor);
    require(currency != null && CURRENCY.matcher(currency).matches(),
        "booking.currency must be three upper-case letters (booking.currency is varchar(3)): " + currency);
    positive("booking.hold-reply-timeout", holdReplyTimeout);
    positive("booking.payment-timeout", paymentTimeout);
    require(paymentMargin != null && !paymentMargin.isNegative(), "booking.payment-margin must not be negative: " + paymentMargin);
    positive("booking.confirm-reply-timeout", confirmReplyTimeout);
    positive("booking.refund-reply-timeout", refundReplyTimeout);
    require(maxAttempts >= 1 && maxAttempts <= 5,
        "booking.max-attempts must be between 1 and 5 (the V1 check allows attempts 0..5): " + maxAttempts);
    require(maxSeats >= 1 && maxSeats <= 8,
        "booking.max-seats must be between 1 and 8 (the V1 check is cardinality(seats) between 1 and 8): " + maxSeats);
    Objects.requireNonNull(deadline, "booking.deadline must be set");
  }

  public record Deadline(Duration interval, int batch, Duration retryDelay, boolean enabled) {

    public Deadline {
      positive("booking.deadline.interval", interval);
      require(batch >= 1, "booking.deadline.batch must be at least 1: " + batch);
      positive("booking.deadline.retry-delay", retryDelay);
    }
  }

  private static void positive(String key, Duration value) {
    require(value != null && value.isPositive(), key + " must be positive: " + value);
  }

  private static void require(boolean ok, String message) {
    if (!ok) {
      throw new IllegalArgumentException(message);
    }
  }
}
