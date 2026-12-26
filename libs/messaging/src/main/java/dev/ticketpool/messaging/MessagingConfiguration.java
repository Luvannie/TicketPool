package dev.ticketpool.messaging;

import java.time.Clock;
import java.time.Duration;
import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.backoff.FixedBackOff;

/** Service nạp bằng @Import(MessagingConfiguration.class). Cần sẵn JdbcClient, KafkaTemplate<String,String>, PlatformTransactionManager. */
@Configuration(proxyBeanMethods = false)
public class MessagingConfiguration {

  /**
   * Lỗi kỹ thuật: retry chặn tại chỗ (1 lần đầu + 2 retry, cách 1 s) rồi sang <topic>.DLT (ADR 0006 mục 7).
   * Thông điệp hỏng: thẳng DLT. Lỗi nghiệp vụ không bao giờ đến đây (handler đã biến thành trả lời).
   * Boot gắn handler này vào listener bằng ObjectProvider.getIfUnique(): service KHÔNG được khai báo thêm
   * một CommonErrorHandler thứ hai, nếu không không handler nào được áp dụng.
   */
  @Bean
  DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> template) {
    DeadLetterPublishingRecoverer recoverer =
        new DeadLetterPublishingRecoverer(template, (record, ex) -> new TopicPartition(record.topic() + ".DLT", -1));
    DefaultErrorHandler handler = new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 2L));
    handler.addNotRetryableExceptions(MalformedMessageException.class);
    handler.setCommitRecovered(true);
    return handler;
  }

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
