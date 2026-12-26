package dev.ticketpool.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import dev.ticketpool.inventory.app.HoldService;
import dev.ticketpool.inventory.app.SeatEventPublisher;
import dev.ticketpool.messaging.KafkaTestSupport;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.apache.kafka.clients.admin.TopicDescription;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.listener.MessageListenerContainer;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Kafka thật, Postgres thật. Payload dựng bằng JSON thô để đổi tên trường làm test đỏ (ADR 0006 mục 10). */
class SeatCommandKafkaTest extends InventoryIntegrationTest {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  @Autowired HoldService holds;
  @MockitoSpyBean SeatEventPublisher events;
  @Autowired KafkaListenerEndpointRegistry registry;

  @AfterEach
  void resetSpy() {
    reset(events);
  }

  private static String envelope(UUID messageId, String type, UUID bookingId, String payload) {
    return envelope(messageId, type, bookingId, "trace-1", payload);
  }

  private static String envelope(UUID messageId, String type, UUID bookingId, String traceId, String payload) {
    return """
        {"messageId":"%s","type":"%s","key":"%s","occurredAt":"2026-12-20T10:00:00Z","traceId":"%s","payload":%s}
        """.formatted(messageId, type, bookingId, traceId, payload);
  }

  private static String holdPayload(UUID bookingId, UUID eventId, String... seats) {
    String list = String.join("\",\"", seats);
    return "{\"bookingId\":\"" + bookingId + "\",\"eventId\":\"" + eventId + "\",\"owner\":\"alice\",\"seats\":[\"" + list + "\"]}";
  }

  private static String holdPayloadFor(UUID bookingId, UUID eventId, String ownerJson, String seatJson) {
    return "{\"bookingId\":\"" + bookingId + "\",\"eventId\":\"" + eventId + "\",\"owner\":\"" + ownerJson + "\",\"seats\":[\"" + seatJson + "\"]}";
  }

  private static String bookingPayload(UUID bookingId) {
    return "{\"bookingId\":\"" + bookingId + "\"}";
  }

  private static JsonNode parse(ConsumerRecord<String, String> record) {
    return JSON.readTree(record.value());
  }

  private List<ConsumerRecord<String, String>> replies(UUID bookingId, int atLeast) {
    return KafkaTestSupport.consumeKey("seat-inventory.replies", bookingId.toString(), atLeast, Duration.ofSeconds(1));
  }

  @Test
  void holdCommandYieldsASeatsHeldReplyAndAFactWithoutBookingData() {
    UUID event = openEvent();
    UUID booking = UUID.randomUUID();

    KafkaTestSupport.send("seat-inventory.commands", booking.toString(),
        envelope(UUID.randomUUID(), "HoldSeats", booking, holdPayload(booking, event, "A:1:1", "A:1:2")));

    List<ConsumerRecord<String, String>> reply = replies(booking, 1);
    assertThat(reply).hasSize(1);
    JsonNode env = parse(reply.get(0));
    assertThat(env.get("type").asString()).isEqualTo("SeatsHeld");
    assertThat(env.get("traceId").asString()).isEqualTo("trace-1");
    assertThat(env.get("payload").get("seats").size()).isEqualTo(2);
    assertThat(env.get("payload").get("expiresAt").asString()).isNotBlank();

    List<ConsumerRecord<String, String>> facts =
        KafkaTestSupport.consumeKey("seat-inventory.facts", event.toString(), 1, Duration.ofSeconds(1));
    assertThat(facts).hasSize(1);
    JsonNode fact = parse(facts.get(0));
    assertThat(fact.get("type").asString()).isEqualTo("SeatsHeld");
    assertThat(fact.get("payload").get("version").asLong()).isPositive();
    assertThat(fact.get("payload").has("bookingId")).isFalse();
    assertThat(fact.get("payload").has("owner")).isFalse();
    assertThat(fact.get("payload").has("holdId")).isFalse();
  }

  @Test
  void aTakenSeatYieldsOneSeatsHoldFailedReplyAndNothingElse() {
    UUID event = openEvent();
    holds.hold(UUID.randomUUID(), event, "first", List.of("A:1:1"));
    UUID booking = UUID.randomUUID();

    KafkaTestSupport.send("seat-inventory.commands", booking.toString(),
        envelope(UUID.randomUUID(), "HoldSeats", booking, holdPayload(booking, event, "A:1:1")));

    List<ConsumerRecord<String, String>> reply = replies(booking, 1);
    assertThat(reply).hasSize(1);
    assertThat(parse(reply.get(0)).get("type").asString()).isEqualTo("SeatsHoldFailed");
    assertThat(parse(reply.get(0)).get("payload").get("code").asString()).isEqualTo("SEAT_ALREADY_HELD");
  }

  @Test
  void theSameMessageDeliveredTwiceProducesOneReply() {
    UUID event = openEvent();
    UUID booking = UUID.randomUUID();
    String cmd = envelope(UUID.randomUUID(), "HoldSeats", booking, holdPayload(booking, event, "A:1:1"));

    KafkaTestSupport.send("seat-inventory.commands", booking.toString(), cmd);
    KafkaTestSupport.send("seat-inventory.commands", booking.toString(), cmd);

    assertThat(replies(booking, 1)).hasSize(1);
    await().atMost(Duration.ofSeconds(10)).until(() ->
        jdbc.queryForObject("select count(*) from processed_messages", Integer.class) == 1);
  }

  @Test
  void aMalformedMessageGoesStraightToTheDeadLetterTopicAndDoesNotBlockTheNextOne() {
    UUID event = openEvent();
    UUID badBooking = UUID.randomUUID();
    UUID goodBooking = UUID.randomUUID();

    KafkaTestSupport.send("seat-inventory.commands", badBooking.toString(), "this is not json");
    KafkaTestSupport.send("seat-inventory.commands", goodBooking.toString(),
        envelope(UUID.randomUUID(), "HoldSeats", goodBooking, holdPayload(goodBooking, event, "A:1:1")));

    assertThat(replies(goodBooking, 1)).hasSize(1);
    List<ConsumerRecord<String, String>> dead =
        KafkaTestSupport.consumeKey("seat-inventory.commands.DLT", badBooking.toString(), 1, Duration.ZERO);
    assertThat(dead).hasSize(1);
    assertThat(dead.get(0).value()).isEqualTo("this is not json");
  }

  @Test
  void aTechnicalFailureIsRetriedAndRolledBackSoTheReplyAppearsOnce() {
    UUID event = openEvent();
    UUID booking = UUID.randomUUID();
    doThrow(new IllegalStateException("boom 1")).doThrow(new IllegalStateException("boom 2")).doCallRealMethod()
        .when(events).seatsHeld(any(), any(), anyLong());

    KafkaTestSupport.send("seat-inventory.commands", booking.toString(),
        envelope(UUID.randomUUID(), "HoldSeats", booking, holdPayload(booking, event, "A:1:1")));

    List<ConsumerRecord<String, String>> reply = replies(booking, 1);
    assertThat(reply).hasSize(1);
    assertThat(parse(reply.get(0)).get("type").asString()).isEqualTo("SeatsHeld");
    verify(events, times(3)).seatsHeld(any(), any(), anyLong());
    assertThat(jdbc.queryForObject("select count(*) from processed_messages", Integer.class)).isEqualTo(1);
  }

  @Test
  void aTechnicalFailureThatNeverClearsEndsInTheDeadLetterTopicWithNoSideEffects() {
    UUID event = openEvent();
    UUID booking = UUID.randomUUID();
    doThrow(new IllegalStateException("always")).when(events).seatsHeld(any(), any(), anyLong());

    KafkaTestSupport.send("seat-inventory.commands", booking.toString(),
        envelope(UUID.randomUUID(), "HoldSeats", booking, holdPayload(booking, event, "A:1:1")));

    List<ConsumerRecord<String, String>> dead =
        KafkaTestSupport.consumeKey("seat-inventory.commands.DLT", booking.toString(), 1, Duration.ZERO);
    assertThat(dead).hasSize(1);
    assertThat(seatStatus(event, "A:1:1")).isEqualTo("AVAILABLE");
    assertThat(jdbc.queryForObject("select count(*) from processed_messages", Integer.class)).isZero();
    assertThat(jdbc.queryForObject("select count(*) from outbox where message_key = ?", Integer.class, booking.toString())).isZero();
    verify(events, times(3)).seatsHeld(any(), any(), anyLong());
  }

  @Test
  void topicsAreDeclaredWithReplicationFactorOneAndNothingAutoCreates() throws Exception {
    try (var admin = KafkaTestSupport.admin()) {
      var described = admin.describeTopics(List.of(
          "seat-inventory.commands", "seat-inventory.replies", "seat-inventory.facts", "seat-inventory.commands.DLT")).allTopicNames().get();
      for (TopicDescription d : described.values()) {
        assertThat(d.partitions().get(0).replicas()).as(d.name()).hasSize(1);
      }
      assertThat(described.get("seat-inventory.commands").partitions()).hasSize(3);
      assertThat(described.get("seat-inventory.commands.DLT").partitions()).hasSize(1);
    }
  }

  /** Quy tắc nghiệp vụ (ADR 0006 mục 7): lỗi nghiệp vụ là trả lời và thông điệp được tiêu thụ, không bao giờ sang DLT. Quiet 6 s dài hơn toàn bộ backoff (2 x 1 s). */
  @Test
  void everyBusinessFailureIsOneReplyAndNeverReachesTheDeadLetterTopic() {
    UUID event = openEvent();
    holds.hold(UUID.randomUUID(), event, "first", List.of("A:1:1"));

    UUID taken = UUID.randomUUID();
    KafkaTestSupport.send("seat-inventory.commands", taken.toString(),
        envelope(UUID.randomUUID(), "HoldSeats", taken, holdPayload(taken, event, "A:1:1")));

    UUID dead = UUID.randomUUID();
    KafkaTestSupport.send("seat-inventory.commands", dead.toString(),
        envelope(UUID.randomUUID(), "HoldSeats", dead, holdPayload(dead, event, "A:1:2")));
    KafkaTestSupport.send("seat-inventory.commands", dead.toString(), envelope(UUID.randomUUID(), "ReleaseSeats", dead, bookingPayload(dead)));
    KafkaTestSupport.send("seat-inventory.commands", dead.toString(),
        envelope(UUID.randomUUID(), "HoldSeats", dead, holdPayload(dead, event, "A:1:2")));

    UUID expired = UUID.randomUUID();
    KafkaTestSupport.send("seat-inventory.commands", expired.toString(),
        envelope(UUID.randomUUID(), "HoldSeats", expired, holdPayload(expired, event, "A:1:3")));
    assertThat(replies(expired, 1)).hasSize(1);
    expireHold(expired);
    KafkaTestSupport.send("seat-inventory.commands", expired.toString(), envelope(UUID.randomUUID(), "ConfirmSeats", expired, bookingPayload(expired)));

    UUID sold = UUID.randomUUID();
    KafkaTestSupport.send("seat-inventory.commands", sold.toString(),
        envelope(UUID.randomUUID(), "HoldSeats", sold, holdPayload(sold, event, "A:1:4")));
    KafkaTestSupport.send("seat-inventory.commands", sold.toString(), envelope(UUID.randomUUID(), "ConfirmSeats", sold, bookingPayload(sold)));
    KafkaTestSupport.send("seat-inventory.commands", sold.toString(), envelope(UUID.randomUUID(), "ReleaseSeats", sold, bookingPayload(sold)));

    assertThat(types(replies(taken, 1))).containsExactly("SeatsHoldFailed");
    assertThat(codeOf(replies(taken, 1).get(0))).isEqualTo("SEAT_ALREADY_HELD");
    List<ConsumerRecord<String, String>> deadReplies = replies(dead, 3);
    assertThat(types(deadReplies)).containsExactly("SeatsHeld", "SeatsReleased", "SeatsHoldFailed");
    assertThat(codeOf(deadReplies.get(2))).isEqualTo("HOLD_EXPIRED");
    List<ConsumerRecord<String, String>> expiredReplies = replies(expired, 2);
    assertThat(types(expiredReplies)).containsExactly("SeatsHeld", "SeatsConfirmFailed");
    assertThat(codeOf(expiredReplies.get(1))).isEqualTo("HOLD_EXPIRED");
    assertThat(types(replies(sold, 3))).containsExactly("SeatsHeld", "SeatsConfirmed", "SeatsReleaseFailed");

    for (UUID booking : List.of(taken, dead, expired, sold)) {
      assertThat(KafkaTestSupport.consumeKey("seat-inventory.commands.DLT", booking.toString(), 0, Duration.ofSeconds(6)))
          .as("DLT records for booking %s", booking).isEmpty();
    }
    assertThat(jdbc.queryForObject("select count(*) from processed_messages", Integer.class)).isEqualTo(9);
  }

  @Test
  void aRedeliveredBusinessFailureProducesNoSecondReply() {
    UUID event = openEvent();
    holds.hold(UUID.randomUUID(), event, "first", List.of("A:1:1"));
    UUID booking = UUID.randomUUID();
    String cmd = envelope(UUID.randomUUID(), "HoldSeats", booking, holdPayload(booking, event, "A:1:1"));

    KafkaTestSupport.send("seat-inventory.commands", booking.toString(), cmd);
    KafkaTestSupport.send("seat-inventory.commands", booking.toString(), cmd);
    KafkaTestSupport.send("seat-inventory.commands", booking.toString(), cmd);

    assertThat(types(replies(booking, 1))).containsExactly("SeatsHoldFailed");
    await().atMost(Duration.ofSeconds(10)).until(() ->
        jdbc.queryForObject("select count(*) from processed_messages", Integer.class) == 1);
    assertThat(KafkaTestSupport.consumeKey("seat-inventory.commands.DLT", booking.toString(), 0, Duration.ofSeconds(1))).isEmpty();
  }

  /** Một khoá ghế ~1 MB (lệnh vẫn lọt broker) không được phản chiếu nguyên vẹn vào trả lời: dòng outbox không gửi được sẽ chặn relay mãi mãi (ADR 0006 mục 6). */
  @Test
  void anOversizedSeatKeyYieldsOneSmallReplyThatIsSentAndDoesNotBlockTheOutbox() {
    UUID event = openEvent();
    UUID huge = UUID.randomUUID();
    KafkaTestSupport.send("seat-inventory.commands", huge.toString(),
        envelope(UUID.randomUUID(), "HoldSeats", huge, holdPayload(huge, event, "x".repeat(1_048_130))));

    List<ConsumerRecord<String, String>> hugeReply = replies(huge, 1);
    assertThat(hugeReply).hasSize(1);
    assertThat(types(hugeReply)).containsExactly("SeatsHoldFailed");
    assertThat(codeOf(hugeReply.get(0))).isEqualTo("INVALID_SEAT_REQUEST");
    assertThat(hugeReply.get(0).value().length()).isLessThan(2_000);

    UUID next = UUID.randomUUID();
    KafkaTestSupport.send("seat-inventory.commands", next.toString(),
        envelope(UUID.randomUUID(), "HoldSeats", next, holdPayload(next, event, "A:1:1")));
    assertThat(types(replies(next, 1))).containsExactly("SeatsHeld");
    assertThat(KafkaTestSupport.consumeKey("seat-inventory.facts", event.toString(), 1, Duration.ZERO)).hasSize(1);
    await().atMost(Duration.ofSeconds(10)).until(() ->
        jdbc.queryForObject("select count(*) from outbox where sent_at is null", Integer.class) == 0);
    assertThat(jdbc.queryForObject("select count(*) from outbox", Integer.class)).isEqualTo(3);
  }

  /** traceId của lệnh được sao vào trả lời: lệnh vừa lọt broker (khóa + giá trị tối đa 1.048.489 B, đo ở libs/messaging) mà trả lời lớn hơn thì dòng outbox không gửi được chặn relay. */
  @Test
  void aTraceIdThatFillsTheCommandIsCutToOneHundredCharactersSoTheReplyIsSentAndDoesNotBlockTheOutbox() {
    UUID event = openEvent();
    UUID huge = UUID.randomUUID();
    String payload = holdPayload(huge, event, "A:1:1");
    int fill = 1_048_489 - huge.toString().length() - envelope(UUID.randomUUID(), "HoldSeats", huge, "", payload).length();
    KafkaTestSupport.send("seat-inventory.commands", huge.toString(),
        envelope(UUID.randomUUID(), "HoldSeats", huge, "t".repeat(fill), payload));

    List<ConsumerRecord<String, String>> hugeReply = replies(huge, 1);
    assertThat(hugeReply).hasSize(1);
    assertThat(types(hugeReply)).containsExactly("SeatsHeld");
    assertThat(parse(hugeReply.get(0)).get("traceId").asString()).isEqualTo("t".repeat(100));

    UUID next = UUID.randomUUID();
    KafkaTestSupport.send("seat-inventory.commands", next.toString(),
        envelope(UUID.randomUUID(), "HoldSeats", next, holdPayload(next, event, "A:1:2")));
    assertThat(types(replies(next, 1))).containsExactly("SeatsHeld");
    await().atMost(Duration.ofSeconds(10)).until(() ->
        jdbc.queryForObject("select count(*) from outbox where sent_at is null", Integer.class) == 0);
  }

  /** traceId chỉ để đối chiếu log: object hoặc mảng từng làm hỏng lệnh ở mọi service dùng bao thư chung. */
  @Test
  void aTraceIdThatIsNotTextIsStillProcessedAndRepliedOnce() {
    UUID event = openEvent();
    UUID booking = UUID.randomUUID();
    KafkaTestSupport.send("seat-inventory.commands", booking.toString(), """
        {"messageId":"%s","type":"HoldSeats","key":"%s","occurredAt":"2026-12-20T10:00:00Z","traceId":{"a":1},"payload":%s}
        """.formatted(UUID.randomUUID(), booking, holdPayload(booking, event, "A:1:1")));

    List<ConsumerRecord<String, String>> reply = replies(booking, 1);
    assertThat(types(reply)).containsExactly("SeatsHeld");
    assertThat(parse(reply.get(0)).get("traceId").asString()).isEqualTo("{\"a\":1}");
    assertThat(KafkaTestSupport.consumeKey("seat-inventory.commands.DLT", booking.toString(), 0, Duration.ofSeconds(4))).isEmpty();
  }

  @Test
  void ownerAndSeatKeyValuesTheDatabaseCannotStoreAreInvalidRequestRepliesNotDeadLetters() {
    UUID event = openEvent();
    UUID longOwner = UUID.randomUUID();
    UUID nulOwner = UUID.randomUUID();
    UUID nulKey = UUID.randomUUID();
    KafkaTestSupport.send("seat-inventory.commands", longOwner.toString(),
        envelope(UUID.randomUUID(), "HoldSeats", longOwner, holdPayloadFor(longOwner, event, "o".repeat(101), "A:1:1")));
    KafkaTestSupport.send("seat-inventory.commands", nulOwner.toString(),
        envelope(UUID.randomUUID(), "HoldSeats", nulOwner, holdPayloadFor(nulOwner, event, "al\\u0000ice", "A:1:2")));
    KafkaTestSupport.send("seat-inventory.commands", nulKey.toString(),
        envelope(UUID.randomUUID(), "HoldSeats", nulKey, holdPayloadFor(nulKey, event, "alice", "A:1\\u0000:3")));

    for (UUID booking : List.of(longOwner, nulOwner, nulKey)) {
      List<ConsumerRecord<String, String>> reply = replies(booking, 1);
      assertThat(types(reply)).as("reply for %s", booking).containsExactly("SeatsHoldFailed");
      assertThat(codeOf(reply.get(0))).isEqualTo("INVALID_SEAT_REQUEST");
      assertThat(KafkaTestSupport.consumeKey("seat-inventory.commands.DLT", booking.toString(), 0, Duration.ofSeconds(4))).isEmpty();
      assertThat(jdbc.queryForObject("select count(*) from outbox where message_key = ?", Integer.class, booking.toString())).isEqualTo(1);
    }
    assertThat(jdbc.queryForObject("select count(*) from processed_messages", Integer.class)).isEqualTo(3);
    assertThat(holdRows()).isZero();
  }

  private static List<String> types(List<ConsumerRecord<String, String>> records) {
    return records.stream().map(r -> parse(r).get("type").asString()).toList();
  }

  private static String codeOf(ConsumerRecord<String, String> record) {
    return parse(record).get("payload").get("code").asString();
  }

  /** UNVERIFIED trong kế hoạch: setCommitRecovered(true) sau khi consumer khởi động lại. Dừng rồi chạy lại container = đóng consumer, tạo consumer mới đọc offset đã commit. */
  @Test
  void aRecoveredPoisonMessageIsNotRedeliveredAfterTheConsumerRestarts() {
    UUID event = openEvent();
    UUID booking = UUID.randomUUID();
    doThrow(new IllegalStateException("always")).when(events).seatsHeld(any(), any(), anyLong());
    KafkaTestSupport.send("seat-inventory.commands", booking.toString(),
        envelope(UUID.randomUUID(), "HoldSeats", booking, holdPayload(booking, event, "A:1:1")));
    List<ConsumerRecord<String, String>> dead = KafkaTestSupport.consumeKey("seat-inventory.commands.DLT", booking.toString(), 1, Duration.ZERO);
    assertThat(dead).hasSize(1);
    int originalPartition = ByteBuffer.wrap(dead.get(0).headers().lastHeader("kafka_dlt-original-partition").value()).getInt();
    long originalOffset = ByteBuffer.wrap(dead.get(0).headers().lastHeader("kafka_dlt-original-offset").value()).getLong();
    TopicPartition poisoned = new TopicPartition("seat-inventory.commands", originalPartition);
    await().atMost(Duration.ofSeconds(10)).untilAsserted(() -> assertThat(committedOffset(poisoned)).as("committed offset of the poisoned partition").isGreaterThan(originalOffset));

    MessageListenerContainer container = registry.getListenerContainer("seat-inventory-commands");
    container.stop();
    container.start();
    await().atMost(Duration.ofSeconds(30)).until(() -> container.getAssignedPartitions() != null && !container.getAssignedPartitions().isEmpty());

    assertThat(KafkaTestSupport.consumeKey("seat-inventory.commands.DLT", booking.toString(), 0, Duration.ofSeconds(8))).hasSize(1);
    assertThat(seatStatus(event, "A:1:1")).isEqualTo("AVAILABLE");
  }

  private static long committedOffset(TopicPartition partition) {
    try (var admin = KafkaTestSupport.admin()) {
      var offset = admin.listConsumerGroupOffsets("seat-inventory").partitionsToOffsetAndMetadata().get().get(partition);
      return offset == null ? -1 : offset.offset();
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }
}
