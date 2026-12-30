package dev.ticketpool.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import dev.ticketpool.notification.app.MailSender;
import dev.ticketpool.notification.persistence.NotificationRepository;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tag;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@TestPropertySource(properties = {"notification.delivery.enabled=true", "notification.delivery.interval=PT0.1S"})
@ExtendWith(OutputCaptureExtension.class)
@DirtiesContext
class DeliverySchedulerTest extends NotificationIntegrationTest {

  private static final List<Boolean> SENT_IN_TRANSACTION = new CopyOnWriteArrayList<>();

  /** The real job calls the real bean, which Spring may have wrapped in a transaction proxy: this is where the unit test of the service cannot look. */
  @TestConfiguration(proxyBeanMethods = false)
  static class RecordingSender {

    @Bean
    @Primary
    MailSender recording(@Qualifier("mailSender") MailSender real) {
      return mail -> {
        SENT_IN_TRANSACTION.add(TransactionSynchronizationManager.isActualTransactionActive());
        return real.send(mail);
      };
    }
  }

  @Autowired NotificationRepository repo;
  @Autowired MeterRegistry meters;

  @Test
  void theJobRunsByItselfAndSurvivesADatabaseFailure(CapturedOutput output) {
    jdbc.execute("alter table notification rename to notification_away");
    try {
      await().atMost(Duration.ofSeconds(20)).until(() -> output.getAll().contains("delivery run failed"));
    } finally {
      jdbc.execute("alter table notification_away rename to notification");
    }
    UUID id = UUID.randomUUID();
    repo.insert(booking(id, "alice@example.test"));
    await().atMost(Duration.ofSeconds(20)).until(() -> "SENT".equals(column(id, "state")));
    assertThat(output.getAll()).contains("ticket mail logged bookingId=" + id).doesNotContain("alice@").doesNotContain("example.test");
    assertThat(SENT_IN_TRANSACTION).isNotEmpty().containsOnly(false);
    assertThat(meters.find("tasks.scheduled.execution").timers()).as("the metric of the job itself is among those scanned").isNotEmpty();
    assertThat(meters.getMeters().stream().flatMap(meter -> Stream.concat(Stream.of(meter.getId().getName()), meter.getId().getTags().stream().map(Tag::getValue))))
        .noneMatch(text -> text.contains("alice") || text.contains("example.test"));
  }
}
