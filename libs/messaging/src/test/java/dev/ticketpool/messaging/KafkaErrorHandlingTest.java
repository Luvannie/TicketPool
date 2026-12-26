package dev.ticketpool.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntFunction;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.listener.KafkaMessageListenerContainer;
import org.springframework.kafka.listener.MessageListener;

/** Kafka thật: handler lỗi dùng chung của mọi service (ADR 0006 mục 7, ADR 0008 mục 8). Đếm số lần listener được gọi. */
class KafkaErrorHandlingTest {

  private final List<KafkaMessageListenerContainer<String, String>> containers = new ArrayList<>();

  @AfterEach
  void stopContainers() {
    containers.forEach(KafkaMessageListenerContainer::stop);
  }

  /** Listener ghi nhận mỗi lần được gọi; behaviour(n) có thể ném lỗi ở lần gọi thứ n (từ 1). */
  private AtomicInteger listen(String topic, IntFunction<RuntimeException> behaviour) {
    AtomicInteger calls = new AtomicInteger();
    Map<String, Object> props = new HashMap<>();
    props.put("bootstrap.servers", TestInfra.KAFKA.getBootstrapServers());
    props.put("group.id", "test-" + UUID.randomUUID());
    props.put("auto.offset.reset", "earliest");
    props.put("enable.auto.commit", false);
    props.put("key.deserializer", StringDeserializer.class.getName());
    props.put("value.deserializer", StringDeserializer.class.getName());
    ContainerProperties container = new ContainerProperties(topic);
    container.setMessageListener((MessageListener<String, String>) record -> {
      RuntimeException failure = behaviour.apply(calls.incrementAndGet());
      if (failure != null) {
        throw failure;
      }
    });
    var listener = new KafkaMessageListenerContainer<>(new DefaultKafkaConsumerFactory<String, String>(props), container);
    listener.setCommonErrorHandler(new MessagingConfiguration().kafkaErrorHandler(TestInfra.newTemplate()));
    listener.start();
    containers.add(listener);
    return calls;
  }

  private static String topicWithDeadLetter() {
    String topic = TestInfra.newTopic(1);
    TestInfra.createTopic(topic + ".DLT", 1);
    return topic;
  }

  private static void send(String topic, String key, String value) {
    TestInfra.newTemplate().send(topic, key, value).join();
  }

  @Test
  void aTechnicalFailureIsAttemptedThreeTimesThenDeadLettered() {
    String topic = topicWithDeadLetter();
    AtomicInteger calls = listen(topic, n -> new IllegalStateException("boom " + n));

    send(topic, "k-1", "payload-1");

    List<ConsumerRecord<String, String>> dead = TestInfra.consume(topic + ".DLT", 1, Duration.ofSeconds(3));
    assertThat(dead).hasSize(1);
    assertThat(dead.get(0).key()).isEqualTo("k-1");
    assertThat(dead.get(0).value()).isEqualTo("payload-1");
    assertThat(calls).hasValue(3);
  }

  @Test
  void aMalformedMessageIsAttemptedOnceThenDeadLettered() {
    String topic = topicWithDeadLetter();
    AtomicInteger calls = listen(topic, n -> new MalformedMessageException("not an envelope"));

    send(topic, "k-2", "payload-2");

    List<ConsumerRecord<String, String>> dead = TestInfra.consume(topic + ".DLT", 1, Duration.ofSeconds(3));
    assertThat(dead).hasSize(1);
    assertThat(dead.get(0).value()).isEqualTo("payload-2");
    assertThat(calls).hasValue(1);
  }

  @Test
  void aFailureThatClearsOnTheSecondAttemptNeverReachesTheDeadLetterTopic() {
    String topic = topicWithDeadLetter();
    AtomicInteger calls = listen(topic, n -> n == 1 ? new IllegalStateException("first attempt fails") : null);

    send(topic, "k-3", "payload-3");

    await().atMost(Duration.ofSeconds(20)).until(() -> calls.get() >= 2);
    assertThat(TestInfra.consume(topic + ".DLT", 0, Duration.ofSeconds(4))).isEmpty();
    assertThat(calls).hasValue(2);
  }
}
