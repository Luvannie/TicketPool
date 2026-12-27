package dev.ticketpool.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.zaxxer.hikari.HikariDataSource;
import dev.ticketpool.messaging.KafkaTestSupport;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.admin.TopicDescription;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.listener.MessageListenerContainer;
import org.testcontainers.kafka.KafkaContainer;
import tools.jackson.databind.json.JsonMapper;

/**
 * Kafka thật, Postgres thật, Boot thật. Trả lời dựng bằng JSON thô (BookingKafkaTest), không bằng record của service khác.
 * Bốn topic của hai service kia đã được TestcontainersConfig tạo trước khi context lên (E18).
 */
class ReplyKafkaTest extends BookingKafkaTest {

  private static final Logger log = LoggerFactory.getLogger(ReplyKafkaTest.class);

  @Autowired ApplicationContext context;

  @Test
  void aReplyOnEachTopicAdvancesTheBooking() {
    UUID held = seed(new Seed().state("PENDING").deadline(SOON));
    UUID paid = seed(new Seed().state("PAYMENT_PENDING").hold(LATER).deadline(SOON));

    send(SEAT_REPLIES, held, "SeatsHeld", "\"expiresAt\":\"2099-01-01T00:00:00Z\"");
    send(PAYMENT_REPLIES, paid, "PaymentSucceeded", "\"paymentRef\":\"pay_0123456789ab\"");

    awaitState(held, "PAYMENT_PENDING");
    awaitState(paid, "CONFIRMING");
    assertThat(KafkaTestSupport.consumeKey("payment.commands", held.toString(), 1, Duration.ZERO)).singleElement()
        .satisfies(r -> assertThat(typeOf(r)).isEqualTo("ChargePayment"));
    assertThat(KafkaTestSupport.consumeKey("seat-inventory.commands", paid.toString(), 1, Duration.ZERO)).singleElement()
        .satisfies(r -> assertThat(typeOf(r)).isEqualTo("ConfirmSeats"));
  }

  /**
   * Broker RIÊNG (không auto-create) để payment.replies chắc chắn chưa có khi context lên: broker dùng chung của JVM đã có nó từ
   * TestcontainersConfig. Context thứ hai là BookingApplication thật, cùng Postgres với context của test (cùng bảng booking).
   */
  @Test
  void aTopicThatAppearsAfterTheContextStartsIsPickedUp() throws Exception {
    UUID booking = seed(new Seed().state("PAYMENT_PENDING").hold(LATER).deadline(SOON));
    HikariDataSource db = jdbc.getDataSource().unwrap(HikariDataSource.class);
    try (KafkaContainer broker = new KafkaContainer("apache/kafka:3.9.1").withEnv("KAFKA_AUTO_CREATE_TOPICS_ENABLE", "false")) {
      broker.start();
      String bootstrap = broker.getBootstrapServers();
      createTopics(bootstrap, "seat-inventory.commands", "seat-inventory.replies", "payment.commands");
      try (ConfigurableApplicationContext app = new SpringApplicationBuilder(BookingApplication.class).run(
          "--server.port=0", "--booking.deadline.enabled=false", "--spring.kafka.bootstrap-servers=" + bootstrap, "--spring.datasource.url=" + db.getJdbcUrl(),
          "--spring.datasource.username=" + db.getUsername(), "--spring.datasource.password=" + db.getPassword())) {
        MessageListenerContainer container = app.getBean(KafkaListenerEndpointRegistry.class).getListenerContainer("booking-replies");
        await().atMost(Duration.ofSeconds(30)).until(() -> assignedTopics(container).contains(SEAT_REPLIES));
        assertThat(topicsOn(bootstrap)).as("the context is up and payment.replies does not exist yet").doesNotContain(PAYMENT_REPLIES);
        assertThat(assignedTopics(container)).doesNotContain(PAYMENT_REPLIES);

        createTopics(bootstrap, PAYMENT_REPLIES);
        long created = System.nanoTime();
        await().atMost(Duration.ofSeconds(15)).pollInterval(Duration.ofMillis(50)).until(() -> assignedTopics(container).contains(PAYMENT_REPLIES));
        long assigned = System.nanoTime();
        send(bootstrap, PAYMENT_REPLIES, booking.toString(), envelopeJson(UUID.randomUUID(), "PaymentSucceeded", booking.toString(), payload(booking, "")));
        awaitState(booking, "CONFIRMING");

        log.info("payment.replies was assigned {} ms after it was created; the reply advanced the booking {} ms after it was created",
            Duration.ofNanos(assigned - created).toMillis(), Duration.ofNanos(System.nanoTime() - created).toMillis());
      }
    }
  }

  /** Dòng outbox là jsonb nên văn bản đã gửi là dạng chuẩn hóa của Postgres (có dấu cách sau dấu hai chấm): đọc bằng JSON, không so chuỗi. */
  private static String typeOf(ConsumerRecord<String, String> record) {
    return JsonMapper.builder().build().readTree(record.value()).get("type").asString();
  }

  private static Set<String> assignedTopics(MessageListenerContainer container) {
    var assigned = container.getAssignedPartitions();
    return assigned == null ? Set.of() : assigned.stream().map(tp -> tp.topic()).collect(Collectors.toSet());
  }

  private static Set<String> topicsOn(String bootstrapServers) throws Exception {
    try (Admin admin = Admin.create(Map.of("bootstrap.servers", bootstrapServers))) {
      return admin.listTopics().names().get();
    }
  }

  /** Cả bốn dạng hỏng (không phải JSON, type lạ, type của topic kia, type của topic này đặt nhầm topic) đi thẳng DLT của topic của chúng, không chặn trả lời tốt đến sau trên cùng partition. */
  @Test
  void aMalformedReplyGoesToItsDeadLetterTopicAndTheNextOneStillRuns() {
    UUID notJson = UUID.randomUUID();
    UUID unknownType = UUID.randomUUID();
    UUID paymentTypeOnSeatTopic = UUID.randomUUID();
    UUID seatTypeOnPaymentTopic = UUID.randomUUID();
    UUID good = seed(new Seed().state("PENDING").deadline(SOON));
    UUID unknownTypeMessage = UUID.randomUUID();
    KafkaTestSupport.send(SEAT_REPLIES, notJson.toString(), "this is not json");
    KafkaTestSupport.send(SEAT_REPLIES, unknownType.toString(), envelopeJson(unknownTypeMessage, "Bogus", unknownType.toString(), payload(unknownType, "")));
    send(SEAT_REPLIES, paymentTypeOnSeatTopic, "PaymentSucceeded", "");
    send(PAYMENT_REPLIES, seatTypeOnPaymentTopic, "SeatsHeld", "\"expiresAt\":\"2099-01-01T00:00:00Z\"");
    send(SEAT_REPLIES, good, "SeatsHeld", "\"expiresAt\":\"2099-01-01T00:00:00Z\"");

    awaitState(good, "PAYMENT_PENDING");

    for (UUID bad : List.of(notJson, unknownType, paymentTypeOnSeatTopic)) {
      assertThat(KafkaTestSupport.consumeKey("seat-inventory.replies.DLT", bad.toString(), 1, Duration.ofSeconds(1))).as("DLT of %s", bad).hasSize(1);
    }
    assertThat(KafkaTestSupport.consumeKey("payment.replies.DLT", seatTypeOnPaymentTopic.toString(), 1, Duration.ofSeconds(1))).hasSize(1);
    assertThat(jdbc.queryForObject("select count(*) from processed_messages where message_id = ?", Integer.class, unknownTypeMessage))
        .as("a malformed reply leaves no inbox row").isZero();
  }

  /** E3: một group mới đọc topic từ đầu và gặp mọi trả lời cũ (script verify, dòng đã xóa). Ném ở đây sẽ thử ba lần rồi đẩy từng cái sang DLT. */
  @Test
  void aReplyForAnUnknownBookingOverKafkaIsConsumedAndNeverReachesTheDeadLetterTopic() {
    UUID unknown = UUID.randomUUID();
    UUID messageId = UUID.randomUUID();
    UUID good = seed(new Seed().state("PENDING").deadline(SOON));
    KafkaTestSupport.send(SEAT_REPLIES, unknown.toString(), envelopeJson(messageId, "SeatsHoldFailed", unknown.toString(), payload(unknown, "\"code\":\"SEAT_ALREADY_HELD\"")));
    send(SEAT_REPLIES, good, "SeatsHeld", "\"expiresAt\":\"2099-01-01T00:00:00Z\"");

    awaitState(good, "PAYMENT_PENDING");

    assertThat(jdbc.queryForObject("select count(*) from processed_messages where message_id = ?", Integer.class, messageId)).isEqualTo(1);
    assertThat(KafkaTestSupport.consumeKey("seat-inventory.replies.DLT", unknown.toString(), 0, Duration.ofSeconds(2))).isEmpty();
  }

  @Test
  void theThreeTopicsBookingOwnsAreDeclared() throws Exception {
    try (Admin admin = KafkaTestSupport.admin()) {
      Map<String, TopicDescription> described =
          admin.describeTopics(List.of("booking.events", "seat-inventory.replies.DLT", "payment.replies.DLT")).allTopicNames().get();
      for (TopicDescription d : described.values()) {
        assertThat(d.partitions().get(0).replicas()).as(d.name()).hasSize(1);
      }
      assertThat(described.get("booking.events").partitions()).hasSize(3);
      assertThat(described.get("seat-inventory.replies.DLT").partitions()).hasSize(1);
      assertThat(described.get("payment.replies.DLT").partitions()).hasSize(1);
    }
    assertThat(context.getBeansOfType(NewTopic.class).values().stream().map(NewTopic::name).collect(Collectors.toSet()))
        .containsExactlyInAnyOrder("booking.events", "seat-inventory.replies.DLT", "payment.replies.DLT");
  }
}
