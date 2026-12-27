package dev.ticketpool.realtime.app;

import java.time.Duration;
import java.util.Objects;

public record StreamLimits(int maxStreams, int maxPerUser, int queueCapacity, Duration heartbeat) {

  public StreamLimits {
    Objects.requireNonNull(heartbeat, "heartbeat");
    if (maxStreams < 1 || maxPerUser < 1 || queueCapacity < 1 || heartbeat.isZero() || heartbeat.isNegative()) {
      throw new IllegalArgumentException("stream limits must be positive: " + maxStreams + ", " + maxPerUser + ", " + queueCapacity + ", " + heartbeat);
    }
  }

  public static StreamLimits defaults() {
    return new StreamLimits(1000, 10, 64, Duration.ofSeconds(15));
  }
}
