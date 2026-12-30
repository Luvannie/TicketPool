package dev.ticketpool.notification;

import static org.awaitility.Awaitility.await;

import java.time.Duration;
import java.util.Map;
import org.apache.kafka.clients.admin.Admin;

final class KafkaGroup {

  private KafkaGroup() {}

  /** With auto-offset-reset=latest a record sent before the position is fixed is lost, so tests wait for all three commits. */
  static void awaitCommitted(String bootstrapServers) {
    try (Admin admin = Admin.create(Map.of("bootstrap.servers", bootstrapServers))) {
      await().atMost(Duration.ofSeconds(60)).ignoreExceptions().until(() ->
          admin.listConsumerGroupOffsets("notification").partitionsToOffsetAndMetadata().get().size() == 3);
    }
  }
}
