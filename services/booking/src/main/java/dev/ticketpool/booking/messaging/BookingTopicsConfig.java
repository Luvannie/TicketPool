package dev.ticketpool.booking.messaging;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/**
 * Ba topic do booking sở hữu, RF 1 (một broker, không auto-create). Hai topic trả lời booking chỉ ĐỌC do seat-inventory và payment
 * khai báo; booking sở hữu DLT của chúng, vì thiếu DLT thì một trả lời hỏng bị giao lại mãi và chặn partition (E2).
 */
@Configuration(proxyBeanMethods = false)
class BookingTopicsConfig {

  @Bean
  NewTopic bookingEventsTopic() {
    return TopicBuilder.name(BookingMessages.EVENTS).partitions(3).replicas(1).build();
  }

  @Bean
  NewTopic seatRepliesDeadLetterTopic() {
    return TopicBuilder.name(BookingMessages.SEAT_REPLIES_DLT).partitions(1).replicas(1).build();
  }

  @Bean
  NewTopic paymentRepliesDeadLetterTopic() {
    return TopicBuilder.name(BookingMessages.PAYMENT_REPLIES_DLT).partitions(1).replicas(1).build();
  }
}
