package dev.ticketpool.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.errors.RecordTooLargeException;
import org.apache.kafka.common.header.internals.RecordHeader;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.listener.KafkaMessageListenerContainer;
import org.springframework.kafka.listener.MessageListener;
import org.springframework.kafka.support.KafkaHeaders;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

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
    listenToRecords(topic, record -> behaviour.apply(calls.incrementAndGet()));
    return calls;
  }

  /** Listener ném lỗi cho bản ghi thỏa fails, trả về khóa của những bản ghi đã xử lý xong. */
  private List<String> listenFailingOn(String topic, Predicate<ConsumerRecord<String, String>> fails, RuntimeException failure) {
    List<String> consumed = new CopyOnWriteArrayList<>();
    listenToRecords(topic, record -> {
      if (fails.test(record)) {
        return failure;
      }
      consumed.add(record.key());
      return null;
    });
    return consumed;
  }

  private void listenToRecords(String topic, Function<ConsumerRecord<String, String>, RuntimeException> behaviour) {
    Map<String, Object> props = new HashMap<>();
    props.put("bootstrap.servers", TestInfra.KAFKA.getBootstrapServers());
    props.put("group.id", "test-" + UUID.randomUUID());
    props.put("auto.offset.reset", "earliest");
    props.put("enable.auto.commit", false);
    props.put("key.deserializer", StringDeserializer.class.getName());
    props.put("value.deserializer", StringDeserializer.class.getName());
    ContainerProperties container = new ContainerProperties(topic);
    container.setMessageListener((MessageListener<String, String>) record -> {
      RuntimeException failure = behaviour.apply(record);
      if (failure != null) {
        throw failure;
      }
    });
    var listener = new KafkaMessageListenerContainer<>(new DefaultKafkaConsumerFactory<String, String>(props), container);
    listener.setCommonErrorHandler(new MessagingConfiguration().kafkaErrorHandler(TestInfra.newTemplate()));
    listener.start();
    containers.add(listener);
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

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final String BIG_KEY = "k-big";
  /** Đo trên broker Testcontainers: với khóa "k-big", producer mặc định nhận giá trị dài nhất này (khóa + giá trị <= 1.048.489 B). */
  private static final int LARGEST_ACCEPTED_VALUE = 1_048_484;
  private static final int OVERSIZED_KEY = 1_048_000;

  private static byte[] header(ConsumerRecord<String, String> record, String name) {
    var header = record.headers().lastHeader(name);
    return header == null ? null : header.value();
  }

  private static String text(ConsumerRecord<String, String> record, String name) {
    byte[] value = header(record, name);
    return value == null ? null : new String(value, StandardCharsets.UTF_8);
  }

  private static int headerBytes(ConsumerRecord<String, String> record) {
    int total = 0;
    for (var header : record.headers()) {
      total += header.key().length() + header.value().length;
    }
    return total;
  }

  private static void assertDegraded(ConsumerRecord<String, String> dead, String topic, String key, int keySize,
      int valueSize, String valuePrefix, Class<? extends Throwable> thrown) {
    assertThat(dead.key()).isEqualTo(key);
    assertThat(dead.value()).hasSizeLessThan(2_000);
    JsonNode body = JSON.readTree(dead.value());
    assertThat(body.get("degraded").asBoolean()).isTrue();
    assertThat(body.get("originalTopic").asString()).isEqualTo(topic);
    assertThat(body.get("originalPartition").asInt()).isZero();
    assertThat(body.get("originalOffset").asLong()).isZero();
    assertThat(body.get("originalKeySize").asInt()).isEqualTo(keySize);
    assertThat(body.get("originalValueSize").asInt()).isEqualTo(valueSize);
    assertThat(body.get("valuePrefix").asString()).isEqualTo(valuePrefix);
    assertThat(text(dead, KafkaHeaders.DLT_ORIGINAL_TOPIC)).isEqualTo(topic);
    assertThat(ByteBuffer.wrap(header(dead, KafkaHeaders.DLT_ORIGINAL_PARTITION)).getInt()).isZero();
    assertThat(ByteBuffer.wrap(header(dead, KafkaHeaders.DLT_ORIGINAL_OFFSET)).getLong()).isZero();
    assertThat(text(dead, KafkaHeaders.DLT_EXCEPTION_CAUSE_FQCN)).isEqualTo(thrown.getName());
    assertThat(text(dead, KafkaHeaders.DLT_EXCEPTION_MESSAGE)).isNotBlank().hasSizeLessThanOrEqualTo(200);
    assertThat(header(dead, KafkaHeaders.DLT_EXCEPTION_STACKTRACE)).as("the stack trace is never copied").isNull();
    assertThat(headerBytes(dead)).isLessThan(2_000);
  }

  @Test
  void theLargestValueTheProducerAcceptsForTheTestKeyIsExactlyTheMeasuredOne() {
    String topic = TestInfra.newTopic(1);

    TestInfra.newTemplate().send(topic, BIG_KEY, "x".repeat(LARGEST_ACCEPTED_VALUE)).join();

    assertThatThrownBy(() -> TestInfra.newTemplate().send(topic, BIG_KEY, "x".repeat(LARGEST_ACCEPTED_VALUE + 1)).join())
        .hasRootCauseInstanceOf(RecordTooLargeException.class);
  }

  @Test
  void aTechnicalFailureOnTheLargestAcceptedRecordIsDeadLetteredAsADegradedRecordAndThePartitionMovesOn() {
    String topic = topicWithDeadLetter();
    List<String> consumed = listenFailingOn(topic, record -> BIG_KEY.equals(record.key()), new IllegalStateException("boom"));

    send(topic, BIG_KEY, "x".repeat(LARGEST_ACCEPTED_VALUE));
    send(topic, "k-next", "payload-next");

    List<ConsumerRecord<String, String>> dead = TestInfra.consume(topic + ".DLT", 1, Duration.ofSeconds(2));
    assertThat(dead).hasSize(1);
    assertDegraded(dead.get(0), topic, BIG_KEY, BIG_KEY.length(), LARGEST_ACCEPTED_VALUE, "x".repeat(500), IllegalStateException.class);
    await().atMost(Duration.ofSeconds(20)).until(() -> consumed.contains("k-next"));
  }

  @Test
  void aMalformedLargestAcceptedRecordIsDeadLetteredAsADegradedRecordAndThePartitionMovesOn() {
    String topic = topicWithDeadLetter();
    List<String> consumed =
        listenFailingOn(topic, record -> BIG_KEY.equals(record.key()), new MalformedMessageException("not an envelope"));

    send(topic, BIG_KEY, "x".repeat(LARGEST_ACCEPTED_VALUE));
    send(topic, "k-next", "payload-next");

    List<ConsumerRecord<String, String>> dead = TestInfra.consume(topic + ".DLT", 1, Duration.ofSeconds(2));
    assertThat(dead).hasSize(1);
    assertDegraded(dead.get(0), topic, BIG_KEY, BIG_KEY.length(), LARGEST_ACCEPTED_VALUE, "x".repeat(500), MalformedMessageException.class);
    await().atMost(Duration.ofSeconds(20)).until(() -> consumed.contains("k-next"));
  }

  @Test
  void aRecordWhoseKeyIsNearTheLimitIsDeadLetteredWithATruncatedKeyAndThePartitionMovesOn() {
    String topic = topicWithDeadLetter();
    List<String> consumed = listenFailingOn(topic, record -> record.key().length() > 1_000, new IllegalStateException("boom"));

    send(topic, "k".repeat(OVERSIZED_KEY), "v");
    send(topic, "k-next", "payload-next");

    List<ConsumerRecord<String, String>> dead = TestInfra.consume(topic + ".DLT", 1, Duration.ofSeconds(2));
    assertThat(dead).hasSize(1);
    assertDegraded(dead.get(0), topic, "k".repeat(100), OVERSIZED_KEY, 1, "v", IllegalStateException.class);
    await().atMost(Duration.ofSeconds(20)).until(() -> consumed.contains("k-next"));
  }

  @Test
  void aRecordWhoseBulkIsInItsOwnHeadersIsDeadLetteredAsADegradedRecordWithoutThemAndThePartitionMovesOn() {
    String topic = topicWithDeadLetter();
    List<String> consumed = listenFailingOn(topic, record -> "k-hdr".equals(record.key()), new IllegalStateException("boom"));

    TestInfra.newTemplate().send(new ProducerRecord<>(topic, null, "k-hdr", "v",
        List.of(new RecordHeader(KafkaHeaders.DLT_ORIGINAL_TOPIC, new byte[1_048_000])))).join();
    send(topic, "k-next", "payload-next");

    List<ConsumerRecord<String, String>> dead = TestInfra.consume(topic + ".DLT", 1, Duration.ofSeconds(2));
    assertThat(dead).hasSize(1);
    assertDegraded(dead.get(0), topic, "k-hdr", 5, 1, "v", IllegalStateException.class);
    await().atMost(Duration.ofSeconds(20)).until(() -> consumed.contains("k-next"));
  }

  @Test
  void aDeadLetterPublishThatFailsForAnotherReasonIsRetriedAndNeverDegraded() {
    String topic = TestInfra.newTopic(1);
    AtomicInteger calls = listen(topic, n -> new IllegalStateException("boom " + n));

    send(topic, "k-outage", "payload-outage");

    await().atMost(Duration.ofSeconds(40)).until(() -> calls.get() >= 5);
    TestInfra.createTopic(topic + ".DLT", 1);

    List<ConsumerRecord<String, String>> dead = TestInfra.consume(topic + ".DLT", 1, Duration.ofSeconds(2));
    assertThat(dead).hasSize(1);
    assertThat(dead.get(0).key()).isEqualTo("k-outage");
    assertThat(dead.get(0).value()).isEqualTo("payload-outage");
  }
}
