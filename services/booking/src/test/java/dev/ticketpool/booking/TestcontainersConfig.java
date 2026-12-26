package dev.ticketpool.booking;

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

  /** Mọi context test dùng chung một broker Kafka thật; không có dòng này context sẽ chờ localhost:9092. */
  @Bean
  DynamicPropertyRegistrar kafkaBootstrap() {
    return registry -> registry.add("spring.kafka.bootstrap-servers", KafkaTestSupport::bootstrapServers);
  }

  /**
   * Broker test không tự tạo topic (như Compose). Relay chạy trong mọi context test và chặn tối đa max.block.ms = 5 s ở mỗi lần
   * gửi tới một topic chưa có, giữ transaction của nó (và khóa của truncate trong BeforeEach): E18 của kế hoạch. Task 4 chuyển
   * booking.events sang BookingTopicsConfig của mã chính và bỏ nó khỏi đây.
   */
  @Bean
  KafkaAdmin.NewTopics topicsOfThePeersAndOfBooking() {
    return new KafkaAdmin.NewTopics(
        TopicBuilder.name("seat-inventory.commands").partitions(1).replicas(1).build(),
        TopicBuilder.name("seat-inventory.replies").partitions(1).replicas(1).build(),
        TopicBuilder.name("payment.commands").partitions(1).replicas(1).build(),
        TopicBuilder.name("payment.replies").partitions(1).replicas(1).build(),
        TopicBuilder.name("booking.events").partitions(1).replicas(1).build());
  }
}
