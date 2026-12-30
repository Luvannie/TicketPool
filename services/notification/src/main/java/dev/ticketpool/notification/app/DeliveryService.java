package dev.ticketpool.notification.app;

import dev.ticketpool.notification.app.DeliveryPolicy.Attempt;
import dev.ticketpool.notification.app.DeliveryPolicy.GiveUp;
import dev.ticketpool.notification.app.DeliveryPolicy.RetryAfter;
import dev.ticketpool.notification.app.DeliveryPolicy.Sent;
import dev.ticketpool.notification.persistence.NotificationRepository;
import dev.ticketpool.notification.persistence.NotificationRepository.DueNotification;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Claim in one transaction, send in none, record in another. A crash between send and record sends the mail again after the lease. */
@Service
public class DeliveryService {

  private static final Logger log = LoggerFactory.getLogger(DeliveryService.class);

  private record Claimed(DueNotification due, int attempt) {}

  private final NotificationRepository repo;
  private final DeliveryPolicy policy;
  private final Duration lease;
  private final MailSender sender;
  private final TransactionTemplate tx;
  private volatile boolean closing;

  public DeliveryService(NotificationRepository repo, NotificationProperties properties, MailSender sender, PlatformTransactionManager tm) {
    this.repo = repo;
    this.policy = new DeliveryPolicy(properties.delivery().backoff());
    this.lease = properties.delivery().lease();
    this.sender = sender;
    this.tx = new TransactionTemplate(tm);
  }

  public void runDue() {
    while (!closing && deliverNext()) {
      // one row per turn
    }
  }

  /** Comes before the scheduler waits for its running job, so that the job ends after the mail in flight and not after the whole backlog. */
  @EventListener(ContextClosedEvent.class)
  void stopClaiming() {
    closing = true;
  }

  /** false when nothing is due. */
  public boolean deliverNext() {
    Optional<Claimed> claimed = tx.execute(status -> claim());
    claimed.ifPresent(this::deliver);
    return claimed.isPresent();
  }

  private Optional<Claimed> claim() {
    while (true) {
      Optional<DueNotification> next = repo.lockNextDue();
      if (next.isEmpty()) {
        return Optional.empty();
      }
      DueNotification due = next.get();
      UUID id = due.ticket().bookingId();
      switch (policy.onClaim(due.attempts())) {
        case Attempt(int number) -> {
          repo.lease(id, number, lease);
          return Optional.of(new Claimed(due, number));
        }
        case GiveUp(FailureCode code) -> {
          repo.giveUp(id, due.attempts(), code);
          log.warn("ticket mail given up bookingId={} attempts={} code={}", id, due.attempts(), code);
        }
      }
    }
  }

  private void deliver(Claimed claimed) {
    UUID id = claimed.due().ticket().bookingId();
    int attempt = claimed.attempt();
    SendResult result = send(TicketMail.of(claimed.due().ticket(), claimed.due().recipient()));
    boolean recorded = Boolean.TRUE.equals(tx.execute(status -> switch (policy.onResult(attempt, result)) {
      case Sent _ -> repo.markSent(id);
      case RetryAfter(Duration delay, FailureCode code) -> repo.scheduleRetry(id, attempt, delay, code);
      case GiveUp(FailureCode code) -> repo.giveUp(id, attempt, code);
    }));
    log.info("ticket mail bookingId={} attempt={} result={} recorded={}", id, attempt, result, recorded);
  }

  private SendResult send(TicketMail mail) {
    try {
      return sender.send(mail);
    } catch (RuntimeException e) {
      log.error("ticket mail failed unexpectedly bookingId={} error={}", mail.bookingId(), e.getClass().getName());
      return new SendResult.Refused(FailureCode.INTERNAL);
    }
  }
}
