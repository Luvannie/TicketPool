package dev.ticketpool.inventory.messaging;

import dev.ticketpool.messaging.MalformedMessageException;
import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

/**
 * Lỗi kỹ thuật: retry chặn tại chỗ (1 lần đầu + 2 retry, cách 1 s) rồi sang <topic>.DLT (ADR 0006 mục 7).
 * Thông điệp hỏng: thẳng DLT. Lỗi nghiệp vụ không bao giờ đến đây (handler đã biến thành trả lời).
 */
@Configuration(proxyBeanMethods = false)
class KafkaErrorHandlingConfig {

  @Bean
  DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> template) {
    DeadLetterPublishingRecoverer recoverer =
        new DeadLetterPublishingRecoverer(template, (record, ex) -> new TopicPartition(record.topic() + ".DLT", -1));
    DefaultErrorHandler handler = new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 2L));
    handler.addNotRetryableExceptions(MalformedMessageException.class);
    handler.setCommitRecovered(true);
    return handler;
  }
}
