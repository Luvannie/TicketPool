package dev.ticketpool.notification.config;

import dev.ticketpool.messaging.EnvelopeCodec;
import dev.ticketpool.messaging.Inbox;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.ExponentialBackOff;

/** The inbox half of libs/messaging. Its MessagingConfiguration is not imported: no outbox, and no dead-letter copy of an address. */
@Configuration(proxyBeanMethods = false)
class MessagingWiring {

  @Bean
  EnvelopeCodec envelopeCodec() {
    return new EnvelopeCodec();
  }

  @Bean
  Inbox inbox(JdbcClient jdbc) {
    return new Inbox(jdbc);
  }

  /** Retries for ever, 1 s doubling to 30 s: only a database failure gets here (BookingEventListener). */
  @Bean
  CommonErrorHandler errorHandler() {
    ExponentialBackOff backOff = new ExponentialBackOff(1000, 2);
    backOff.setMaxInterval(30_000);
    return new DefaultErrorHandler(backOff);
  }
}
