package dev.ticketpool.inventory.messaging;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/** Topic do seat-inventory sở hữu, khai báo tường minh, RF 1 (một broker). Broker không auto-create. */
@Configuration(proxyBeanMethods = false)
class SeatTopicsConfig {

  @Bean
  NewTopic seatCommandsTopic() {
    return TopicBuilder.name(SeatMessages.COMMANDS).partitions(3).replicas(1).build();
  }

  @Bean
  NewTopic seatRepliesTopic() {
    return TopicBuilder.name(SeatMessages.REPLIES).partitions(3).replicas(1).build();
  }

  @Bean
  NewTopic seatFactsTopic() {
    return TopicBuilder.name(SeatMessages.FACTS).partitions(3).replicas(1).build();
  }

  @Bean
  NewTopic seatCommandsDeadLetterTopic() {
    return TopicBuilder.name(SeatMessages.COMMANDS_DLT).partitions(1).replicas(1).build();
  }
}
