package dev.ticketpool.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import dev.ticketpool.messaging.KafkaTestSupport;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.admin.OffsetSpec;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.errors.TopicExistsException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;

/** The only class that starts the listener on the shared broker; its context is closed afterwards so the group is free. */
@TestPropertySource(properties = "spring.kafka.listener.auto-startup=true")
@ExtendWith(OutputCaptureExtension.class)
@DirtiesContext
class BookingEventsKafkaTest extends NotificationIntegrationTest {

  @BeforeEach
  void listening() {
    KafkaGroup.awaitCommitted(KafkaTestSupport.bootstrapServers());
  }

  private static final String DEAD_LETTER_TOPIC = EventJson.TOPIC + ".DLT";
  private static final int PARTITIONS = 3;

  /** The test broker does not create topics by itself: a dead-letter copy could only be seen if the topic exists, so the test makes it. */
  private static void createDeadLetterTopic() throws Exception {
    try (var admin = KafkaTestSupport.admin()) {
      admin.createTopics(List.of(new NewTopic(DEAD_LETTER_TOPIC, PARTITIONS, (short) 1))).all().get();
    } catch (ExecutionException e) {
      if (!(e.getCause() instanceof TopicExistsException)) {
        throw e;
      }
    }
  }

  /** The records ever written to the dead-letter topic. An unknown topic is an exception here, so zero cannot mean "no such topic". */
  private static long deadLetters() throws Exception {
    Map<TopicPartition, OffsetSpec> latest = new HashMap<>();
    for (int partition = 0; partition < PARTITIONS; partition++) {
      latest.put(new TopicPartition(DEAD_LETTER_TOPIC, partition), OffsetSpec.latest());
    }
    try (var admin = KafkaTestSupport.admin()) {
      return admin.listOffsets(latest).all().get().values().stream().mapToLong(info -> info.offset()).sum();
    }
  }

  private void awaitRow(UUID id) {
    await().atMost(Duration.ofSeconds(60)).until(() ->
        jdbc.queryForObject("select count(*) from notification where booking_id = ?", Integer.class, id) == 1);
  }

  /** All records share one key, so one partition: the good one arrives only if every bad one before it was passed. */
  @Test
  void poisonRecordsAreLoggedShortAndSkippedAndThePartitionMovesOn(CapturedOutput output) throws Exception {
    createDeadLetterTopic();
    UUID good = UUID.randomUUID();
    String key = good.toString();
    String secret = "zz-poison@example.test";
    KafkaTestSupport.send(EventJson.TOPIC, key, "not json " + secret);
    KafkaTestSupport.send(EventJson.TOPIC, key, null);
    KafkaTestSupport.send(EventJson.TOPIC, key, EventJson.envelope(UUID.randomUUID(), "Bogus", good, "\"contactEmail\":\"" + secret + "\""));
    KafkaTestSupport.send(EventJson.TOPIC, key, EventJson.envelope(UUID.randomUUID(), "BookingConfirmed", good, "\"contactEmail\":\"" + secret + "\""));
    KafkaTestSupport.send(EventJson.TOPIC, key, EventJson.confirmed(UUID.randomUUID(), good, "\"alice@example.test\""));

    awaitRow(good);

    assertThat(deadLetters()).as("poison records are skipped, not copied to a dead-letter topic").isZero();
    assertThat(output.getOut().lines().filter(line -> line.contains("booking.events record skipped"))).hasSize(4)
        .allSatisfy(line -> assertThat(line).hasSizeLessThan(400).contains("partition=", "offset="));
    assertThat(output.getAll()).doesNotContain(secret);
  }

  /** States Spring has no translation for: jOOQ's own exception comes out of the insert, and it is a database failure all the same. */
  @ParameterizedTest
  @ValueSource(strings = {"25006", "25P03", "XX000", "XX001"})
  void aDatabaseFailureSpringCannotNameIsRetriedToo(String sqlState, CapturedOutput output) {
    UUID id = UUID.randomUUID();
    jdbc.execute("create or replace function zz_fail() returns trigger language plpgsql as $$ begin raise exception 'row %', new.contact_email using errcode = '"
        + sqlState + "'; end $$");
    jdbc.execute("create trigger zz_fail before insert on notification for each row execute function zz_fail()");
    try {
      KafkaTestSupport.send(EventJson.TOPIC, id.toString(), EventJson.confirmed(UUID.randomUUID(), id, "\"zz-state@example.test\""));
      await().atMost(Duration.ofSeconds(30)).until(() -> output.getAll().contains("booking.events record "));
      assertThat(output.getAll()).contains("record waits for the database").doesNotContain("record skipped");
    } finally {
      jdbc.execute("drop trigger zz_fail on notification");
    }
    awaitRow(id);
    assertThat(output.getAll()).doesNotContain("zz-state");
  }

  /** A missing table stands for any database outage: the record must wait, not be skipped. */
  @Test
  void aDatabaseFailureIsRetriedUntilItEndsAndNothingIsLost(CapturedOutput output) {
    UUID id = UUID.randomUUID();
    jdbc.execute("alter table notification rename to notification_away");
    try {
      KafkaTestSupport.send(EventJson.TOPIC, id.toString(), EventJson.confirmed(UUID.randomUUID(), id, "\"zz-retry@example.test\""));
      await().atMost(Duration.ofSeconds(30)).until(() -> output.getAll().contains("record waits for the database"));
    } finally {
      jdbc.execute("alter table notification_away rename to notification");
    }
    awaitRow(id);
    assertThat(output.getAll()).doesNotContain("zz-retry");
  }
}
