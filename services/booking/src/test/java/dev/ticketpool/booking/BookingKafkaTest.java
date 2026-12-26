package dev.ticketpool.booking;

import static org.awaitility.Awaitility.await;

import dev.ticketpool.messaging.Envelope;
import dev.ticketpool.messaging.EnvelopeCodec;
import dev.ticketpool.messaging.KafkaTestSupport;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;

/**
 * Chỗ chung của test nhận trả lời. Không thêm chú thích hay thuộc tính nào, để mọi lớp con dùng lại cùng một context đã nằm trong
 * cache. Trả lời dựng bằng JSON thô, không dùng record của service khác: đổi tên một trường ở bên kia phải làm test đỏ (ADR 0006 mục 10).
 */
abstract class BookingKafkaTest extends BookingIntegrationTest {

  protected static final String SEAT_REPLIES = "seat-inventory.replies";
  protected static final String PAYMENT_REPLIES = "payment.replies";
  protected static final String LATER = "now() + interval '10 minutes'";
  protected static final String SOON = "now() + interval '1 minute'";
  /** Dạng thoát JSON của ký tự NUL (sáu ký tự); ký tự thật không đi qua được một chuỗi JSON hợp lệ của Postgres. */
  protected static final String JSON_NUL = "\\u0000";

  private static final EnvelopeCodec CODEC = new EnvelopeCodec();

  protected static String payload(UUID bookingId, String fields) {
    return "{\"bookingId\":\"" + bookingId + "\"" + (fields.isEmpty() ? "" : "," + fields) + "}";
  }

  protected static String envelopeJson(UUID messageId, String type, String key, String payloadJson) {
    return """
        {"messageId":"%s","type":"%s","key":"%s","occurredAt":"2026-12-22T10:00:00Z","traceId":"trace-peer","payload":%s}
        """.formatted(messageId, type, key, payloadJson);
  }

  protected static Envelope envelope(UUID messageId, String type, String key, String payloadJson) {
    return CODEC.read(envelopeJson(messageId, type, key, payloadJson));
  }

  protected static Envelope reply(String type, UUID bookingId, String fields) {
    return envelope(UUID.randomUUID(), type, bookingId.toString(), payload(bookingId, fields));
  }

  protected static void send(String topic, UUID bookingId, String type, String fields) {
    KafkaTestSupport.send(topic, bookingId.toString(), envelopeJson(UUID.randomUUID(), type, bookingId.toString(), payload(bookingId, fields)));
  }

  /** Cho một broker khác broker dùng chung của JVM (test chủ đề xuất hiện muộn). */
  protected static void send(String bootstrapServers, String topic, String key, String value) {
    Map<String, Object> props = new HashMap<>();
    props.put("bootstrap.servers", bootstrapServers);
    props.put("key.serializer", StringSerializer.class.getName());
    props.put("value.serializer", StringSerializer.class.getName());
    try (KafkaProducer<String, String> producer = new KafkaProducer<>(props)) {
      producer.send(new ProducerRecord<>(topic, key, value)).get();
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  protected static void createTopics(String bootstrapServers, String... names) throws Exception {
    try (Admin admin = Admin.create(Map.of("bootstrap.servers", bootstrapServers))) {
      admin.createTopics(List.of(names).stream().map(n -> new NewTopic(n, 1, (short) 1)).toList()).all().get();
    }
  }

  protected String stateOf(UUID bookingId) {
    return jdbc.queryForObject("select state from booking where id = ?", String.class, bookingId);
  }

  protected void awaitState(UUID bookingId, String state) {
    await().atMost(Duration.ofSeconds(15)).pollInterval(Duration.ofMillis(100))
        .alias("booking " + bookingId + " reaches " + state)
        .until(() -> state.equals(stateOf(bookingId)));
  }
}
