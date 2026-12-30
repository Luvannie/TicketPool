package dev.ticketpool.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.zaxxer.hikari.HikariDataSource;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.testcontainers.kafka.KafkaContainer;

/** Its own broker per test: on the shared one the group already has offsets. The application is the real one. */
class StartOffsetTest extends NotificationIntegrationTest {

  private KafkaContainer broker;

  @BeforeEach
  void startBroker() throws Exception {
    broker = new KafkaContainer("apache/kafka:3.9.1").withEnv("KAFKA_AUTO_CREATE_TOPICS_ENABLE", "false");
    broker.start();
    try (Admin admin = Admin.create(Map.of("bootstrap.servers", broker.getBootstrapServers()))) {
      admin.createTopics(List.of(new NewTopic(EventJson.TOPIC, 3, (short) 1))).all().get();
    }
  }

  @AfterEach
  void stopBroker() {
    broker.stop();
  }

  private ConfigurableApplicationContext start() throws Exception {
    HikariDataSource db = jdbc.getDataSource().unwrap(HikariDataSource.class);
    ConfigurableApplicationContext app = new SpringApplicationBuilder(NotificationApplication.class).run(
        "--server.port=0", "--notification.delivery.enabled=false", "--spring.kafka.bootstrap-servers=" + broker.getBootstrapServers(),
        "--spring.datasource.url=" + db.getJdbcUrl(), "--spring.datasource.username=" + db.getUsername(), "--spring.datasource.password=" + db.getPassword());
    var container = app.getBean(KafkaListenerEndpointRegistry.class).getListenerContainer("notification-events");
    await().atMost(Duration.ofSeconds(60)).until(() -> container.getAssignedPartitions() != null && container.getAssignedPartitions().size() == 3);
    return app;
  }

  private void sendConfirmed(UUID bookingId, UUID key) throws Exception {
    Map<String, Object> props = Map.of("bootstrap.servers", broker.getBootstrapServers(),
        "key.serializer", StringSerializer.class.getName(), "value.serializer", StringSerializer.class.getName());
    try (KafkaProducer<String, String> producer = new KafkaProducer<>(props)) {
      producer.send(new ProducerRecord<>(EventJson.TOPIC, key.toString(), EventJson.confirmed(UUID.randomUUID(), bookingId, "\"alice@example.test\""))).get();
    }
  }

  private List<UUID> bookings() {
    return jdbc.queryForList("select booking_id from notification", UUID.class);
  }

  /** The old and the fresh record share a record key, so a partition: once the fresh one is stored, the old one was passed over. */
  @Test
  void theFirstStartDoesNotMailBookingsOfThePast() throws Exception {
    UUID old = UUID.randomUUID();
    UUID fresh = UUID.randomUUID();
    sendConfirmed(old, old);
    try (var app = start()) {
      KafkaGroup.awaitCommitted(broker.getBootstrapServers());
      sendConfirmed(fresh, old);
      await().atMost(Duration.ofSeconds(30)).until(() -> bookings().contains(fresh));
      assertThat(bookings()).containsExactly(fresh);
    }
  }

  @Test
  void aBookingConfirmedWhileTheServiceIsDownIsMailedOnceEvenIfTheGroupNeverSawTraffic() throws Exception {
    try (var app = start()) {
      KafkaGroup.awaitCommitted(broker.getBootstrapServers());
    }
    UUID missed = UUID.randomUUID();
    sendConfirmed(missed, missed);
    try (var app = start()) {
      await().atMost(Duration.ofSeconds(30)).until(() -> !bookings().isEmpty());
      assertThat(bookings()).containsExactly(missed);
    }
  }
}
