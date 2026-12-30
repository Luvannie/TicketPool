package dev.ticketpool.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.zaxxer.hikari.HikariDataSource;
import dev.ticketpool.notification.app.DeliveryService;
import dev.ticketpool.notification.app.NotificationProperties;
import dev.ticketpool.notification.app.SendResult;
import dev.ticketpool.notification.mail.FakeSmtpServer;
import dev.ticketpool.notification.persistence.NotificationRepository;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.builder.SpringApplicationBuilder;

class DeliveryShutdownTest extends NotificationIntegrationTest {

  private static final int BACKLOG = 40;

  @Autowired NotificationRepository repo;
  @Autowired NotificationProperties shipped;

  /** A second application on the same database, with timeouts of 0.5 s, 2 s and 0.5 s (longest send 21 s) and a shutdown phase of 32 s (the check needs at least 31 s). The backlog needs 40 s, so the phase ends in the middle of a mail: only a job that stops claiming leaves in time. */
  @Test
  void aStopDuringABacklogFinishesTheMailInFlightAndClaimsNoOther() throws Exception {
    for (int i = 0; i < BACKLOG; i++) {
      repo.insert(booking(UUID.randomUUID(), "zz-stop@example.test"));
    }
    HikariDataSource db = jdbc.getDataSource().unwrap(HikariDataSource.class);
    List<String> mailed = new ArrayList<>();
    try (var server = new FakeSmtpServer(FakeSmtpServer.Mode.ACCEPT, Duration.ofSeconds(1))) {
      var app = new SpringApplicationBuilder(NotificationApplication.class).run("--server.port=0", "--spring.kafka.listener.auto-startup=false",
          "--spring.lifecycle.timeout-per-shutdown-phase=32s", "--notification.mail.connect-timeout=500ms", "--notification.mail.read-timeout=2s",
          "--notification.mail.write-timeout=500ms", "--spring.datasource.url=" + db.getJdbcUrl(), "--spring.datasource.username=" + db.getUsername(),
          "--spring.datasource.password=" + db.getPassword(), "--notification.mail.smtp-host=127.0.0.1", "--notification.mail.smtp-port=" + server.port());
      int before;
      try {
        await().atMost(Duration.ofSeconds(20)).until(() -> !server.mails.isEmpty());
      } finally {
        before = server.mails.size();
        app.close();
      }
      assertThat(rows("state = 'PENDING' and lease_until is not null")).as("rows still leased by the stopped instance").isZero();
      assertThat(server.mails.size() - before).as("mails begun during the stop").isLessThanOrEqualTo(1);
      assertThat(rows("state = 'SENT'")).as("every mail the server took is recorded").isEqualTo(server.mails.size());
      server.mails.forEach(mail -> mail.lines().filter(line -> line.startsWith("Message-ID:")).map(line -> line.replaceAll(".*<(.*)@.*", "$1")).forEach(mailed::add));
    }

    new DeliveryService(repo, shipped, mail -> {
      mailed.add(mail.bookingId().toString());
      return new SendResult.Delivered();
    }, tm).runDue();

    assertThat(mailed).as("the next instance mails the rest, nobody twice").hasSize(BACKLOG).doesNotHaveDuplicates();
  }

  private int rows(String condition) {
    return jdbc.queryForObject("select count(*) from notification where " + condition, Integer.class);
  }
}
