package dev.ticketpool.realtime.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import dev.ticketpool.messaging.KafkaTestSupport;
import dev.ticketpool.realtime.app.NotReadyException;
import dev.ticketpool.realtime.app.SeatStatus;
import dev.ticketpool.realtime.app.StreamEvent;
import dev.ticketpool.realtime.app.StreamHub;
import dev.ticketpool.realtime.app.Subscription;
import dev.ticketpool.realtime.messaging.FactConsumer;
import dev.ticketpool.realtime.messaging.FactJson;
import dev.ticketpool.realtime.messaging.RealtimeMessages;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.atomic.AtomicReference;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.errors.TopicExistsException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Ứng dụng thật: bean FactConsumer đọc seat-inventory.facts của broker test và đẩy vào bean StreamHub. */
@SpringBootTest
@Timeout(120)
class KafkaConsumerConfigTest {

  @DynamicPropertySource
  static void kafka(DynamicPropertyRegistry registry) throws Exception {
    try (Admin admin = KafkaTestSupport.admin()) {
      admin.createTopics(List.of(new NewTopic(RealtimeMessages.FACTS, 3, (short) 1))).all().get();
    } catch (ExecutionException e) {
      if (!(e.getCause() instanceof TopicExistsException)) {
        throw e;
      }
    }
    registry.add("spring.kafka.bootstrap-servers", KafkaTestSupport::bootstrapServers);
  }

  @Autowired StreamHub hub;
  @Autowired FactConsumer consumer;

  @Test
  void theConsumerBeanFeedsTheHubBeanFromTheRealTopic() throws Exception {
    UUID event = UUID.randomUUID();
    AtomicReference<Subscription> subscription = new AtomicReference<>();
    await().atMost(Duration.ofSeconds(30)).ignoreException(NotReadyException.class).until(() -> {
      subscription.set(hub.subscribe(event, "user", Instant.now().plusSeconds(600)));
      return true;
    });

    KafkaTestSupport.send(RealtimeMessages.FACTS, event.toString(), FactJson.fact("SeatsReleased", event, List.of("C:4:15"), 6342, "RELEASED"));

    Optional<StreamEvent> seen = subscription.get().next(Duration.ofSeconds(15));
    assertThat(seen).isPresent();
    StreamEvent.Seats seats = (StreamEvent.Seats) seen.get();
    assertThat(seats.change().status()).isEqualTo(SeatStatus.AVAILABLE);
    assertThat(seats.change().seats()).containsExactly("C:4:15");
    assertThat(seats.change().reason()).isEqualTo("RELEASED");
    assertThat(consumer.isRunning()).isTrue();
    assertThat(consumer.getPhase()).isEqualTo(FactConsumer.PHASE);
  }
}
