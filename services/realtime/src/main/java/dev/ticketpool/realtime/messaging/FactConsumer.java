package dev.ticketpool.realtime.messaging;

import dev.ticketpool.messaging.Envelope;
import dev.ticketpool.messaging.EnvelopeCodec;
import dev.ticketpool.realtime.app.LogText;
import dev.ticketpool.realtime.app.SeatChange;
import dev.ticketpool.realtime.app.StreamHub;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.PartitionInfo;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.errors.InterruptException;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.listener.ContainerProperties.AckMode;
import org.springframework.kafka.listener.KafkaMessageListenerContainer;
import org.springframework.kafka.listener.ListenerExecutionFailedException;
import org.springframework.kafka.listener.MessageListener;
import org.springframework.kafka.listener.MessageListenerContainer;
import org.springframework.kafka.support.TopicPartitionOffset;

/**
 * Reads the seat facts for the hub without a consumer group (D4): every partition is assigned by hand at the offset that was the end of
 * the log when the topic was found, nothing is committed, and an offset that no longer exists is an error, not a silent jump.
 * One supervisor thread owns the cycle: wait for the topic, fix the start offsets, run the container, and on any failure, or when the
 * broker reports another partition count than the one read from (asked at most once per check interval, 30 s), close every
 * stream with RESTART (hub not ready) and begin again from the new end of the log.
 */
public final class FactConsumer implements SmartLifecycle {

  /** Low on purpose: it starts early and stops after the web server, so a stream stopped for shutdown is told SHUTDOWN before this closes the rest. */
  public static final int PHASE = 0;

  private static final Logger log = LoggerFactory.getLogger(FactConsumer.class);
  private static final Duration PROBE_TIMEOUT = Duration.ofSeconds(5);
  private static final Duration JOIN_TIMEOUT = Duration.ofSeconds(15);
  private static final Duration LIVENESS_CHECK = Duration.ofSeconds(1);
  private static final int LOG_TEXT_MAX = 200;
  private static final int LOG_EVERY = 15;
  private static final Duration PARTITION_CHECK = Duration.ofSeconds(30);

  private final StreamHub hub;
  private final DefaultKafkaConsumerFactory<String, String> factory;
  private final String topic;
  private final MeterRegistry meters;
  private final Duration retry;
  private final Duration partitionCheck;
  private final EnvelopeCodec codec = new EnvelopeCodec();
  private final FactMapper mapper = new FactMapper();

  private Thread supervisor;
  private volatile boolean running;
  private volatile KafkaMessageListenerContainer<String, String> container;

  public FactConsumer(StreamHub hub, Map<String, Object> kafkaProperties, String topic, MeterRegistry meters, Duration retry) {
    this(hub, kafkaProperties, topic, meters, retry, PARTITION_CHECK);
  }

  FactConsumer(StreamHub hub, Map<String, Object> kafkaProperties, String topic, MeterRegistry meters, Duration retry, Duration partitionCheck) {
    this.hub = hub;
    this.factory = new DefaultKafkaConsumerFactory<>(consumerProperties(kafkaProperties));
    this.topic = topic;
    this.meters = meters;
    this.retry = retry;
    this.partitionCheck = partitionCheck;
  }

  static Map<String, Object> consumerProperties(Map<String, Object> base) {
    Map<String, Object> properties = new HashMap<>(base);
    properties.remove(ConsumerConfig.GROUP_ID_CONFIG);
    properties.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
    properties.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "none");
    properties.put(ConsumerConfig.ALLOW_AUTO_CREATE_TOPICS_CONFIG, false);
    properties.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
    properties.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
    return Map.copyOf(properties);
  }

  @Override
  public synchronized void start() {
    if (supervisor != null) {
      return;
    }
    running = true;
    supervisor = Thread.ofPlatform().name("fact-consumer").daemon().start(this::supervise);
  }

  @Override
  public void stop() {
    Thread thread;
    synchronized (this) {
      running = false;
      thread = supervisor;
      supervisor = null;
    }
    if (thread == null) {
      return;
    }
    thread.interrupt();
    try {
      thread.join(JOIN_TIMEOUT);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }

  @Override
  public synchronized boolean isRunning() {
    return supervisor != null;
  }

  @Override
  public int getPhase() {
    return PHASE;
  }

  private void supervise() {
    Consumer<String, String> probe = null;
    int failures = 0;
    while (running) {
      try {
        if (probe == null) {
          probe = factory.createConsumer();
        }
        Map<TopicPartition, Long> start = awaitStart(probe);
        failures = 0;
        Exception cause = consume(probe, start);
        log.warn("reading {} stopped, positioning again: {}", topic, describe(cause));
      } catch (InterruptedException | InterruptException e) {
        log.debug("fact consumer interrupted");
      } catch (RuntimeException e) {
        if (running && (++failures == 1 || failures % LOG_EVERY == 0)) {
          log.warn("cannot read {} (failure {}): {}", topic, failures, describe(e));
        }
      } finally {
        Thread.interrupted();
        hub.setReady(false);
        stopContainer();
      }
      if (running) {
        pause();
      }
    }
    if (probe != null) {
      Thread.interrupted();
      probe.close(Duration.ofSeconds(1));
    }
  }

  private Map<TopicPartition, Long> awaitStart(Consumer<String, String> probe) throws InterruptedException {
    for (int attempt = 1; running; attempt++) {
      List<PartitionInfo> partitions = partitionsOf(probe, topic);
      if (!partitions.isEmpty()) {
        return probe.endOffsets(partitions.stream().map(p -> new TopicPartition(p.topic(), p.partition())).toList(), PROBE_TIMEOUT);
      }
      if (attempt == 1 || attempt % LOG_EVERY == 0) {
        log.info("{} does not exist yet, looking again every {} ms (attempt {})", topic, retry.toMillis(), attempt);
      }
      Thread.sleep(retry);
    }
    throw new InterruptedException("stopped while waiting for " + topic);
  }

  private Exception consume(Consumer<String, String> probe, Map<TopicPartition, Long> start) throws InterruptedException {
    CompletableFuture<Exception> failed = new CompletableFuture<>();
    TopicPartitionOffset[] positions = start.entrySet().stream()
        .map(e -> new TopicPartitionOffset(e.getKey().topic(), e.getKey().partition(), e.getValue()))
        .toArray(TopicPartitionOffset[]::new);
    ContainerProperties properties = new ContainerProperties(positions);
    properties.setAckMode(AckMode.MANUAL);
    properties.setMessageListener((MessageListener<String, String>) this::onRecord);
    KafkaMessageListenerContainer<String, String> next = new KafkaMessageListenerContainer<>(factory, properties);
    next.setBeanName("fact-consumer");
    next.setCommonErrorHandler(new Escalate(failed));
    container = next;
    next.start();
    hub.setReady(true);
    log.info("reading {} from {}", topic, start.entrySet().stream().map(e -> e.getKey().partition() + "@" + e.getValue()).sorted().toList());
    long nextPartitionCheck = System.nanoTime() + partitionCheck.toNanos();
    try {
      while (true) {
        try {
          return failed.get(LIVENESS_CHECK.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
          if (!next.isRunning()) {
            return new IllegalStateException("the listener container stopped on its own");
          }
          if (System.nanoTime() - nextPartitionCheck >= 0) {
            nextPartitionCheck = System.nanoTime() + partitionCheck.toNanos();
            int partitions = partitionCount(probe, topic);
            if (partitions > 0 && partitions != start.size()) {
              return new IllegalStateException(topic + " has " + partitions + " partitions, it had " + start.size() + " when reading began");
            }
          }
        }
      }
    } catch (ExecutionException e) {
      throw new IllegalStateException(e);
    }
  }

  /** Asks the broker every time: partitionsFor answers from the consumer's own metadata once it has the topic, which never shows a partition added later. */
  static List<PartitionInfo> partitionsOf(Consumer<String, String> probe, String topic) {
    List<PartitionInfo> partitions = probe.listTopics(PROBE_TIMEOUT).get(topic);
    return partitions == null ? List.of() : partitions;
  }

  /** The partitions the broker reports now; 0 when it gave no answer in time, which says nothing about the topic and is asked again at the next check. */
  static int partitionCount(Consumer<String, String> probe, String topic) {
    try {
      return partitionsOf(probe, topic).size();
    } catch (org.apache.kafka.common.errors.TimeoutException noAnswer) {
      return 0;
    }
  }

  private void stopContainer() {
    KafkaMessageListenerContainer<String, String> current = container;
    container = null;
    if (current != null) {
      current.stop();
    }
  }

  private void pause() {
    try {
      Thread.sleep(retry);
    } catch (InterruptedException e) {
      log.debug("fact consumer interrupted while waiting");
    }
  }

  private void onRecord(ConsumerRecord<String, String> record) {
    Envelope envelope;
    Optional<SeatChange> change;
    try {
      envelope = codec.read(record.value());
      change = mapper.toChange(envelope);
    } catch (RuntimeException e) {
      skipped(record, describe(e));
      return;
    }
    if (change.isEmpty()) {
      skipped(record, "not a seat fact, type " + LogText.oneLine(envelope.type(), LOG_TEXT_MAX));
      return;
    }
    meters.counter("realtime.facts.consumed", "type", envelope.type()).increment();
    hub.publish(change.get());
  }

  private void skipped(ConsumerRecord<String, String> record, String reason) {
    log.warn("skipped a record of {}-{}@{}: {}", record.topic(), record.partition(), record.offset(), reason);
  }

  private static String describe(Throwable e) {
    String cause = e.getCause() == null ? "" : " caused by " + e.getCause().getClass().getSimpleName();
    return e.getClass().getSimpleName() + ": " + LogText.oneLine(e.getMessage(), LOG_TEXT_MAX) + cause;
  }

  private static final class Escalate implements CommonErrorHandler {

    private final CompletableFuture<Exception> failed;

    Escalate(CompletableFuture<Exception> failed) {
      this.failed = failed;
    }

    @Override
    public boolean handleOne(Exception thrown, ConsumerRecord<?, ?> record, org.apache.kafka.clients.consumer.Consumer<?, ?> consumer,
        MessageListenerContainer container) {
      failed.complete(thrown instanceof ListenerExecutionFailedException && thrown.getCause() instanceof Exception cause ? cause : thrown);
      return true;
    }

    @Override
    public void handleOtherException(Exception thrown, org.apache.kafka.clients.consumer.Consumer<?, ?> consumer, MessageListenerContainer container,
        boolean batchListener) {
      failed.complete(thrown);
    }
  }
}
