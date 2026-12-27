package dev.ticketpool.realtime.config;

import dev.ticketpool.realtime.app.StreamLimits;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties("realtime")
public record RealtimeProperties(
    @DefaultValue("1000") int maxStreams,
    @DefaultValue("10") int maxStreamsPerUser,
    @DefaultValue("64") int queueCapacity,
    @DefaultValue("15s") Duration heartbeat) {

  public StreamLimits limits() {
    return new StreamLimits(maxStreams, maxStreamsPerUser, queueCapacity, heartbeat);
  }
}
