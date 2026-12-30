package dev.ticketpool.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;
import dev.ticketpool.notification.app.DeliveryService;
import dev.ticketpool.notification.app.FailureCode;
import dev.ticketpool.notification.app.MailSender;
import dev.ticketpool.notification.app.NotificationProperties;
import dev.ticketpool.notification.app.SendResult;
import dev.ticketpool.notification.mail.FakeSmtpServer;
import dev.ticketpool.notification.mail.MailSenderConfig;
import dev.ticketpool.notification.persistence.NotificationRepository;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@ExtendWith(OutputCaptureExtension.class)
class DeliveryServiceTest extends NotificationIntegrationTest {

  private static final SendResult OK = new SendResult.Delivered();
  private static final SendResult TIMEOUT = new SendResult.Refused(FailureCode.SMTP_TIMEOUT);

  @Autowired NotificationRepository repo;
  @Autowired NotificationProperties shipped;

  private final List<UUID> sent = new CopyOnWriteArrayList<>();

  private DeliveryService service(MailSender sender) {
    return new DeliveryService(repo, TestProperties.defaults(), mail -> {
      sent.add(mail.bookingId());
      return sender.send(mail);
    }, tm);
  }

  private UUID pending() {
    UUID id = UUID.randomUUID();
    repo.insert(booking(id, "zz-delivery@example.test"));
    return id;
  }

  private void makeDue(UUID id) {
    jdbc.update("update notification set next_attempt_at = now(), lease_until = null where booking_id = ? and state = 'PENDING'", id);
  }

  /** Fails after 5 s instead of waiting for ever if a sender holds the row: while a mail is on its way nothing may lock its row. */
  private void expireLease(UUID id) {
    tx.executeWithoutResult(status -> {
      jdbc.execute("set local lock_timeout = '5s'");
      jdbc.update("update notification set lease_until = now() - interval '1 second' where booking_id = ?", id);
    });
  }

  /** On another thread, so that the query gets a connection of its own and not the transaction of the sending thread, if that has one. */
  private static <T> T elsewhere(Supplier<T> query) {
    return CompletableFuture.supplyAsync(query).orTimeout(10, TimeUnit.SECONDS).join();
  }

  private double seconds(UUID id, String column) {
    return Double.parseDouble(column(id, "extract(epoch from " + column + " - now())"));
  }

  /** Holds the send until released, so the test can look at the row, or start another attempt, in the middle of it. */
  private MailSender held(CountDownLatch sending, CountDownLatch release, SendResult result) {
    return mail -> {
      sending.countDown();
      try {
        release.await();
      } catch (InterruptedException e) {
        throw new IllegalStateException(e);
      }
      return result;
    };
  }

  /**
   * Three views of "nothing is held while the mail is sent". The first is Spring's transaction of this thread and alone proves little: it
   * stays false when a plain connection is held, or when the work moves to another thread. The pool and Postgres see those too.
   */
  @Test
  void aDueMailIsSentOnceWithNoTransactionAndNoConnectionHeld(CapturedOutput output) throws Exception {
    UUID id = pending();
    HikariPoolMXBean pool = jdbc.getDataSource().unwrap(HikariDataSource.class).getHikariPoolMXBean();
    List<String> seen = new ArrayList<>();
    service(mail -> {
      seen.add("springTx=" + TransactionSynchronizationManager.isActualTransactionActive());
      seen.add("poolActive=" + pool.getActiveConnections());
      seen.add("openTransactions=" + elsewhere(() -> jdbc.queryForObject("""
          select count(*) from pg_stat_activity
          where datname = current_database() and pid <> pg_backend_pid() and state like 'idle in transaction%'""", Integer.class)));
      seen.add("committedClaim=" + elsewhere(() -> column(id, "state || ':' || attempts || ':' || (lease_until > now())")));
      return OK;
    }).runDue();
    assertThat(sent).containsExactly(id);
    assertThat(seen).containsExactly("springTx=false", "poolActive=0", "openTransactions=0", "committedClaim=PENDING:1:true");
    assertThat(column(id, "state || ':' || attempts")).isEqualTo("SENT:1");
    assertThat(output.getAll()).doesNotContain("zz-delivery");
  }

  @Test
  void theLeaseIsTheConfiguredTimeCountedFromTheClaim() {
    UUID id = pending();
    List<Double> remaining = new ArrayList<>();
    service(mail -> {
      remaining.add(seconds(id, "lease_until"));
      return OK;
    }).runDue();
    double lease = TestProperties.defaults().delivery().lease().toSeconds();
    assertThat(remaining).singleElement().satisfies(left -> assertThat(left).isBetween(lease - 5, lease));
    assertThat(column(id, "lease_until is null")).isEqualTo("true");
  }

  @Test
  void sixFailuresEndInFailedAndThereIsNoSeventh(CapturedOutput output) {
    UUID id = pending();
    List<java.time.Duration> backoff = TestProperties.defaults().delivery().backoff();
    DeliveryService failing = service(mail -> TIMEOUT);
    for (int attempt = 1; attempt <= 6; attempt++) {
      assertThat(column(id, "state")).isEqualTo("PENDING");
      failing.runDue();
      assertThat(sent).hasSize(attempt);
      if (attempt < 6) {
        double delay = backoff.get(attempt - 1).toSeconds();
        assertThat(seconds(id, "next_attempt_at")).as("the delay after failure %d", attempt).isBetween(delay - 3, delay);
        makeDue(id);
      }
    }
    assertThat(column(id, "state || ':' || attempts || ':' || last_error")).isEqualTo("FAILED:6:SMTP_TIMEOUT");
    assertThat(failing.deliverNext()).isFalse();
    assertThat(sent).hasSize(6);
    assertThat(output.getAll()).doesNotContain("zz-delivery");
  }

  /** The timeouts of application.yaml, not those of TestProperties: a server may take its time to accept a mail (RFC 5321 4.5.3.2 allows minutes). */
  @Test
  void aServerThatNeedsSixSecondsToAcceptGetsOneCopy() throws Exception {
    UUID id = pending();
    try (var server = new FakeSmtpServer(FakeSmtpServer.Mode.ACCEPT, Duration.ofSeconds(6))) {
      NotificationProperties.Mail mail = shipped.mail();
      var slow = new NotificationProperties(shipped.delivery(), new NotificationProperties.Mail(mail.from(), mail.failMode(), mail.failEveryNth(),
          "127.0.0.1", server.port(), mail.connectTimeout(), mail.readTimeout(), mail.writeTimeout()));
      DeliveryService delivery = new DeliveryService(repo, slow, new MailSenderConfig().mailSender(slow), tm);
      delivery.runDue();
      makeDue(id);
      delivery.runDue();
      assertThat(server.mails).as("copies the server has").hasSize(1);
    }
    assertThat(column(id, "state || ':' || attempts")).isEqualTo("SENT:1");
  }

  @Test
  void aMailThatFailsDoesNotHoldBackTheNextOne() {
    UUID bad = pending();
    UUID good = pending();
    service(mail -> mail.bookingId().equals(bad) ? TIMEOUT : OK).runDue();
    assertThat(column(bad, "state")).isEqualTo("PENDING");
    assertThat(column(good, "state")).isEqualTo("SENT");
  }

  /** The documented limit: the mail left, the process died before the mark, the lease expires, the mail leaves again. */
  @Test
  void aCrashBetweenSendAndMarkSendsTwice() {
    UUID id = pending();
    assertThatThrownBy(() -> service(mail -> {
      throw new AssertionError("the process died here");
    }).runDue()).isInstanceOf(AssertionError.class);
    assertThat(service(mail -> OK).deliverNext()).as("the lease protects the row").isFalse();
    expireLease(id);
    service(mail -> OK).runDue();
    assertThat(sent).containsExactly(id, id);
    assertThat(column(id, "state || ':' || attempts")).isEqualTo("SENT:2");
  }

  @Test
  void aCrashInTheLastAttemptEndsInFailedWithoutAnotherSend() {
    UUID id = pending();
    jdbc.update("update notification set attempts = 6 where booking_id = ?", id);
    expireLease(id);
    service(mail -> OK).runDue();
    assertThat(sent).isEmpty();
    assertThat(column(id, "state || ':' || last_error")).isEqualTo("FAILED:ATTEMPTS_EXHAUSTED");
    assertThat(column(id, "contact_email is null")).isEqualTo("true");
  }

  @Test
  void anUnexpectedExceptionIsAFailureWithoutItsText(CapturedOutput output) {
    UUID id = pending();
    service(mail -> {
      throw new IllegalStateException("cannot mail " + mail.to().value());
    }).runDue();
    assertThat(column(id, "state || ':' || last_error")).isEqualTo("PENDING:INTERNAL");
    assertThat(output.getAll()).contains("IllegalStateException").doesNotContain("zz-delivery").doesNotContain("cannot mail");
  }

  /** The first instance is held in the middle of its send while the second one works through everything that is due. */
  @Test
  void twoInstancesNeverSendTheSameMail() throws Exception {
    List<UUID> all = Stream.generate(this::pending).limit(5).toList();
    CountDownLatch sending = new CountDownLatch(1);
    CountDownLatch release = new CountDownLatch(1);
    CompletableFuture<Void> first = CompletableFuture.runAsync(service(mail -> {
      sending.countDown();
      try {
        release.await();
      } catch (InterruptedException e) {
        throw new IllegalStateException(e);
      }
      return OK;
    })::runDue);
    try {
      assertThat(sending.await(10, TimeUnit.SECONDS)).isTrue();
      service(mail -> OK).runDue();
      assertThat(sent).containsExactlyInAnyOrderElementsOf(all);
    } finally {
      release.countDown();
    }
    first.get(10, TimeUnit.SECONDS);
    assertThat(sent).hasSize(5);
    assertThat(jdbc.queryForObject("select count(*) from notification where state = 'SENT'", Integer.class)).isEqualTo(5);
  }

  /** Attempt 1 is slow, its lease expires, attempt 2 starts; when attempt 1 finally reports a failure it must change nothing. */
  @Test
  void aSlowAttemptThatFailsAfterItsLeaseExpiredChangesNothing() throws Exception {
    UUID id = pending();
    CountDownLatch slowSending = new CountDownLatch(1);
    CountDownLatch releaseSlow = new CountDownLatch(1);
    CountDownLatch secondSending = new CountDownLatch(1);
    CountDownLatch releaseSecond = new CountDownLatch(1);
    try {
      CompletableFuture<Boolean> slow = CompletableFuture.supplyAsync(service(held(slowSending, releaseSlow, TIMEOUT))::deliverNext);
      assertThat(slowSending.await(10, TimeUnit.SECONDS)).isTrue();
      expireLease(id);
      CompletableFuture<Boolean> second = CompletableFuture.supplyAsync(service(held(secondSending, releaseSecond, OK))::deliverNext);
      assertThat(secondSending.await(10, TimeUnit.SECONDS)).isTrue();
      assertThat(column(id, "state || ':' || attempts")).isEqualTo("PENDING:2");

      releaseSlow.countDown();
      assertThat(slow.get(10, TimeUnit.SECONDS)).isTrue();

      assertThat(column(id, "state || ':' || attempts || ':' || coalesce(last_error, '-') || ':' || (lease_until > now())")).isEqualTo("PENDING:2:-:true");
      assertThat(service(mail -> OK).deliverNext()).as("the lease of attempt 2 still protects the row").isFalse();
      releaseSecond.countDown();
      assertThat(second.get(10, TimeUnit.SECONDS)).isTrue();
      assertThat(column(id, "state || ':' || attempts")).isEqualTo("SENT:2");
    } finally {
      releaseSlow.countDown();
      releaseSecond.countDown();
    }
  }
}
