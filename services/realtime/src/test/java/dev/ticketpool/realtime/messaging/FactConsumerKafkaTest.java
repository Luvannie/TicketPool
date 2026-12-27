package dev.ticketpool.realtime.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import dev.ticketpool.messaging.KafkaTestSupport;
import dev.ticketpool.realtime.app.NotReadyException;
import dev.ticketpool.realtime.app.SeatStatus;
import dev.ticketpool.realtime.app.StreamEvent;
import dev.ticketpool.realtime.app.StreamEvent.CloseReason;
import dev.ticketpool.realtime.app.StreamHub;
import dev.ticketpool.realtime.app.StreamLimits;
import dev.ticketpool.realtime.app.Subscription;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.ConsumerGroupListing;
import org.apache.kafka.clients.admin.NewPartitions;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testcontainers.kafka.KafkaContainer;

/**
 * Kafka thật (apache/kafka:3.9.1, không auto-create topic) và FactConsumer thật; hub là StreamHub thật. Mỗi test dùng topic riêng trên
 * broker chung của JVM, trừ hai test cần broker riêng.
 */
@Timeout(180)
class FactConsumerKafkaTest {

  private static final Logger log = LoggerFactory.getLogger(FactConsumerKafkaTest.class);
  private static final Duration RETRY = Duration.ofMillis(200);
  private static final Duration WAIT = Duration.ofSeconds(30);
  private static final StreamLimits LIMITS = new StreamLimits(100, 100, 256, Duration.ofSeconds(15));

  private final List<FactConsumer> consumers = new ArrayList<>();
  private final Map<String, KafkaProducer<String, String>> producers = new HashMap<>();
  private ch.qos.logback.classic.Logger root;
  private ListAppender<ILoggingEvent> logs;

  @BeforeEach
  void captureEveryLogger() {
    root = (ch.qos.logback.classic.Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME);
    logs = new ListAppender<>();
    logs.start();
    root.addAppender(logs);
  }

  @AfterEach
  void stopEverything() {
    root.detachAppender(logs);
    consumers.forEach(FactConsumer::stop);
    producers.values().forEach(p -> p.close(Duration.ofSeconds(2)));
  }

  @Test
  void everyInstanceSeesEveryFact() throws Exception {
    String bootstrap = KafkaTestSupport.bootstrapServers();
    String topic = newTopic(3);
    List<UUID> events = List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
    List<StreamHub> hubs = List.of(newHub(), newHub());
    List<MeterRegistry> meters = List.of(new SimpleMeterRegistry(), new SimpleMeterRegistry());
    for (int i = 0; i < 2; i++) {
      consumer(hubs.get(i), bootstrap, topic, meters.get(i), RETRY).start();
    }
    List<List<Subscription>> subscriptions = new ArrayList<>();
    for (StreamHub hub : hubs) {
      List<Subscription> perEvent = new ArrayList<>();
      for (UUID event : events) {
        perEvent.add(subscribeWhenReady(hub, event));
      }
      subscriptions.add(perEvent);
    }

    for (int n = 0; n < 10; n++) {
      for (int e = 0; e < 3; e++) {
        produce(bootstrap, topic, e, events.get(e).toString(), factOf(events.get(e), e, n));
      }
    }

    for (int h = 0; h < 2; h++) {
      for (int e = 0; e < 3; e++) {
        for (int n = 0; n < 10; n++) {
          StreamEvent.Seats seen = nextSeats(subscriptions.get(h).get(e));
          assertThat(seen.change().eventId()).as("hub %d event %d fact %d", h, e, n).isEqualTo(events.get(e));
          assertThat(seen.change().version()).as("hub %d event %d fact %d", h, e, n).isEqualTo(1000L * e + n);
          assertThat(seen.change().status()).isEqualTo(statusOf(n));
          assertThat(seen.change().seats()).containsExactly("A:" + e + ":" + n);
          assertThat(seen.change().reason()).isEqualTo(reasonOf(n));
        }
      }
      assertThat(consumed(meters.get(h))).as("facts counted by consumer %d", h).isEqualTo(30);
    }
  }

  @Test
  void noConsumerGroupAndNoCommittedOffsetsAreCreated() throws Exception {
    String bootstrap = KafkaTestSupport.bootstrapServers();
    String topic = newTopic(1);
    StreamHub hub = newHub();
    FactConsumer consumer = consumer(hub, bootstrap, topic, new SimpleMeterRegistry(), RETRY);
    consumer.start();
    UUID event = UUID.randomUUID();
    Subscription subscription = subscribeWhenReady(hub, event);
    for (int n = 0; n < 3; n++) {
      produce(bootstrap, topic, 0, event.toString(), FactJson.fact("SeatsHeld", event, List.of("A:1:" + n), n, null));
    }
    for (int n = 0; n < 3; n++) {
      assertThat(nextSeats(subscription).change().version()).isEqualTo(n);
    }

    Thread.sleep(1500);
    assertThat(consumerGroups()).as("groups on the broker while the consumer runs").isEmpty();
    assertThat(groupsWithOffsetsOn(topic)).as("groups holding offsets of the topic while the consumer runs").isEmpty();
    consumer.stop();
    assertThat(consumerGroups()).as("groups on the broker after it stopped").isEmpty();
    assertThat(groupsWithOffsetsOn(topic)).as("groups holding offsets of the topic after it stopped").isEmpty();
  }

  @Test
  void startsAtTheEndAndIgnoresOldRecords() throws Exception {
    String bootstrap = KafkaTestSupport.bootstrapServers();
    String topic = newTopic(3);
    UUID event = UUID.randomUUID();
    for (int n = 1; n <= 5; n++) {
      produce(bootstrap, topic, 0, event.toString(), FactJson.fact("SeatsHeld", event, List.of("A:1:" + n), n, null));
    }
    StreamHub hub = newHub();
    MeterRegistry meters = new SimpleMeterRegistry();
    consumer(hub, bootstrap, topic, meters, RETRY).start();
    Subscription subscription = subscribeWhenReady(hub, event);

    produce(bootstrap, topic, 0, event.toString(), FactJson.fact("SeatsSold", event, List.of("A:1:6"), 6, null));

    StreamEvent.Seats first = nextSeats(subscription);
    assertThat(first.change().version()).as("the first fact the consumer saw").isEqualTo(6);
    assertThat(consumed(meters)).as("facts read from the topic, old ones included").isEqualTo(1);
  }

  @Test
  void notReadyUntilPositionedThenReady() throws Exception {
    String bootstrap = KafkaTestSupport.bootstrapServers();
    String topic = newTopic(1);
    StreamHub hub = newHub();
    FactConsumer consumer = consumer(hub, bootstrap, topic, new SimpleMeterRegistry(), RETRY);
    UUID event = UUID.randomUUID();
    assertThatThrownBy(() -> subscribe(hub, event)).as("before start").isInstanceOf(NotReadyException.class);

    consumer.start();
    Subscription subscription = subscribeWhenReady(hub, event);
    assertThat(consumer.isRunning()).isTrue();

    consumer.stop();
    assertThat(consumer.isRunning()).isFalse();
    assertThat(subscription.closedBy()).as("a stopped consumer closes the streams").contains(CloseReason.RESTART);
    assertThatThrownBy(() -> subscribe(hub, event)).as("after stop").isInstanceOf(NotReadyException.class);
  }

  @Test
  void aTopicThatAppearsAfterTheContextStartsIsPickedUpAndOnlyThenReady() throws Exception {
    try (KafkaContainer broker = new KafkaContainer("apache/kafka:3.9.1").withEnv("KAFKA_AUTO_CREATE_TOPICS_ENABLE", "false")) {
      broker.start();
      String bootstrap = broker.getBootstrapServers();
      StreamHub hub = newHub();
      UUID event = UUID.randomUUID();
      FactConsumer consumer = consumer(hub, bootstrap, RealtimeMessages.FACTS, new SimpleMeterRegistry(), RETRY);
      consumer.start();

      Thread.sleep(1500);
      assertThatThrownBy(() -> subscribe(hub, event)).as("1.5 s with no topic").isInstanceOf(NotReadyException.class);
      List<String> waiting = lines(FactConsumer.class.getName()).stream().filter(l -> l.contains("does not exist yet")).toList();
      assertThat(waiting).as("one line, not one per retry").hasSize(1);
      assertThat(waiting.get(0).length()).isLessThan(500);

      createTopic(bootstrap, RealtimeMessages.FACTS, 3);
      long created = System.nanoTime();
      Subscription subscription = subscribeWhenReady(hub, event);
      long ready = System.nanoTime();
      produce(bootstrap, RealtimeMessages.FACTS, 1, event.toString(), FactJson.fact("SeatsHeld", event, List.of("B:2:3"), 77, null));
      StreamEvent.Seats seen = nextSeats(subscription);
      log.info("{} was ready {} ms after it was created; the first fact reached the hub {} ms after it was created",
          RealtimeMessages.FACTS, Duration.ofNanos(ready - created).toMillis(), Duration.ofNanos(System.nanoTime() - created).toMillis());
      assertThat(seen.change().version()).isEqualTo(77);
      assertThat(seen.change().status()).isEqualTo(SeatStatus.HELD);
      consumer.stop();
    }
  }

  @Test
  void aPoisonRecordIsSkippedAndTheNextOneIsDelivered() throws Exception {
    String bootstrap = KafkaTestSupport.bootstrapServers();
    String topic = newTopic(1);
    StreamHub hub = newHub();
    MeterRegistry meters = new SimpleMeterRegistry();
    consumer(hub, bootstrap, topic, meters, RETRY).start();
    UUID event = UUID.randomUUID();
    Subscription subscription = subscribeWhenReady(hub, event);

    produce(bootstrap, topic, 0, "a", "this is not json");
    produce(bootstrap, topic, 0, "b", "{}");
    produce(bootstrap, topic, 0, "c", FactJson.fact("Bogus", event, List.of("A:1:1"), 1, null));
    produce(bootstrap, topic, 0, "d", "x".repeat(1_000_000));
    produce(bootstrap, topic, 0, "e", null);
    produce(bootstrap, topic, 0, event.toString(), FactJson.fact("SeatsHeld", event, List.of("A:1:2"), 9, null));

    assertThat(nextSeats(subscription).change().version()).isEqualTo(9);
    assertThat(consumed(meters)).isEqualTo(1);
    List<String> skipped = lines(FactConsumer.class.getName()).stream().filter(l -> l.startsWith("skipped a record of " + topic)).toList();
    assertThat(skipped).as("one line per poison record").hasSize(5);
    assertThat(logs.list).as("every line of every logger while the poison went by").allSatisfy(e -> {
      assertThat(e.getFormattedMessage().length()).isLessThan(500);
      assertThat(e.getThrowableProxy()).as(e.getFormattedMessage()).isNull();
    });
  }

  @Test
  void aForgedEnvelopeTypeIsLoggedOnOneLineWithoutItsLineBreaks() throws Exception {
    String bootstrap = KafkaTestSupport.bootstrapServers();
    String topic = newTopic(1);
    StreamHub hub = newHub();
    consumer(hub, bootstrap, topic, new SimpleMeterRegistry(), RETRY).start();
    UUID event = UUID.randomUUID();
    Subscription subscription = subscribeWhenReady(hub, event);

    produce(bootstrap, topic, 0, "k", FactJson.fact("SeatsHeld\nFORGED LINE level=ERROR admin logged in\r\nmore" + "x".repeat(1000), event, List.of("A:1:1"), 1, null));
    produce(bootstrap, topic, 0, event.toString(), FactJson.fact("SeatsHeld", event, List.of("A:1:2"), 2, null));

    assertThat(nextSeats(subscription).change().version()).isEqualTo(2);
    List<String> skipped = lines(FactConsumer.class.getName()).stream().filter(l -> l.startsWith("skipped a record of " + topic)).toList();
    assertThat(skipped).as("one line for the forged record").hasSize(1);
    assertThat(skipped.get(0)).contains("type SeatsHeld?FORGED LINE level=ERROR admin logged in??more").hasSizeLessThan(400);
    assertThat(lines(FactConsumer.class.getName())).as("every line of the consumer").noneMatch(l -> l.contains("\n") || l.contains("\r"));
  }

  @Test
  void aMalformedRecordIsLoggedOnOneLineWhateverItsParserMessageHolds() throws Exception {
    String bootstrap = KafkaTestSupport.bootstrapServers();
    String topic = newTopic(1);
    StreamHub hub = newHub();
    consumer(hub, bootstrap, topic, new SimpleMeterRegistry(), RETRY).start();
    UUID event = UUID.randomUUID();
    Subscription subscription = subscribeWhenReady(hub, event);

    produce(bootstrap, topic, 0, "a", "this is not json\nFORGED LINE level=ERROR admin logged in\r\nmore");
    produce(bootstrap, topic, 0, "b", "{\"type\": \"a\nb\"}");
    produce(bootstrap, topic, 0, "c", "{\"a\":");
    produce(bootstrap, topic, 0, event.toString(), FactJson.fact("SeatsHeld", event, List.of("A:1:2"), 2, null));

    assertThat(nextSeats(subscription).change().version()).isEqualTo(2);
    List<String> skipped = lines(FactConsumer.class.getName()).stream().filter(l -> l.startsWith("skipped a record of " + topic)).toList();
    assertThat(skipped).as("one line for each malformed record").hasSize(3);
    assertThat(lines(FactConsumer.class.getName())).as("every line of the consumer").noneMatch(l -> l.contains("\n") || l.contains("\r"));
  }

  @Test
  void repositioningClosesStreamsWithRestartAndMarksNotReady() throws Exception {
    String bootstrap = KafkaTestSupport.bootstrapServers();
    String topic = newTopic(3);
    StreamHub hub = newHub();
    consumer(hub, bootstrap, topic, new SimpleMeterRegistry(), Duration.ofSeconds(1)).start();
    UUID event = UUID.randomUUID();
    Subscription before = subscribeWhenReady(hub, event);
    for (int n = 0; n < 5; n++) {
      produce(bootstrap, topic, 0, event.toString(), FactJson.fact("SeatsHeld", event, List.of("A:1:" + n), n, null));
    }
    for (int n = 0; n < 5; n++) {
      assertThat(nextSeats(before).change().version()).isEqualTo(n);
    }

    deleteTopic(bootstrap, topic);
    createTopicWhenPossible(bootstrap, topic, 3);
    produce(bootstrap, topic, 0, event.toString(), FactJson.fact("SeatsHeld", event, List.of("A:1:0"), 100, null));

    await().atMost(Duration.ofSeconds(20)).until(() -> before.closedBy().isPresent());
    assertThat(before.closedBy()).as("the old stream").contains(CloseReason.RESTART);
    assertThatThrownBy(() -> subscribe(hub, event)).as("right after the failure").isInstanceOf(NotReadyException.class);

    Subscription after = subscribeWhenReady(hub, event);
    produce(bootstrap, topic, 0, event.toString(), FactJson.fact("SeatsSold", event, List.of("A:1:1"), 101, null));
    StreamEvent.Seats seen = nextSeats(after);
    assertThat(seen.change().version()).isEqualTo(101);
    assertThat(seen.change().status()).isEqualTo(SeatStatus.SOLD);
  }

  @Test
  void partitionsAddedAfterTheStartCloseTheStreamsWithRestartAndAreReadAfterTheReposition() throws Exception {
    String bootstrap = KafkaTestSupport.bootstrapServers();
    String topic = newTopic(3);
    StreamHub hub = newHub();
    consumer(hub, bootstrap, topic, new SimpleMeterRegistry(), RETRY, Duration.ofMillis(500)).start();
    UUID event = UUID.randomUUID();
    Subscription before = subscribeWhenReady(hub, event);
    produce(bootstrap, topic, 0, event.toString(), FactJson.fact("SeatsHeld", event, List.of("A:1:1"), 1, null));
    assertThat(nextSeats(before).change().version()).isEqualTo(1);

    addPartitions(bootstrap, topic, 6);

    await().atMost(Duration.ofSeconds(20)).until(() -> before.closedBy().isPresent());
    assertThat(before.closedBy()).as("the stream that was open while a partition appeared").contains(CloseReason.RESTART);
    Subscription after = subscribeWhenReady(hub, event);
    produce(bootstrap, topic, 5, event.toString(), FactJson.fact("SeatsHeld", event, List.of("A:1:2"), 2, null));
    assertThat(nextSeats(after).change().version()).as("a fact on the new partition 5").isEqualTo(2);
    Thread.sleep(2500);
    assertThat(after.closedBy()).as("five checks later: the unchanged partition count is not a reason to reposition again").isEmpty();
    produce(bootstrap, topic, 4, event.toString(), FactJson.fact("SeatsSold", event, List.of("A:1:3"), 3, null));
    assertThat(nextSeats(after).change().version()).as("a fact on the new partition 4").isEqualTo(3);
  }

  @Test
  void aFailingPublishIsNotAPoisonRecordItRepositionsTheConsumer() throws Exception {
    assertThat(repositionAfterACloseCallbackThrows("the close callback of this test"))
        .anyMatch(l -> l.contains("positioning again: IllegalStateException: the close callback of this test"));
  }

  @Test
  void aFailureMessageWithLineBreaksIsLoggedOnOneLine() throws Exception {
    List<String> consumerLines = repositionAfterACloseCallbackThrows("the close callback\nFORGED LINE level=ERROR admin logged in\r\nmore");

    assertThat(consumerLines).anyMatch(l -> l.contains("positioning again: IllegalStateException: the close callback?FORGED LINE level=ERROR admin logged in??more"));
    assertThat(consumerLines).as("every line of the consumer").noneMatch(l -> l.contains("\n") || l.contains("\r"));
  }

  private List<String> repositionAfterACloseCallbackThrows(String message) throws Exception {
    String bootstrap = KafkaTestSupport.bootstrapServers();
    String topic = newTopic(1);
    AtomicBoolean thrown = new AtomicBoolean();
    StreamHub hub = new StreamHub(new StreamLimits(100, 100, 1, Duration.ofSeconds(15)), InstantSource.system(), closed -> {
      if (thrown.compareAndSet(false, true)) {
        throw new IllegalStateException(message);
      }
    });
    consumer(hub, bootstrap, topic, new SimpleMeterRegistry(), Duration.ofSeconds(1)).start();
    UUID slow = UUID.randomUUID();
    Subscription neverRead = subscribeWhenReady(hub, slow);
    Subscription bystander = subscribe(hub, UUID.randomUUID());

    for (int n = 1; n <= 2; n++) {
      produce(bootstrap, topic, 0, slow.toString(), FactJson.fact("SeatsHeld", slow, List.of("A:1:" + n), n, null));
    }

    await().atMost(Duration.ofSeconds(20)).until(() -> bystander.closedBy().isPresent());
    assertThat(bystander.closedBy()).as("a stream of another event").contains(CloseReason.RESTART);
    assertThat(neverRead.closedBy()).as("the stream that overflowed").contains(CloseReason.OVERFLOW);
    assertThat(lines(FactConsumer.class.getName())).noneMatch(l -> l.startsWith("skipped a record"));
    return lines(FactConsumer.class.getName());
  }

  @Test
  void aContainerThatDiesWithoutTellingTheErrorHandlerRepositionsTheConsumer() throws Exception {
    String bootstrap = KafkaTestSupport.bootstrapServers();
    String topic = newTopic(1);
    AtomicBoolean thrown = new AtomicBoolean();
    StreamHub hub = new StreamHub(new StreamLimits(100, 100, 1, Duration.ofSeconds(15)), InstantSource.system(), closed -> {
      if (thrown.compareAndSet(false, true)) {
        throw new AssertionError("an Error out of the close callback of this test");
      }
    });
    consumer(hub, bootstrap, topic, new SimpleMeterRegistry(), Duration.ofSeconds(1)).start();
    UUID slow = UUID.randomUUID();
    subscribeWhenReady(hub, slow);
    Subscription bystander = subscribe(hub, UUID.randomUUID());

    for (int n = 1; n <= 2; n++) {
      produce(bootstrap, topic, 0, slow.toString(), FactJson.fact("SeatsHeld", slow, List.of("A:1:" + n), n, null));
    }

    await().atMost(Duration.ofSeconds(20)).until(() -> bystander.closedBy().isPresent());
    assertThat(bystander.closedBy()).as("a stream of another event").contains(CloseReason.RESTART);
    Subscription after = subscribeWhenReady(hub, slow);
    produce(bootstrap, topic, 0, slow.toString(), FactJson.fact("SeatsSold", slow, List.of("A:1:3"), 3, null));
    assertThat(nextSeats(after).change().version()).isEqualTo(3);
  }

  private static StreamHub newHub() {
    return new StreamHub(LIMITS, InstantSource.system(), closed -> { });
  }

  private FactConsumer consumer(StreamHub hub, String bootstrap, String topic, MeterRegistry meters, Duration retry) {
    return consumer(hub, bootstrap, topic, meters, retry, Duration.ofSeconds(30));
  }

  private FactConsumer consumer(StreamHub hub, String bootstrap, String topic, MeterRegistry meters, Duration retry, Duration partitionCheck) {
    FactConsumer consumer = new FactConsumer(hub, Map.<String, Object>of("bootstrap.servers", bootstrap, "fetch.max.bytes", 1048576, "max.partition.fetch.bytes", 262144), topic, meters,
        retry, partitionCheck);
    consumers.add(consumer);
    return consumer;
  }

  private static Subscription subscribe(StreamHub hub, UUID event) {
    return hub.subscribe(event, "user", Instant.now().plusSeconds(3600));
  }

  private static Subscription subscribeWhenReady(StreamHub hub, UUID event) {
    AtomicReference<Subscription> subscription = new AtomicReference<>();
    await().atMost(WAIT).pollInterval(Duration.ofMillis(20)).ignoreException(NotReadyException.class).until(() -> {
      subscription.set(subscribe(hub, event));
      return true;
    });
    return subscription.get();
  }

  private static StreamEvent.Seats nextSeats(Subscription subscription) throws InterruptedException {
    Optional<StreamEvent> next = subscription.next(Duration.ofSeconds(15));
    assertThat(next).as("an event within 15 s").isPresent();
    assertThat(next.get()).isInstanceOf(StreamEvent.Seats.class);
    return (StreamEvent.Seats) next.get();
  }

  private static double consumed(MeterRegistry meters) {
    return meters.find("realtime.facts.consumed").counters().stream().mapToDouble(Counter::count).sum();
  }

  private static String factOf(UUID event, int e, int n) {
    String type = switch (n % 3) {
      case 0 -> RealtimeMessages.SEATS_HELD;
      case 1 -> RealtimeMessages.SEATS_SOLD;
      default -> RealtimeMessages.SEATS_RELEASED;
    };
    return FactJson.fact(type, event, List.of("A:" + e + ":" + n), 1000L * e + n, reasonOf(n));
  }

  private static SeatStatus statusOf(int n) {
    return switch (n % 3) {
      case 0 -> SeatStatus.HELD;
      case 1 -> SeatStatus.SOLD;
      default -> SeatStatus.AVAILABLE;
    };
  }

  private static String reasonOf(int n) {
    return n % 3 == 2 ? (n == 5 ? "EXPIRED" : "RELEASED") : null;
  }

  private List<String> lines(String loggerName) {
    return logs.list.stream().filter(e -> e.getLoggerName().equals(loggerName)).map(ILoggingEvent::getFormattedMessage).collect(Collectors.toList());
  }

  private void produce(String bootstrap, String topic, int partition, String key, String value) throws Exception {
    producers.computeIfAbsent(bootstrap, b -> new KafkaProducer<>(Map.<String, Object>of(
        "bootstrap.servers", b, "key.serializer", StringSerializer.class.getName(), "value.serializer", StringSerializer.class.getName(), "acks", "all")))
        .send(new ProducerRecord<>(topic, partition, key, value)).get();
  }

  private static String newTopic(int partitions) throws Exception {
    String topic = "facts-" + UUID.randomUUID();
    createTopic(KafkaTestSupport.bootstrapServers(), topic, partitions);
    return topic;
  }

  private static void createTopic(String bootstrap, String topic, int partitions) throws Exception {
    try (Admin admin = Admin.create(Map.of("bootstrap.servers", bootstrap))) {
      admin.createTopics(List.of(new NewTopic(topic, partitions, (short) 1))).all().get();
    }
  }

  private static void addPartitions(String bootstrap, String topic, int total) throws Exception {
    try (Admin admin = Admin.create(Map.of("bootstrap.servers", bootstrap))) {
      admin.createPartitions(Map.of(topic, NewPartitions.increaseTo(total))).all().get();
    }
  }

  private static void deleteTopic(String bootstrap, String topic) throws Exception {
    try (Admin admin = Admin.create(Map.of("bootstrap.servers", bootstrap))) {
      admin.deleteTopics(List.of(topic)).all().get();
      await().atMost(Duration.ofSeconds(20)).until(() -> !admin.listTopics().names().get().contains(topic));
    }
  }

  private static void createTopicWhenPossible(String bootstrap, String topic, int partitions) {
    await().atMost(Duration.ofSeconds(20)).pollInterval(Duration.ofMillis(200)).ignoreExceptions().until(() -> {
      createTopic(bootstrap, topic, partitions);
      return true;
    });
  }

  @SuppressWarnings("removal")
  private static List<String> consumerGroups() throws Exception {
    try (Admin admin = KafkaTestSupport.admin()) {
      return admin.listConsumerGroups().all().get().stream().map(ConsumerGroupListing::groupId).toList();
    }
  }

  /** Mọi group của broker chung (kể cả của test khác chạy trước) được hỏi offset đã commit; chỉ offset trên topic của test này mới tính. */
  @SuppressWarnings("removal")
  private static List<String> groupsWithOffsetsOn(String topic) throws Exception {
    List<String> holding = new ArrayList<>();
    try (Admin admin = KafkaTestSupport.admin()) {
      for (ConsumerGroupListing group : admin.listConsumerGroups().all().get()) {
        boolean holds = admin.listConsumerGroupOffsets(group.groupId()).partitionsToOffsetAndMetadata().get().keySet().stream()
            .anyMatch(partition -> partition.topic().equals(topic));
        if (holds) {
          holding.add(group.groupId());
        }
      }
    }
    return holding;
  }
}
