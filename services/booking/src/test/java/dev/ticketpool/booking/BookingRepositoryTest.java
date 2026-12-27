package dev.ticketpool.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ticketpool.booking.app.Booking;
import dev.ticketpool.booking.app.BookingProperties;
import dev.ticketpool.booking.app.BookingState;
import dev.ticketpool.booking.app.Command;
import dev.ticketpool.booking.app.DeadlineRule;
import dev.ticketpool.booking.app.LockedBooking;
import dev.ticketpool.booking.app.Outcome;
import dev.ticketpool.booking.app.Saga;
import dev.ticketpool.booking.app.SagaInput;
import dev.ticketpool.booking.app.SagaTimeouts;
import dev.ticketpool.booking.app.Transition;
import dev.ticketpool.booking.persistence.BookingRepository;
import dev.ticketpool.booking.persistence.BookingRepository.InsertResult;
import dev.ticketpool.booking.persistence.BookingRepository.NewBooking;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.IllegalTransactionStateException;

/**
 * Năm thời lượng có năm giá trị khác nhau ở đây (mặc định đều là 30 s hoặc cặp 120/30), để một quy tắc hạn đọc nhầm khóa cấu hình
 * làm test đỏ. Các so sánh thời gian chạy trong CÙNG transaction với apply: now() của Postgres là hằng trong transaction, nên so
 * bằng đẳng thức chính xác trong SQL, không bằng khoảng.
 */
@TestPropertySource(properties = {
    "booking.hold-reply-timeout=PT31S",
    "booking.confirm-reply-timeout=PT32S",
    "booking.refund-reply-timeout=PT33S",
    "booking.payment-timeout=PT121S",
    "booking.payment-margin=PT29S"})
class BookingRepositoryTest extends BookingIntegrationTest {

  private static final SagaTimeouts TIMEOUTS = new SagaTimeouts(5);
  private static final String LATER = "now() + interval '10 minutes'";

  @Autowired BookingRepository repo;
  @Autowired BookingProperties props;

  private static NewBooking newBooking(String owner, String key, List<String> seats) {
    return new NewBooking(UUID.randomUUID(), owner, key, "b".repeat(64), UUID.randomUUID(), seats, "test_ok", 5000, "USD",
        "alice@example.test", "trace-new");
  }

  private LockedBooking created(NewBooking n) {
    return ((InsertResult.Created) repo.insert(n)).locked();
  }

  private LockedBooking lock(UUID id) {
    return repo.lock(id).orElseThrow();
  }

  private Booking step(UUID id, SagaInput input) {
    LockedBooking locked = lock(id);
    return repo.apply(locked, Saga.step(locked.booking(), input, TIMEOUTS));
  }

  private boolean sql(String condition, UUID id) {
    return Boolean.TRUE.equals(jdbc.queryForObject("select " + condition + " from booking where id = ?", Boolean.class, id));
  }

  private Instant dbInstant(String expression) {
    return jdbc.queryForObject("select " + expression, OffsetDateTime.class).toInstant();
  }

  private Transition withHold(DeadlineRule rule, Instant hold) {
    return new Transition(false, BookingState.PAYMENT_PENDING, null, null, 0, false, rule, hold, List.of(), Optional.empty());
  }

  @Test
  void insertCreatesAPendingRowAndReturnsItLocked() {
    NewBooking n = newBooking("alice", "k1", List.of("A:1:3", "A:1:1", "A:2:2"));

    tx.executeWithoutResult(status -> {
      InsertResult result = repo.insert(n);

      assertThat(result).isInstanceOf(InsertResult.Created.class);
      LockedBooking locked = ((InsertResult.Created) result).locked();
      assertThat(locked.id()).isEqualTo(n.id());
      Booking b = locked.booking();
      assertThat(b.id()).isEqualTo(n.id());
      assertThat(b.owner()).isEqualTo("alice");
      assertThat(b.eventId()).isEqualTo(n.eventId());
      assertThat(b.seats()).containsExactly("A:1:3", "A:1:1", "A:2:2");
      assertThat(b.paymentToken()).isEqualTo("test_ok");
      assertThat(b.amountMinor()).isEqualTo(5000);
      assertThat(b.currency()).isEqualTo("USD");
      assertThat(b.contactEmail()).isEqualTo("alice@example.test");
      assertThat(b.traceId()).isEqualTo("trace-new");
      assertThat(b.state()).isEqualTo(BookingState.PENDING);
      assertThat(b.outcome()).isNull();
      assertThat(b.failureCode()).isNull();
      assertThat(b.holdExpiresAt()).isNull();
      assertThat(b.deadlineAt()).as("the snapshot carries the hold-reply deadline the INSERT wrote").isEqualTo(dbInstant("now() + interval '31 seconds'"));
      assertThat(b.attempts()).isZero();
      assertThat(b.attention()).isFalse();
      assertThat(b.due()).isFalse();
      assertThat(sql("deadline_at = now() + interval '31 seconds'", n.id())).as("hold-reply deadline from the Postgres clock").isTrue();
      assertThat(sql("request_hash = repeat('b', 64) and idempotency_key = 'k1'", n.id())).isTrue();
    });

    assertThat(jdbc.queryForObject("select count(*) from booking where state = 'PENDING'", Integer.class)).isEqualTo(1);
  }

  @Test
  void findCarriesTheDeadlineColumnAndNullWhereTheRowHasNone() {
    UUID waiting = seed(new Seed().state("PAYMENT_PENDING").hold(LATER).deadline("now() + interval '90 seconds'"));
    UUID done = seed(new Seed().state("CONFIRMED").hold(LATER));

    Instant column = jdbc.queryForObject("select deadline_at from booking where id = ?", OffsetDateTime.class, waiting).toInstant();

    assertThat(repo.find(waiting).orElseThrow().deadlineAt()).isEqualTo(column);
    assertThat(repo.find(done).orElseThrow().deadlineAt()).isNull();
  }

  @Test
  void insertWithTheSameOwnerAndKeyReturnsExistingWithoutADuplicateKeyError() {
    NewBooking first = newBooking("alice", "same", List.of("A:1:1"));
    NewBooking second = newBooking("alice", "same", List.of("A:9:9"));
    tx.executeWithoutResult(status -> repo.insert(first));

    tx.executeWithoutResult(status -> {
      InsertResult result = repo.insert(second);

      assertThat(result).isInstanceOf(InsertResult.Existing.class);
      InsertResult.Existing existing = (InsertResult.Existing) result;
      assertThat(existing.booking().id()).isEqualTo(first.id());
      assertThat(existing.booking().seats()).containsExactly("A:1:1");
      assertThat(existing.requestHash()).isEqualTo("b".repeat(64));
      assertThat(jdbc.queryForObject("select count(*) from booking", Integer.class))
          .as("the transaction is still usable: no aborted-transaction error").isEqualTo(1);
    });

    NewBooking otherOwner = newBooking("bob", "same", List.of("A:1:1"));
    tx.executeWithoutResult(status -> assertThat(repo.insert(otherOwner)).isInstanceOf(InsertResult.Created.class));
    assertThat(jdbc.queryForObject("select count(*) from booking", Integer.class)).isEqualTo(2);
  }

  @Test
  void aSecondInsertInsideTheSameTransactionAlsoReturnsExisting() {
    NewBooking first = newBooking("alice", "twice", List.of("A:1:1"));
    NewBooking second = newBooking("alice", "twice", List.of("A:1:1"));

    tx.executeWithoutResult(status -> {
      assertThat(repo.insert(first)).isInstanceOf(InsertResult.Created.class);
      assertThat(repo.insert(second)).isInstanceOf(InsertResult.Existing.class);
    });

    assertThat(jdbc.queryForObject("select count(*) from booking", Integer.class)).isEqualTo(1);
  }

  @Test
  void lockOfAnUnknownIdIsEmpty() {
    tx.executeWithoutResult(status -> assertThat(repo.lock(UUID.randomUUID())).isEmpty());
  }

  @Test
  void lockReturnsTheCurrentRow() {
    UUID id = seed(new Seed().state("CONFIRMING").attempts(3).hold(LATER).deadline("now() - interval '5 seconds'"));

    tx.executeWithoutResult(status -> {
      Booking b = lock(id).booking();

      assertThat(b.state()).isEqualTo(BookingState.CONFIRMING);
      assertThat(b.attempts()).isEqualTo(3);
      assertThat(b.holdExpiresAt()).isNotNull();
      assertThat(b.due()).as("deadline already passed").isTrue();
    });
  }

  @Test
  void lockHoldsTheRowAgainstOtherConnectionsUntilTheTransactionEnds() {
    UUID id = seed(new Seed().state("CONFIRMING").hold(LATER).deadline("now() + interval '1 minute'"));

    tx.executeWithoutResult(status -> {
      lock(id);
      List<UUID> visibleToOthers = CompletableFuture.supplyAsync(() -> jdbc.queryForList(
          "select id from booking where id = ? for update skip locked", UUID.class, id)).orTimeout(20, TimeUnit.SECONDS).join();
      assertThat(visibleToOthers).as("another connection cannot take the row while this transaction holds it").isEmpty();
    });

    assertThat(jdbc.queryForList("select id from booking where id = ? for update skip locked", UUID.class, id))
        .as("free again after commit").containsExactly(id);
  }

  @Test
  void lockInsertAndApplyRefuseToRunWithoutATransaction() {
    UUID id = seed(new Seed().state("CONFIRMING").hold(LATER).deadline("now() + interval '1 minute'"));
    LockedBooking token = tx.execute(status -> lock(id));

    assertThatThrownBy(() -> repo.lock(id)).isInstanceOf(IllegalTransactionStateException.class);
    assertThatThrownBy(() -> repo.insert(newBooking("alice", "none", List.of("A:1:1")))).isInstanceOf(IllegalTransactionStateException.class);
    assertThatThrownBy(() -> repo.apply(token, Saga.create())).isInstanceOf(IllegalTransactionStateException.class);
  }

  @Test
  void findReadsTheRowWithoutLockingAndIsEmptyForAnUnknownId() {
    UUID id = seed(new Seed().state("CONFIRMED"));

    assertThat(repo.find(id)).hasValueSatisfying(b -> {
      assertThat(b.id()).isEqualTo(id);
      assertThat(b.state()).isEqualTo(BookingState.CONFIRMED);
      assertThat(b.due()).as("no deadline is never due").isFalse();
    });
    assertThat(repo.find(UUID.randomUUID())).isEmpty();
  }

  @ParameterizedTest(name = "{0}")
  @CsvSource({
      "HOLD_REPLY,     PENDING,         31",
      "CONFIRM_REPLY,  PAYMENT_PENDING, 32",
      "REFUND_REPLY,   CONFIRMING,      33"})
  void applyWritesTheDeadlineFromThePostgresClock(DeadlineRule rule, String fromState, int seconds) {
    UUID id = seed(new Seed().state(fromState).hold("PENDING".equals(fromState) ? null : LATER));
    SagaInput input = switch (rule) {
      case HOLD_REPLY -> null;
      case CONFIRM_REPLY -> new SagaInput.PaymentSucceeded();
      default -> new SagaInput.SeatsConfirmFailed("HOLD_EXPIRED");
    };

    tx.executeWithoutResult(status -> {
      LockedBooking locked = lock(id);
      Transition t = input == null ? Saga.create() : Saga.step(locked.booking(), input, TIMEOUTS);
      assertThat(t.deadline()).isEqualTo(rule);

      repo.apply(locked, t);

      assertThat(sql("deadline_at = now() + interval '" + seconds + " seconds'", id)).isTrue();
    });
  }

  @Test
  void applyWithoutADeadlineClearsItAndAnIgnoredStepKeepsIt() {
    UUID id = seed(new Seed().state("CONFIRMING").hold(LATER).deadline("now() + interval '1 minute'"));

    tx.executeWithoutResult(status -> {
      LockedBooking locked = lock(id);
      repo.apply(locked, Transition.ignored(locked.booking()));
      assertThat(sql("deadline_at is not null", id)).as("UNCHANGED keeps the deadline").isTrue();

      Booking done = repo.apply(locked, Saga.step(locked.booking(), new SagaInput.SeatsConfirmed(), TIMEOUTS));

      assertThat(done.state()).isEqualTo(BookingState.CONFIRMED);
      assertThat(sql("deadline_at is null", id)).as("NONE clears the deadline").isTrue();
    });
  }

  @ParameterizedTest(name = "hold expires in {0} s")
  @CsvSource({"600", "60", "10"})
  void paymentWindowIsTheEarlierOfTimeoutAndHoldExpiryMinusMargin(int holdSeconds) {
    UUID id = seed(new Seed().state("PENDING").deadline("now() + interval '31 seconds'"));

    tx.executeWithoutResult(status -> {
      Instant held = dbInstant("now() + interval '1 second' * " + holdSeconds);
      long expectedSeconds = Math.min(props.paymentTimeout().toSeconds(), holdSeconds - props.paymentMargin().toSeconds());

      Booking after = step(id, new SagaInput.SeatsHeld(held));

      assertThat(after.state()).isEqualTo(BookingState.PAYMENT_PENDING);
      assertThat(after.holdExpiresAt()).isEqualTo(held);
      assertThat(after.deadlineAt()).as("the snapshot returned by apply carries the payment deadline the UPDATE wrote")
          .isEqualTo(dbInstant("now() + interval '" + expectedSeconds + " seconds'"));
      assertThat(sql("deadline_at = now() + interval '" + expectedSeconds + " seconds'", id))
          .as("the deadline is now() + %d s (timeout 121, hold %d, margin 29)", expectedSeconds, holdSeconds).isTrue();
      assertThat(after.due()).as("a hold that expires within the margin leaves a deadline already in the past (E20)")
          .isEqualTo(expectedSeconds <= 0);
    });
  }

  @Test
  void paymentWindowUsesTheHoldExpiryTheSeatsHeldCarriesEvenWhenTheColumnIsStillNull() {
    UUID id = seed(new Seed().state("PENDING").deadline("now() + interval '31 seconds'"));
    assertThat(sql("hold_expires_at is null", id)).isTrue();

    tx.executeWithoutResult(status -> {
      Instant held = dbInstant("now() + interval '60 seconds'");

      step(id, new SagaInput.SeatsHeld(held));

      assertThat(sql("deadline_at = hold_expires_at - interval '29 seconds'", id))
          .as("min(now()+121s, expiresAt-29s) is expiresAt-29s; computed from the old NULL column it would be now()+121s").isTrue();
      assertThat(sql("deadline_at < now() + interval '121 seconds'", id)).isTrue();
    });
  }

  @Test
  void paymentWindowIgnoresAnOlderHoldExpiryThatIsStillInTheColumn() {
    UUID id = seed(new Seed().state("PENDING").hold("now() + interval '2 hours'").deadline("now() + interval '31 seconds'"));

    tx.executeWithoutResult(status -> {
      Instant held = dbInstant("now() + interval '60 seconds'");

      step(id, new SagaInput.SeatsHeld(held));

      assertThat(sql("deadline_at = now() + interval '31 seconds'", id)).as("60 s - 29 s margin").isTrue();
      assertThat(jdbc.queryForObject("select hold_expires_at from booking where id = ?", OffsetDateTime.class, id).toInstant())
          .as("the column takes the new value").isEqualTo(held);
    });
  }

  @Test
  void aPaymentWindowWithoutAHoldExpiryIsRejectedInsteadOfLosingTheMargin() {
    UUID id = seed(new Seed().state("PENDING"));

    assertThatThrownBy(() -> tx.executeWithoutResult(status -> repo.apply(lock(id), withHold(DeadlineRule.PAYMENT_WINDOW, null))))
        .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("PAYMENT_WINDOW");
  }

  @Test
  void aTransitionWithNoHoldExpiryKeepsTheOneInTheColumn() {
    UUID id = seed(new Seed().state("CONFIRMING").hold("now() + interval '5 minutes'").deadline("now() + interval '1 minute'"));
    Instant before = jdbc.queryForObject("select hold_expires_at from booking where id = ?", OffsetDateTime.class, id).toInstant();
    Transition resend = new Transition(false, BookingState.CONFIRMING, null, null, 1, false, DeadlineRule.CONFIRM_REPLY, null,
        List.of(new Command.ConfirmSeats()), Optional.empty());

    tx.executeWithoutResult(status -> repo.apply(lock(id), resend));

    assertThat(jdbc.queryForObject("select hold_expires_at from booking where id = ?", OffsetDateTime.class, id).toInstant()).isEqualTo(before);
    assertThat(jdbc.queryForObject("select attempts from booking where id = ?", Integer.class, id)).isEqualTo(1);
  }

  @Test
  void applyClearsAttentionAndWritesAttempts() {
    UUID stuck = seed(new Seed().state("CONFIRMING").attempts(5).attention().hold(LATER));
    UUID retrying = seed(new Seed().state("CONFIRMING").attempts(2).hold(LATER).deadline("now() - interval '1 second'"));

    tx.executeWithoutResult(status -> {
      Booking refunding = step(stuck, new SagaInput.SeatsConfirmFailed("HOLD_EXPIRED"));
      assertThat(refunding.state()).isEqualTo(BookingState.REFUNDING);
      assertThat(refunding.outcome()).isEqualTo(Outcome.EXPIRED);
      assertThat(refunding.attention()).as("a late reply moves the booking and clears attention (E7)").isFalse();
      assertThat(refunding.attempts()).as("attempts restart at 0 on a state change (E5)").isZero();

      Booking again = step(retrying, new SagaInput.Deadline());
      assertThat(again.attempts()).isEqualTo(3);
      assertThat(again.attention()).isFalse();
    });

    assertThat(jdbc.queryForObject("select attention from booking where id = ?", Boolean.class, stuck)).isFalse();
    assertThat(jdbc.queryForObject("select attempts from booking where id = ?", Integer.class, retrying)).isEqualTo(3);
  }

  @Test
  void applyAtTheCapRaisesAttentionAndDropsTheDeadlineSoTheJobSkipsTheRow() {
    UUID id = seed(new Seed().state("CONFIRMING").attempts(5).hold(LATER).deadline("now() - interval '1 second'"));
    assertThat(repo.dueIds(10)).containsExactly(id);

    tx.executeWithoutResult(status -> {
      Booking after = step(id, new SagaInput.Deadline());
      assertThat(after.attention()).isTrue();
      assertThat(after.attempts()).isEqualTo(5);
      assertThat(after.due()).isFalse();
    });

    assertThat(sql("deadline_at is null and attention", id)).isTrue();
    assertThat(repo.dueIds(10)).isEmpty();
  }

  @Test
  void applyWritesTheTerminalFieldsAndReturnsTheNewRow() {
    UUID id = seed(new Seed().state("PAYMENT_PENDING").hold(LATER).deadline("now() + interval '1 minute'"));

    Booking failed = tx.execute(status -> step(id, new SagaInput.PaymentFailed("CARD_DECLINED")));

    assertThat(failed.state()).isEqualTo(BookingState.FAILED);
    assertThat(failed.failureCode()).isEqualTo("CARD_DECLINED");
    assertThat(failed.outcome()).isNull();
    assertThat(failed.updatedAt()).isAfterOrEqualTo(failed.createdAt());
    assertThat(sql("state = 'FAILED' and failure_code = 'CARD_DECLINED' and deadline_at is null and not attention", id)).isTrue();
    assertThat(repo.find(id)).contains(failed);
  }

  @Test
  void dueIdsReturnsOnlyDueNonAttentionRowsOldestFirstUpToTheLimit() {
    UUID newest = seed(new Seed().state("CONFIRMING").hold(LATER).deadline("now() - interval '100 seconds'"));
    UUID oldest = seed(new Seed().state("CONFIRMING").hold(LATER).deadline("now() - interval '300 seconds'"));
    UUID middle = seed(new Seed().state("PAYMENT_PENDING").hold(LATER).deadline("now() - interval '200 seconds'"));
    seed(new Seed().state("CONFIRMING").hold(LATER).deadline("now() + interval '1 hour'"));
    seed(new Seed().state("CONFIRMING").hold(LATER).attention().deadline("now() - interval '400 seconds'"));
    seed(new Seed().state("CONFIRMED"));

    assertThat(repo.dueIds(10)).containsExactly(oldest, middle, newest);
    assertThat(repo.dueIds(2)).containsExactly(oldest, middle);
    assertThat(repo.dueIds(0)).isEmpty();
  }

  @Test
  void postponePushesADueRowBackByTheGivenDuration() {
    UUID id = seed(new Seed().state("CONFIRMING").hold(LATER).deadline("now() - interval '5 seconds'"));
    assertThat(repo.dueIds(10)).containsExactly(id);

    tx.executeWithoutResult(status -> {
      repo.postpone(id, Duration.ofSeconds(60));

      assertThat(sql("deadline_at = now() + interval '60 seconds'", id)).isTrue();
    });

    assertThat(repo.dueIds(10)).isEmpty();
  }

  @Test
  void postponeLeavesARowThatWasMovedOnInTheMeantimeAlone() {
    UUID finished = seed(new Seed().state("CONFIRMED"));
    UUID fresh = seed(new Seed().state("CONFIRMING").hold(LATER).deadline("now() + interval '20 seconds'"));
    UUID stuck = seed(new Seed().state("CONFIRMING").attempts(5).attention().hold(LATER));

    repo.postpone(finished, Duration.ofSeconds(60));
    repo.postpone(fresh, Duration.ofSeconds(60));
    repo.postpone(stuck, Duration.ofSeconds(60));

    assertThat(sql("deadline_at is null", finished)).as("a finished booking may not get a deadline (V1 check)").isTrue();
    assertThat(sql("deadline_at < now() + interval '30 seconds'", fresh)).as("a deadline that is not due is not pushed").isTrue();
    assertThat(sql("deadline_at is null and attention", stuck)).isTrue();
  }
}
