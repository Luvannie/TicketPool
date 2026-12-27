package dev.ticketpool.realtime.config;

import dev.ticketpool.realtime.app.StreamHub;
import dev.ticketpool.realtime.app.StreamLimits;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.InstantSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(RealtimeProperties.class)
class StreamConfig {

  @Bean
  InstantSource instantSource() {
    return InstantSource.system();
  }

  @Bean
  StreamLimits streamLimits(RealtimeProperties properties) {
    return properties.limits();
  }

  @Bean
  StreamShutdown streamShutdown(StreamHub hub) {
    return new StreamShutdown(hub);
  }

  @Bean
  StreamHub streamHub(StreamLimits limits, InstantSource clock, MeterRegistry meters) {
    StreamHub hub = new StreamHub(limits, clock, new StreamClosedLog(meters));
    Gauge.builder("realtime.streams.open", hub, StreamHub::openCount).register(meters);
    return hub;
  }
}
