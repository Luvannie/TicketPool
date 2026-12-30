package dev.ticketpool.notification;

import dev.ticketpool.messaging.KafkaTestSupport;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.postgresql.PostgreSQLContainer;

@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfig {

  @Bean
  @ServiceConnection
  PostgreSQLContainer postgres() {
    return new PostgreSQLContainer("postgres:17");
  }

  @Bean
  DynamicPropertyRegistrar kafkaBootstrap() {
    return registry -> registry.add("spring.kafka.bootstrap-servers", KafkaTestSupport::bootstrapServers);
  }

  /** booking owns this topic; the main code of notification must not declare it. */
  @Bean
  KafkaAdmin.NewTopics topicOfBooking() {
    return new KafkaAdmin.NewTopics(TopicBuilder.name("booking.events").partitions(3).replicas(1).build());
  }
}
