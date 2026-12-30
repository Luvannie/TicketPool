package dev.ticketpool.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ticketpool.notification.app.FailureCode;
import dev.ticketpool.notification.persistence.NotificationRepository;
import dev.ticketpool.notification.persistence.NotificationRepository.DueNotification;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

class NotificationRepositoryTest extends NotificationIntegrationTest {

  private static final Duration LEASE = Duration.ofMinutes(2);

  @Autowired NotificationRepository repo;

  private Optional<DueNotification> lockNext() {
    return tx.execute(status -> repo.lockNextDue());
  }

  private UUID pending() {
    UUID id = UUID.randomUUID();
    repo.insert(booking(id, "alice@example.test"));
    return id;
  }

  @Test
  void aPendingRowIsDueAtOnceAndKeepsTheAddressOnlyWhilePending() {
    UUID id = pending();
    assertThat(lockNext()).hasValueSatisfying(due -> {
      assertThat(due.ticket().bookingId()).isEqualTo(id);
      assertThat(due.ticket().seats()).containsExactly("A:1:1", "A:1:2");
      assertThat(due.recipient().value()).isEqualTo("alice@example.test");
      assertThat(due.attempts()).isZero();
    });

    assertThat(repo.markSent(id)).isTrue();

    assertThat(column(id, "state")).isEqualTo("SENT");
    assertThat(column(id, "contact_email is null")).isEqualTo("true");
    assertThat(lockNext()).isEmpty();
  }

  @Test
  void aBookingWithoutAnAddressIsNoRecipientAndNeverDueButHasItsTicket() {
    UUID id = UUID.randomUUID();
    assertThat(repo.insert(booking(id, null))).isTrue();
    assertThat(column(id, "state")).isEqualTo("NO_RECIPIENT");
    assertThat(lockNext()).isEmpty();
    assertThat(repo.findTicket(id)).isPresent();
  }

  @Test
  void aSecondInsertForTheSameBookingChangesNothing() {
    UUID id = pending();
    String before = column(id, "notification");
    assertThat(repo.insert(booking(id, "bob@example.test"))).isFalse();
    assertThat(column(id, "notification")).isEqualTo(before);
  }

  @Test
  void aLeasedRowIsDueAgainOnlyAfterTheLeaseExpires() {
    UUID id = pending();
    repo.lease(id, 1, LEASE);
    assertThat(lockNext()).isEmpty();
    jdbc.update("update notification set lease_until = now() - interval '1 second' where booking_id = ?", id);
    assertThat(lockNext()).map(DueNotification::attempts).contains(1);
  }

  @Test
  void aRetryIsDueOnlyAfterItsDelay() {
    UUID id = pending();
    repo.lease(id, 1, LEASE);
    assertThat(repo.scheduleRetry(id, 1, Duration.ofMinutes(1), FailureCode.SMTP_TIMEOUT)).isTrue();
    assertThat(lockNext()).isEmpty();
    assertThat(column(id, "last_error")).isEqualTo("SMTP_TIMEOUT");
    assertThat(column(id, "lease_until is null")).isEqualTo("true");
    assertThat(column(id, "next_attempt_at between now() + interval '50 seconds' and now() + interval '61 seconds'")).isEqualTo("true");
  }

  @Test
  void aLateFailureOfAnOlderAttemptIsIgnoredButALateSuccessWins() {
    UUID id = pending();
    repo.lease(id, 2, LEASE);
    assertThat(repo.scheduleRetry(id, 1, Duration.ofSeconds(1), FailureCode.SMTP_TIMEOUT)).isFalse();
    assertThat(repo.giveUp(id, 1, FailureCode.SMTP_TIMEOUT)).isFalse();
    assertThat(repo.markSent(id)).isTrue();
    assertThat(repo.giveUp(id, 2, FailureCode.SMTP_TIMEOUT)).isFalse();
    assertThat(column(id, "state")).isEqualTo("SENT");
  }

  @Test
  void aFailedRowDropsTheAddressAndKeepsOnlyTheCode() {
    UUID id = pending();
    repo.lease(id, 6, LEASE);
    assertThat(repo.giveUp(id, 6, FailureCode.SMTP_REJECTED)).isTrue();
    assertThat(column(id, "state || ':' || last_error")).isEqualTo("FAILED:SMTP_REJECTED");
    assertThat(column(id, "contact_email is null")).isEqualTo("true");
  }

  @Test
  void theDatabaseRefusesAnAddressOutsidePending() {
    UUID id = pending();
    repo.markSent(id);
    assertThatThrownBy(() -> jdbc.update("update notification set contact_email = 'alice@example.test' where booking_id = ?", id))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void aLockedRowIsSkippedNotWaitedFor() {
    UUID first = pending();
    UUID second = pending();
    tx.executeWithoutResult(status -> {
      UUID held = repo.lockNextDue().orElseThrow().ticket().bookingId();
      UUID other = CompletableFuture.supplyAsync(() -> lockNext().orElseThrow().ticket().bookingId())
          .orTimeout(5, TimeUnit.SECONDS).join();
      assertThat(other).isNotEqualTo(held).isIn(first, second);
    });
  }
}
