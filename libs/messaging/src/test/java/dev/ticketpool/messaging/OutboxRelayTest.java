package dev.ticketpool.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OutboxRelayTest {

  private final EnvelopeCodec codec = new EnvelopeCodec();
  private final OutboxWriter writer = new OutboxWriter(TestInfra.JDBC, codec, Clock.systemUTC());

  /** Ghi sẵn trong bộ nhớ, có thể làm hỏng lần gửi thứ failAt (đếm từ 1). */
  private static final class Recording implements OutboxPublisher {
    final List<String> values = new ArrayList<>();
    final int failAt;

    Recording(int failAt) {
      this.failAt = failAt;
    }

    @Override
    public void publish(String topic, String key, String value) {
      if (values.size() + 1 == failAt) {
        throw new PublishFailedException("broker down", new RuntimeException());
      }
      values.add(value);
    }
  }

  @BeforeEach
  void clean() {
    TestInfra.resetTables();
  }

  private void write(String topic, String key, int n) {
    TestInfra.TX.executeWithoutResult(s -> writer.write(topic, "Evt", key, Map.of("n", n), null));
  }

  private OutboxRelay relay(OutboxPublisher publisher, int batch) {
    return new OutboxRelay(TestInfra.JDBC, TestInfra.TX, publisher, batch);
  }

  private int unsent() {
    return TestInfra.JDBC.sql("select count(*) from outbox where sent_at is null").query(Integer.class).single();
  }

  private int payloadN(String value) {
    return codec.read(value).payload().get("n").asInt();
  }

  @Test
  void publishesInIdOrderAndMarksRowsSent() {
    for (int i = 1; i <= 5; i++) {
      write("t", "k", i);
    }
    Recording publisher = new Recording(0);

    int sent = relay(publisher, 100).relayOnce();

    assertThat(sent).isEqualTo(5);
    assertThat(publisher.values.stream().map(this::payloadN)).containsExactly(1, 2, 3, 4, 5);
    assertThat(unsent()).isZero();
    assertThat(relay(publisher, 100).relayOnce()).isZero();
  }

  @Test
  void stopsAtTheFirstFailureAndMarksOnlyWhatWasAcked() {
    for (int i = 1; i <= 5; i++) {
      write("t", "k", i);
    }
    Recording failing = new Recording(3);

    int sent = relay(failing, 100).relayOnce();

    assertThat(sent).isEqualTo(2);
    assertThat(failing.values.stream().map(this::payloadN)).containsExactly(1, 2);
    assertThat(unsent()).isEqualTo(3);

    Recording healthy = new Recording(0);
    assertThat(relay(healthy, 100).relayOnce()).isEqualTo(3);
    assertThat(healthy.values.stream().map(this::payloadN)).containsExactly(3, 4, 5);
  }

  @Test
  void skipsTheTickWhileAnotherSessionHoldsTheAdvisoryLock() throws Exception {
    write("t", "k", 1);
    Recording publisher = new Recording(0);
    try (Connection other = TestInfra.dataSource().getConnection()) {
      other.setAutoCommit(false);
      try (var st = other.createStatement()) {
        st.execute("select pg_advisory_xact_lock(" + OutboxRelay.LOCK_KEY + ")");
      }

      assertThat(relay(publisher, 100).relayOnce()).isZero();
      assertThat(publisher.values).isEmpty();
      other.commit();
    }

    assertThat(relay(publisher, 100).relayOnce()).isEqualTo(1);
  }

  @Test
  void rowsCommittedBeforeACrashAreSentAfterTheRelayRestarts() {
    String topic = TestInfra.newTopic(1);
    for (int i = 1; i <= 10; i++) {
      write(topic, "k", i);
    }
    assertThat(unsent()).isEqualTo(10);

    OutboxPublisher publisher = new KafkaOutboxPublisher(TestInfra.newTemplate(), Duration.ofSeconds(5));
    OutboxRelayLoop restarted = new OutboxRelayLoop(relay(publisher, 100), Duration.ofMillis(50));
    restarted.start();
    try {
      Awaitility.await().atMost(Duration.ofSeconds(20)).until(() -> unsent() == 0);
    } finally {
      restarted.stop();
    }

    List<ConsumerRecord<String, String>> records = TestInfra.consume(topic, 10, Duration.ofSeconds(1));
    assertThat(records.stream().map(r -> payloadN(r.value()))).containsExactly(1, 2, 3, 4, 5, 6, 7, 8, 9, 10);
  }

  @Test
  void aLostAckCausesAResendWithTheSameMessageId() {
    String topic = TestInfra.newTopic(1);
    for (int i = 1; i <= 3; i++) {
      write(topic, "k", i);
    }
    OutboxPublisher real = new KafkaOutboxPublisher(TestInfra.newTemplate(), Duration.ofSeconds(5));
    AtomicInteger calls = new AtomicInteger();
    OutboxPublisher losesTheAckOnce = (t, k, v) -> {
      real.publish(t, k, v);
      if (calls.incrementAndGet() == 2) {
        throw new OutboxPublisher.PublishFailedException("ack lost after the broker stored the record", new RuntimeException());
      }
    };

    assertThat(relay(losesTheAckOnce, 100).relayOnce()).isEqualTo(1);
    assertThat(relay(losesTheAckOnce, 100).relayOnce()).isEqualTo(2);

    List<ConsumerRecord<String, String>> records = TestInfra.consume(topic, 4, Duration.ofSeconds(1));
    List<UUID> ids = records.stream().map(r -> codec.read(r.value()).messageId()).toList();
    assertThat(ids).hasSize(4);
    assertThat(new HashSet<>(ids)).hasSize(3);
    assertThat(unsent()).isZero();
  }

  @Test
  void twoRelaysRacingPublishEveryMessageExactlyOnceAndKeepPerKeyOrder() {
    String topic = TestInfra.newTopic(3);
    int keys = 5;
    int perKey = 30;
    for (int n = 1; n <= perKey; n++) {
      for (int k = 0; k < keys; k++) {
        write(topic, "key-" + k, n);
      }
    }
    OutboxRelay a = relay(new KafkaOutboxPublisher(TestInfra.newTemplate(), Duration.ofSeconds(5)), 20);
    OutboxRelay b = relay(new KafkaOutboxPublisher(TestInfra.newTemplate(), Duration.ofSeconds(5)), 20);

    CompletableFuture<Void> ra = CompletableFuture.runAsync(() -> drain(a));
    CompletableFuture<Void> rb = CompletableFuture.runAsync(() -> drain(b));
    CompletableFuture.allOf(ra, rb).join();

    List<ConsumerRecord<String, String>> records = TestInfra.consume(topic, keys * perKey, Duration.ofSeconds(2));
    Set<UUID> ids = new HashSet<>();
    Map<String, Integer> lastSeen = new HashMap<>();
    for (ConsumerRecord<String, String> r : records) {
      ids.add(codec.read(r.value()).messageId());
      int n = payloadN(r.value());
      assertThat(n).as("per-key order for " + r.key()).isGreaterThan(lastSeen.getOrDefault(r.key(), 0));
      lastSeen.put(r.key(), n);
    }
    assertThat(records).hasSize(keys * perKey);
    assertThat(ids).hasSize(keys * perKey);
  }

  @Test
  void aRowCommittedWithALowerIdWhileTheBatchIsInFlightIsNotMarkedSent() throws Exception {
    CountDownLatch inserted = new CountDownLatch(1);
    CountDownLatch mayCommit = new CountDownLatch(1);
    CompletableFuture<Void> slow = CompletableFuture.runAsync(() -> TestInfra.TX.executeWithoutResult(s -> {
      writer.write("t", "Evt", "k", Map.of("n", 1), null);
      inserted.countDown();
      try {
        mayCommit.await(30, TimeUnit.SECONDS);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      }
    }));
    assertThat(inserted.await(30, TimeUnit.SECONDS)).isTrue();
    write("t", "k", 2);

    Recording inner = new Recording(0);
    OutboxPublisher commitsTheLowerIdMidBatch = (t, k, v) -> {
      inner.publish(t, k, v);
      mayCommit.countDown();
      slow.join();
    };

    assertThat(relay(commitsTheLowerIdMidBatch, 100).relayOnce()).isEqualTo(1);
    assertThat(inner.values.stream().map(this::payloadN)).containsExactly(2);
    assertThat(unsent()).isEqualTo(1);

    Recording next = new Recording(0);
    assertThat(relay(next, 100).relayOnce()).isEqualTo(1);
    assertThat(next.values.stream().map(this::payloadN)).containsExactly(1);
  }

  private void drain(OutboxRelay relay) {
    long deadline = System.nanoTime() + Duration.ofSeconds(60).toNanos();
    while (unsent() > 0 && System.nanoTime() < deadline) {
      relay.relayOnce();
    }
  }
}
