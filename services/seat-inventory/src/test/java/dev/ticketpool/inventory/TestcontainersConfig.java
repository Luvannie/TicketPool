package dev.ticketpool.inventory;

import dev.ticketpool.messaging.KafkaTestSupport;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.postgresql.PostgreSQLContainer;

@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfig {

  @Bean
  @ServiceConnection
  PostgreSQLContainer postgres() {
    return new PostgreSQLContainer("postgres:17");
  }

  /** Mọi context test dùng chung một broker Kafka thật; không có dòng này context sẽ chờ localhost:9092. */
  @Bean
  DynamicPropertyRegistrar kafkaBootstrap() {
    return registry -> registry.add("spring.kafka.bootstrap-servers", KafkaTestSupport::bootstrapServers);
  }
}
