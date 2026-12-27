package dev.ticketpool.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import dev.ticketpool.booking.app.BookingOutbox;
import dev.ticketpool.booking.app.DeadlineService;
import dev.ticketpool.booking.app.LockedBooking;
import dev.ticketpool.booking.app.SagaInput;
import dev.ticketpool.booking.app.SagaRunner;
import dev.ticketpool.booking.persistence.BookingRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

/**
 * Job hạn: Postgres thật, đồng hồ do test điều khiển (deadline_at đặt bằng SQL, không sleep), runOnce() gọi trực tiếp (job tắt trong mọi
 * context test). Lệnh và sự kiện đọc từ bảng outbox theo id của dòng. Spy BookingOutbox giống ReplyHandlerTest nên hai lớp dùng chung một context.
 */
class DeadlineServiceTest extends BookingIntegrationTest {

  private static final String PAST = "now() - interval '1 second'";
  /** 100 ký tự p, ba ký tự điều khiển, rồi 5000 ký tự q: sau khi cắt còn 200 ký tự và ba dấu hỏi. */
  private static final String LONG_MESSAGE = "p".repeat(100) + "\n\t\u0007" + "q".repeat(5000);

  @Autowired DeadlineService service;
  @Autowired BookingRepository repo;
  @Autowired SagaRunner runner;
  @Autowired ApplicationContext context;
  @MockitoSpyBean BookingOutbox outbox;

  private final Logger serviceLog = (Logger) LoggerFactory.getLogger(DeadlineService.class);
  private final Logger runnerLog = (Logger) LoggerFactory.getLogger(SagaRunner.class);
  private final ListAppender<ILoggingEvent> logged = new ListAppender<>();

  @BeforeEach
  void captureTheLog() {
    logged.start();
    serviceLog.addAppender(logged);
    runnerLog.addAppender(logged);
  }

  @AfterEach
  void detachTheLog() {
    serviceLog.detachAppender(logged);
    runnerLog.detachAppender(logged);
  }

  private List<String> sent(UUID id) {
    return jdbc.queryForList("select topic || '/' || type from outbox where message_key = ? order by id", String.class, id.toString());
  }

  private Map<String, Object> row(UUID id) {
    return jdbc.queryForMap("""
        select state, outcome, failure_code, attempts, attention, deadline_at is null as no_deadline,
               extract(epoch from deadline_at - now())::float8 as seconds_left
        from booking where id = ?
        """, id);
  }

  private String payloadField(UUID id, String type, String field) {
    return jdbc.queryForObject("select envelope -> 'payload' ->> ? from outbox where message_key = ? and type = ?", String.class, field, id.toString(), type);
  }

  private void makeDue(UUID id) {
    jdbc.update("update booking set deadline_at = " + PAST + " where id = ?", id);
  }

  private List<String> errors() {
    return logged.list.stream().filter(e -> e.getLevel().isGreaterOrEqual(Level.ERROR)).map(ILoggingEvent::getFormattedMessage).toList();
  }

  private boolean someTransactionWaitsForARowLock() {
    return jdbc.queryForObject("""
        select count(*) from pg_locks l join pg_stat_activity a on a.pid = l.pid
        where l.locktype = 'transactionid' and not l.granted and a.datname = current_database()
        """, Integer.class) > 0;
  }

  @Test
  void theJobIsOffInTheTestContextSoTheTestsOwnTheClock() {
    assertThat(context.containsBean("deadlineScheduler")).isFalse();
  }

  @Test
  void aRowThatIsNotDueIsLeftAlone() {
    UUID id = seed(new Seed().state("PENDING").deadline("now() + interval '1 minute'"));

    assertThat(service.runOnce()).isZero();

    assertThat(row(id)).containsEntry("state", "PENDING").containsEntry("attempts", 0);
    assertThat(sent(id)).isEmpty();
  }

  @Test
  void aDuePendingBookingFailsWithHoldTimeoutAndReleasesTheSeats() {
    UUID id = seed(new Seed().state("PENDING").deadline(PAST));

    assertThat(service.runOnce()).isEqualTo(1);

    assertThat(row(id)).containsEntry("state", "FAILED").containsEntry("failure_code", "HOLD_TIMEOUT").containsEntry("no_deadline", true);
    assertThat(sent(id)).containsExactly("seat-inventory.commands/ReleaseSeats", "booking.events/BookingFailed");
    assertThat(payloadField(id, "BookingFailed", "code")).isEqualTo("HOLD_TIMEOUT");
  }

  @Test
  void aDuePaymentPendingBookingStartsTheRefundAndReleasesTheSeats() {
    UUID id = seed(new Seed().state("PAYMENT_PENDING").hold("now() + interval '10 minutes'").deadline(PAST));

    assertThat(service.runOnce()).isEqualTo(1);

    assertThat(row(id)).containsEntry("state", "REFUNDING").containsEntry("outcome", "FAILED").containsEntry("failure_code", "PAYMENT_TIMEOUT")
        .containsEntry("attempts", 0);
    assertThat((Double) row(id).get("seconds_left")).as("the refund reply window of 30 s").isBetween(25.0, 31.0);
    assertThat(sent(id)).containsExactly("seat-inventory.commands/ReleaseSeats", "payment.commands/RefundPayment");
    assertThat(payloadField(id, "RefundPayment", "reason")).isEqualTo("PAYMENT_TIMEOUT");
  }

  @Test
  void aDueConfirmingBookingResendsConfirmSeatsWithANewMessageId() {
    UUID id = seed(new Seed().state("CONFIRMING").hold("now() + interval '10 minutes'").deadline(PAST));

    assertThat(service.runOnce()).isEqualTo(1);

    assertThat(row(id)).containsEntry("state", "CONFIRMING").containsEntry("attempts", 1).containsEntry("attention", false);
    assertThat((Double) row(id).get("seconds_left")).as("a new confirm reply window of 30 s").isBetween(25.0, 31.0);
    makeDue(id);
    assertThat(service.runOnce()).isEqualTo(1);
    assertThat(row(id)).containsEntry("attempts", 2);
    assertThat(sent(id)).containsExactly("seat-inventory.commands/ConfirmSeats", "seat-inventory.commands/ConfirmSeats");
    assertThat(jdbc.queryForObject("select count(distinct message_id) from outbox where message_key = ?", Integer.class, id.toString()))
        .as("every resend is a new message").isEqualTo(2);
  }

  @Test
  void aDueConfirmingBookingAtTheCapRaisesAttentionAndSendsNothing() {
    UUID id = seed(new Seed().state("CONFIRMING").hold("now() + interval '10 minutes'").attempts(5).deadline(PAST));

    assertThat(service.runOnce()).isEqualTo(1);

    assertThat(row(id)).containsEntry("state", "CONFIRMING").containsEntry("attempts", 5).containsEntry("attention", true)
        .containsEntry("no_deadline", true);
    assertThat(sent(id)).isEmpty();
    assertThat(errors()).as("one ERROR line, from the saga step").singleElement().asString().contains(id.toString());
    assertThat(service.runOnce()).as("the next sweep has nothing to pick").isZero();
  }

  @Test
  void aDueRefundingBookingResendsRefundPaymentAndStopsAtTheCapToo() {
    UUID id = seed(new Seed().state("REFUNDING").outcome("EXPIRED").hold("now() + interval '10 minutes'").attempts(4).deadline(PAST));

    assertThat(service.runOnce()).isEqualTo(1);

    assertThat(row(id)).containsEntry("state", "REFUNDING").containsEntry("outcome", "EXPIRED").containsEntry("attempts", 5)
        .containsEntry("attention", false);
    assertThat(sent(id)).containsExactly("payment.commands/RefundPayment");
    assertThat(payloadField(id, "RefundPayment", "reason")).isEqualTo("EXPIRED_HOLD");
    makeDue(id);

    assertThat(service.runOnce()).isEqualTo(1);

    assertThat(row(id)).containsEntry("attempts", 5).containsEntry("attention", true).containsEntry("no_deadline", true);
    assertThat(sent(id)).as("the capped step sends nothing").hasSize(1);
    assertThat(errors()).singleElement().asString().contains(id.toString());
  }

  @Test
  void anAttentionRowIsNeverPicked() {
    UUID id = seed(new Seed().state("CONFIRMING").hold("now() + interval '10 minutes'").attempts(5).attention().deadline(PAST));
    String before = jdbc.queryForObject("select booking::text from booking where id = ?", String.class, id);

    assertThat(service.runOnce()).isZero();

    assertThat(jdbc.queryForObject("select booking::text from booking where id = ?", String.class, id)).isEqualTo(before);
    assertThat(sent(id)).isEmpty();
  }

  @Test
  void aBatchIsAtMostFiftyAndTheSchedulerLoopDrainsTheRest() {
    IntStream.range(0, 120).forEach(i -> seed(new Seed().state("PENDING").deadline(PAST)));

    List<Integer> taken = new ArrayList<>();
    taken.add(service.runOnce());
    taken.add(service.runOnce());
    taken.add(service.runOnce());

    assertThat(taken).as("rows taken per pass").containsExactly(50, 50, 20);
    assertThat(jdbc.queryForObject("select count(*) from booking where state = 'FAILED'", Integer.class)).isEqualTo(120);
    assertThat(service.runOnce()).isZero();
  }

  @Test
  void eachRowHasItsOwnTransaction() {
    IntStream.range(0, 5).forEach(i -> seed(new Seed().state("PENDING").deadline(PAST)));

    assertThat(service.runOnce()).isEqualTo(5);

    assertThat(jdbc.queryForObject("select count(distinct xmin::text) from booking where state = 'FAILED'", Integer.class))
        .as("five rows, five updating transactions").isEqualTo(5);
    assertThat(jdbc.queryForObject("select count(distinct xmin::text) from outbox where type = 'BookingFailed'", Integer.class))
        .as("each event is written in the transaction of its own row").isEqualTo(5);
  }

  @Test
  void aReplyThatWinsTheRaceIsNotOverwrittenByTheDeadline() throws Exception {
    UUID id = seed(new Seed().state("PENDING").deadline(PAST));
    ExecutorService pool = Executors.newFixedThreadPool(2);
    try {
      CountDownLatch replyHoldsTheLock = new CountDownLatch(1);
      CountDownLatch commitTheReply = new CountDownLatch(1);
      Future<?> reply = pool.submit(() -> tx.executeWithoutResult(status -> {
        LockedBooking locked = repo.lock(id).orElseThrow();
        runner.run(locked, new SagaInput.SeatsHeld(Instant.parse("2099-01-01T00:00:00Z")));
        replyHoldsTheLock.countDown();
        try {
          commitTheReply.await(60, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
          Thread.currentThread().interrupt();
        }
      }));
      assertThat(replyHoldsTheLock.await(30, TimeUnit.SECONDS)).isTrue();
      Future<Integer> job = pool.submit(service::runOnce);

      await().atMost(Duration.ofSeconds(30)).until(this::someTransactionWaitsForARowLock);
      assertThat(job.isDone()).as("the job is blocked on the row the reply holds").isFalse();
      commitTheReply.countDown();
      reply.get(60, TimeUnit.SECONDS);

      assertThat(job.get(60, TimeUnit.SECONDS)).as("the job did take the row").isEqualTo(1);
      assertThat(row(id)).containsEntry("state", "PAYMENT_PENDING").containsEntry("attempts", 0).containsEntry("failure_code", null);
      assertThat(sent(id)).as("the reply's command only, the deadline did nothing").containsExactly("payment.commands/ChargePayment");
    } finally {
      pool.shutdownNow();
    }
  }

  @Test
  void aPoisonRowDoesNotBlockTheRowsAfterIt() {
    List<UUID> before = IntStream.range(0, 60).mapToObj(i -> seed(new Seed().state("PENDING").deadline("now() - interval '200 seconds'"))).toList();
    UUID poison = seed(new Seed().state("PENDING").deadline("now() - interval '100 seconds'"));
    List<UUID> after = IntStream.range(0, 59).mapToObj(i -> seed(new Seed().state("PENDING").deadline("now() - interval '50 seconds'"))).toList();
    doAnswer(invocation -> {
      Object result = invocation.callRealMethod();
      LockedBooking locked = invocation.getArgument(0);
      if (locked.id().equals(poison)) {
        throw new IllegalStateException(LONG_MESSAGE);
      }
      return result;
    }).when(outbox).send(any(), any());

    List<Integer> taken = new ArrayList<>();
    for (int pass = 0; pass < 6; pass++) {
      int taking = service.runOnce();
      taken.add(taking);
      if (taking < 50) {
        break;
      }
    }

    assertThat(taken).as("rows taken per pass, the poisoned row is in the second").containsExactly(50, 50, 20);
    assertThat(jdbc.queryForObject("select count(*) from booking where state = 'FAILED'", Integer.class)).as("every other row").isEqualTo(119);
    assertThat(row(poison)).containsEntry("state", "PENDING").containsEntry("attempts", 0);
    assertThat((Double) row(poison).get("seconds_left")).as("pushed back by the retry delay of 60 s").isBetween(50.0, 65.0);
    assertThat(sent(poison)).as("the real send ran, then the row's transaction rolled it back").isEmpty();
    assertThat(jdbc.queryForObject("select count(*) from outbox", Integer.class)).as("a release and an event for each of the 119").isEqualTo(238);
    assertThat(before).doesNotContain(poison);
    assertThat(after).doesNotContain(poison);
    assertThat(service.runOnce()).as("the poisoned row is not due again for a minute").isZero();
    assertThat(errors()).as("one ERROR line for the poisoned row").singleElement().satisfies(line -> {
      assertThat(line).contains(poison.toString()).contains("java.lang.IllegalStateException")
          .endsWith("p".repeat(100) + "???" + "q".repeat(97)).doesNotContainPattern("\\p{Cc}");
    });
    assertThat(logged.list.stream().filter(e -> e.getLevel() == Level.ERROR).map(ILoggingEvent::getThrowableProxy))
        .as("the exception object itself is never logged").containsOnlyNulls();
  }

  /** Một trigger làm MỌI câu UPDATE của dòng thỏa điều kiện ném lỗi: cả bước saga lẫn postpone của dòng đó hỏng, bằng lỗi SQL thật. */
  private void poisonUpdatesWhere(String condition) {
    jdbc.execute("create or replace function test_poison_booking() returns trigger language plpgsql as $$ begin if " + condition
        + " then raise exception 'poisoned %', repeat('p', 300); end if; return new; end $$");
    jdbc.execute("create trigger test_poison_booking before update on booking for each row execute function test_poison_booking()");
  }

  private void healTheUpdates() {
    jdbc.execute("drop trigger if exists test_poison_booking on booking");
    jdbc.execute("drop function if exists test_poison_booking()");
  }

  @Test
  void aRowWhoseUpdateAndPostponeBothFailDoesNotStopTheRowsAfterItAndIsNotCountedAsTaken() {
    UUID first = seed(new Seed().state("PENDING").deadline("now() - interval '200 seconds'"));
    UUID poison = seed(new Seed().state("PENDING").deadline("now() - interval '100 seconds'"));
    UUID last = seed(new Seed().state("PENDING").deadline("now() - interval '50 seconds'"));
    poisonUpdatesWhere("new.id = '" + poison + "'::uuid");
    try {
      assertThat(service.runOnce()).as("three rows were due, one of them is stuck and still due").isEqualTo(2);

      assertThat(row(first)).containsEntry("state", "FAILED");
      assertThat(row(last)).containsEntry("state", "FAILED");
      assertThat(row(poison)).containsEntry("state", "PENDING");
      assertThat(jdbc.queryForObject("select deadline_at <= now() from booking where id = ?", Boolean.class, poison))
          .as("the postpone failed too, so the row is still due").isTrue();
      assertThat(errors()).as("one ERROR for the failed row, one for the failed postpone").hasSize(2)
          .allSatisfy(line -> assertThat(line).contains(poison.toString()).doesNotContainPattern("\\p{Cc}"));
    } finally {
      healTheUpdates();
    }
  }

  /** Lô đầy toàn dòng không ghi được (DB chỉ đọc là một ví dụ): runOnce() không được trông như một lô đầy, nếu không tick() quay không nghỉ. */
  @Test
  void aFullBatchOfRowsThatCannotBeWrittenDoesNotLookLikeAFullBatch() {
    IntStream.range(0, 50).forEach(i -> seed(new Seed().state("PENDING").deadline(PAST)));
    poisonUpdatesWhere("true");
    try {
      assertThat(service.runOnce()).as("rows taken that left the due set: none, so the scheduler loop stops").isZero();

      assertThat(jdbc.queryForObject("select count(*) from booking where state = 'PENDING' and deadline_at <= now()", Integer.class))
          .as("all fifty are still due").isEqualTo(50);
      assertThat(errors()).as("two ERROR lines for each of the fifty rows").hasSize(100);
    } finally {
      healTheUpdates();
    }
  }
}
