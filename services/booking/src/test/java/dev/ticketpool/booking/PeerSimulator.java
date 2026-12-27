package dev.ticketpool.booking;

import static org.awaitility.Awaitility.await;

import dev.ticketpool.messaging.KafkaTestSupport;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.errors.WakeupException;
import org.apache.kafka.common.serialization.StringDeserializer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * GIẢ seat-inventory và payment cho các test SIMULATED: đọc hai topic lệnh (seat-inventory.commands, payment.commands) bằng một group
 * riêng cho mỗi thể hiện, và trả lời trên hai topic trả lời bằng JSON thô dựng tay theo kịch bản (một Script cho mỗi kiểu lệnh; không
 * Script thì im lặng). Nó KHÔNG chứng minh hai service thật trả lời như vậy: việc đó là của Pact (Task 7a, 7b) và của script verify (Task 9).
 *
 * Broker là của cả JVM test nên hai topic lệnh còn lệnh của test khác: peer đọc từ đầu, gom lệnh theo key (bookingId) và chỉ trả lời cho
 * bookingId đã watch. Lệnh đến trước khi watch (HoldSeats có thể tới broker trước khi POST kịp trả id) được phát lại lúc watch.
 */
final class PeerSimulator implements AutoCloseable {

  static final String SEAT_COMMANDS = "seat-inventory.commands";
  static final String PAYMENT_COMMANDS = "payment.commands";
  static final String SEAT_REPLIES = "seat-inventory.replies";
  static final String PAYMENT_REPLIES = "payment.replies";

  /** Một lệnh của booking như peer đọc nó từ topic. */
  record Seen(String topic, String type, String key, String messageId, JsonNode payload) {}

  /** Một trả lời của peer: topic, kiểu, và các trường payload ngoài bookingId (đoạn JSON, có thể rỗng). */
  record Reply(String topic, String type, String fields) {}

  interface Script {
    /** Trả lời cho một lệnh, hoặc null để im lặng. */
    Reply answer(Seen command);
  }

  private static final JsonMapper JSON = JsonMapper.builder().build();

  private final Map<String, Script> scripts = new ConcurrentHashMap<>();
  private final Map<String, List<Seen>> seen = new HashMap<>();
  private final Set<String> watched = new HashSet<>();
  private final List<Throwable> failures = new CopyOnWriteArrayList<>();
  private final KafkaConsumer<String, String> consumer;
  private final Thread thread;
  private final CountDownLatch assigned = new CountDownLatch(1);
  private volatile boolean closing;

  PeerSimulator() {
    Properties props = new Properties();
    props.put("bootstrap.servers", KafkaTestSupport.bootstrapServers());
    props.put("group.id", "peer-simulator-" + UUID.randomUUID());
    props.put("auto.offset.reset", "earliest");
    props.put("enable.auto.commit", "false");
    props.put("key.deserializer", StringDeserializer.class.getName());
    props.put("value.deserializer", StringDeserializer.class.getName());
    consumer = new KafkaConsumer<>(props);
    consumer.subscribe(List.of(SEAT_COMMANDS, PAYMENT_COMMANDS));
    thread = new Thread(this::loop, "peer-simulator");
    thread.setDaemon(true);
    thread.start();
    try {
      if (!assigned.await(30, TimeUnit.SECONDS)) {
        throw new IllegalStateException("The peer simulator was not assigned the command topics within 30 s");
      }
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException(e);
    }
  }

  static Reply seat(String type, String fields) {
    return new Reply(SEAT_REPLIES, type, fields);
  }

  static Reply payment(String type, String fields) {
    return new Reply(PAYMENT_REPLIES, type, fields);
  }

  /** Cách peer trả lời một kiểu lệnh (ghi đè kịch bản cũ của kiểu đó). */
  PeerSimulator on(String commandType, Script script) {
    scripts.put(commandType, script);
    return this;
  }

  /** Từ đây trả lời cho bookingId này, kể cả những lệnh đã đến trước. */
  synchronized void watch(UUID bookingId) {
    String key = bookingId.toString();
    watched.add(key);
    for (Seen command : List.copyOf(seen.getOrDefault(key, List.of()))) {
      respond(command);
    }
  }

  /** Gửi ngay một trả lời ngoài kịch bản (trả lời đến muộn). */
  void send(UUID bookingId, Reply reply) {
    KafkaTestSupport.send(reply.topic(), bookingId.toString(), envelope(reply.type(), bookingId.toString(), reply.fields()));
  }

  synchronized List<Seen> commands(UUID bookingId) {
    return List.copyOf(seen.getOrDefault(bookingId.toString(), List.of()));
  }

  List<Seen> commands(UUID bookingId, String type) {
    return commands(bookingId).stream().filter(c -> c.type().equals(type)).toList();
  }

  void awaitCommands(UUID bookingId, String type, int atLeast) {
    await().atMost(Duration.ofSeconds(30)).pollInterval(Duration.ofMillis(50))
        .alias("peer sees " + atLeast + " " + type + " for " + bookingId)
        .until(() -> commands(bookingId, type).size() >= atLeast);
  }

  private void loop() {
    try {
      while (!closing) {
        var records = consumer.poll(Duration.ofMillis(100));
        if (!consumer.assignment().isEmpty()) {
          assigned.countDown();
        }
        records.forEach(r -> receive(r.topic(), r.value()));
      }
    } catch (WakeupException e) {
      // close() asked us to stop
    } catch (RuntimeException e) {
      failures.add(e);
    } finally {
      consumer.close();
    }
  }

  private synchronized void receive(String topic, String value) {
    JsonNode envelope;
    try {
      envelope = JSON.readTree(value);
    } catch (RuntimeException e) {
      return;
    }
    if (envelope == null || !envelope.hasNonNull("key") || !envelope.hasNonNull("type")) {
      return;
    }
    Seen command = new Seen(topic, envelope.get("type").asString(), envelope.get("key").asString(),
        envelope.hasNonNull("messageId") ? envelope.get("messageId").asString() : null, envelope.get("payload"));
    seen.computeIfAbsent(command.key(), k -> new ArrayList<>()).add(command);
    if (watched.contains(command.key())) {
      respond(command);
    }
  }

  private void respond(Seen command) {
    Script script = scripts.get(command.type());
    if (script == null) {
      return;
    }
    try {
      Reply reply = script.answer(command);
      if (reply != null) {
        KafkaTestSupport.send(reply.topic(), command.key(), envelope(reply.type(), command.key(), reply.fields()));
      }
    } catch (RuntimeException e) {
      failures.add(e);
    }
  }

  private static String envelope(String type, String bookingId, String fields) {
    return """
        {"messageId":"%s","type":"%s","key":"%s","occurredAt":"2026-12-22T10:00:00Z","traceId":"trace-peer","payload":{"bookingId":"%s"%s}}
        """.formatted(UUID.randomUUID(), type, bookingId, bookingId, fields.isEmpty() ? "" : "," + fields);
  }

  @Override
  public void close() {
    closing = true;
    consumer.wakeup();
    try {
      thread.join(10_000);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
    if (!failures.isEmpty()) {
      throw new IllegalStateException("The peer simulator failed while answering", failures.get(0));
    }
  }
}
