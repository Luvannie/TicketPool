package dev.ticketpool.messaging;

import java.time.Clock;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Service nạp bằng @Import(MessagingConfiguration.class). Cần sẵn JdbcClient, KafkaTemplate<String,String>, PlatformTransactionManager. */
@Configuration(proxyBeanMethods = false)
public class MessagingConfiguration {

  @Bean
  EnvelopeCodec envelopeCodec() {
    return new EnvelopeCodec();
  }

  @Bean
  OutboxWriter outboxWriter(JdbcClient jdbc, EnvelopeCodec codec) {
    return new OutboxWriter(jdbc, codec, Clock.systemUTC());
  }

  @Bean
  Inbox inbox(JdbcClient jdbc) {
    return new Inbox(jdbc);
  }

  @Bean
  OutboxPublisher outboxPublisher(KafkaTemplate<String, String> kafka, @Value("${messaging.relay.ack-timeout:5s}") Duration ackTimeout) {
    return new KafkaOutboxPublisher(kafka, ackTimeout);
  }

  @Bean
  OutboxRelay outboxRelay(JdbcClient jdbc, PlatformTransactionManager tm, OutboxPublisher publisher,
      @Value("${messaging.relay.batch-size:100}") int batchSize) {
    return new OutboxRelay(jdbc, new TransactionTemplate(tm), publisher, batchSize);
  }

  @Bean
  OutboxRelayLoop outboxRelayLoop(OutboxRelay relay, @Value("${messaging.relay.poll-interval:300ms}") Duration pollInterval) {
    return new OutboxRelayLoop(relay, pollInterval);
  }
}
