package dev.ticketpool.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import dev.ticketpool.messaging.KafkaTestSupport;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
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

  private void awaitRow(UUID id) {
    await().atMost(Duration.ofSeconds(60)).until(() ->
        jdbc.queryForObject("select count(*) from notification where booking_id = ?", Integer.class, id) == 1);
  }

  /** All records share one key, so one partition: the good one arrives only if every bad one before it was passed. */
  @Test
  void poisonRecordsAreLoggedShortAndSkippedAndThePartitionMovesOn(CapturedOutput output) {
    UUID good = UUID.randomUUID();
    String key = good.toString();
    String secret = "zz-poison@example.test";
    KafkaTestSupport.send(EventJson.TOPIC, key, "not json " + secret);
    KafkaTestSupport.send(EventJson.TOPIC, key, null);
    KafkaTestSupport.send(EventJson.TOPIC, key, EventJson.envelope(UUID.randomUUID(), "Bogus", good, "\"contactEmail\":\"" + secret + "\""));
    KafkaTestSupport.send(EventJson.TOPIC, key, EventJson.envelope(UUID.randomUUID(), "BookingConfirmed", good, "\"contactEmail\":\"" + secret + "\""));
    KafkaTestSupport.send(EventJson.TOPIC, key, EventJson.confirmed(UUID.randomUUID(), good, "\"alice@example.test\""));

    awaitRow(good);

    assertThat(output.getOut().lines().filter(line -> line.contains("booking.events record skipped"))).hasSize(4)
        .allSatisfy(line -> assertThat(line).hasSizeLessThan(400).contains("partition=", "offset="));
    assertThat(output.getAll()).doesNotContain(secret);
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
