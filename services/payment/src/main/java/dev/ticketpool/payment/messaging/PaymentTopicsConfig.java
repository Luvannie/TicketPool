package dev.ticketpool.payment.messaging;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/** Topic do payment sở hữu, khai báo tường minh, RF 1 (một broker). Broker không auto-create. */
@Configuration(proxyBeanMethods = false)
class PaymentTopicsConfig {

  @Bean
  NewTopic paymentCommandsTopic() {
    return TopicBuilder.name(PaymentMessages.COMMANDS).partitions(3).replicas(1).build();
  }

  @Bean
  NewTopic paymentRepliesTopic() {
    return TopicBuilder.name(PaymentMessages.REPLIES).partitions(3).replicas(1).build();
  }

  @Bean
  NewTopic paymentCommandsDeadLetterTopic() {
    return TopicBuilder.name(PaymentMessages.COMMANDS_DLT).partitions(1).replicas(1).build();
  }
}
