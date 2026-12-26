package dev.ticketpool.payment.app;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** defaultLatency: độ trễ của mọi token trừ test_slow (slowLatency). randomFailureRate: xác suất test_random bị từ chối. */
@ConfigurationProperties("payment")
public record PaymentProperties(Duration defaultLatency, Duration slowLatency, double randomFailureRate) {}
