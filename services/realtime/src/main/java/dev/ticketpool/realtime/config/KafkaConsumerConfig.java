package dev.ticketpool.realtime.config;

import dev.ticketpool.realtime.app.StreamHub;
import dev.ticketpool.realtime.app.StreamLimits;
import dev.ticketpool.realtime.messaging.FactConsumer;
import dev.ticketpool.realtime.messaging.RealtimeMessages;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Duration;
import java.time.InstantSource;
import org.springframework.boot.kafka.autoconfigure.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class KafkaConsumerConfig {

  @Bean
  InstantSource instantSource() {
    return InstantSource.system();
  }

  @Bean
  StreamHub streamHub(InstantSource clock) {
    return new StreamHub(StreamLimits.defaults(), clock, closed -> { });
  }

  @Bean
  FactConsumer factConsumer(StreamHub hub, KafkaProperties kafka, MeterRegistry meters) {
    return new FactConsumer(hub, kafka.buildConsumerProperties(), RealtimeMessages.FACTS, meters, Duration.ofSeconds(2));
  }
}
