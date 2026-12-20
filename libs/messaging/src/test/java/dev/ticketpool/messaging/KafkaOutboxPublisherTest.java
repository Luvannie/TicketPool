package dev.ticketpool.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class KafkaOutboxPublisherTest {

  @Test
  void publishesToADeclaredTopicAndReturnsAfterTheAck() {
    String topic = TestInfra.newTopic(1);
    KafkaOutboxPublisher publisher = new KafkaOutboxPublisher(TestInfra.newTemplate(), Duration.ofSeconds(5));

    publisher.publish(topic, "k", "v");

    var records = TestInfra.consume(topic, 1, Duration.ZERO);
    assertThat(records).hasSize(1);
    assertThat(records.get(0).key()).isEqualTo("k");
    assertThat(records.get(0).value()).isEqualTo("v");
  }

  @Test
  void refusesATopicThatWasNeverDeclared() {
    KafkaOutboxPublisher publisher = new KafkaOutboxPublisher(TestInfra.newTemplate(), Duration.ofSeconds(8));

    assertThatThrownBy(() -> publisher.publish("never-declared-" + System.nanoTime(), "k", "v"))
        .isInstanceOf(OutboxPublisher.PublishFailedException.class);
  }

  @Test
  void refusesAProducerThatIsNotIdempotent() {
    assertThatThrownBy(() -> new KafkaOutboxPublisher(TestInfra.newTemplate(false), Duration.ofSeconds(5)))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("idempotence");
  }
}
