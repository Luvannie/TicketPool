package dev.ticketpool.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import dev.ticketpool.payment.app.PaymentCompleter;
import dev.ticketpool.payment.app.PaymentOutcome;
import dev.ticketpool.payment.app.PaymentReplyPublisher;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

/**
 * Một dòng PENDING hỏng không được chặn các dòng sau nó (ADR 0009, sau review đối kháng 4b-1). Lỗi được tiêm bằng spy trên
 * PaymentReplyPublisher cho đúng một bookingId, sau khi PaymentService đã ghi CHARGED: lỗi SQL thật (1/0) làm transaction
 * Postgres bị hủy, nên chỉ savepoint mới cứu được các dòng còn lại; lỗi Java thì thử hành vi lùi lịch. Thứ tự dòng do
 * complete_at, đặt bằng SQL, nên test không ngủ.
 */
class PaymentCompleterIsolationTest extends PaymentIntegrationTest {

  private static final String LONG_MESSAGE = "p".repeat(5_000);

  @Autowired PaymentCompleter completer;
  @MockitoSpyBean PaymentReplyPublisher replies;

  private final Set<UUID> poisoned = ConcurrentHashMap.newKeySet();
  private final AtomicInteger poisonedAttempts = new AtomicInteger();
  private Supplier<RuntimeException> fault;
  private final Logger completerLog = (Logger) LoggerFactory.getLogger(PaymentCompleter.class);
  private final ListAppender<ILoggingEvent> logged = new ListAppender<>();
  private int rowsCreated;

  @BeforeEach
  void injectTheFault() {
    poisoned.clear();
    poisonedAttempts.set(0);
    rowsCreated = 0;
    fault = () -> new IllegalStateException(LONG_MESSAGE);
    doAnswer(invocation -> {
      PaymentOutcome outcome = invocation.getArgument(0);
      if (poisoned.contains(outcome.bookingId())) {
        poisonedAttempts.incrementAndGet();
        throw fault.get();
      }
      return invocation.callRealMethod();
    }).when(replies).publish(any(), any());
    logged.start();
    completerLog.addAppender(logged);
  }

  @AfterEach
  void detachTheLog() {
    completerLog.detachAppender(logged);
  }

  /** Dòng PENDING đã đến hạn; dòng tạo trước có complete_at cũ hơn nên đứng trước trong lô. */
  private UUID dueRow() {
    UUID id = UUID.randomUUID();
    jdbc.update("""
        insert into payment (booking_id, status, amount_minor, currency, payment_token, trace_id, complete_at)
        values (?, 'PENDING', 2500, 'USD', 'test_ok', 'trace-iso', now() - ? * interval '1 second')
        """, id, 100_000 - rowsCreated++);
    return id;
  }

  private List<UUID> dueRows(int count) {
    List<UUID> ids = new ArrayList<>();
    for (int i = 0; i < count; i++) {
      ids.add(dueRow());
    }
    return ids;
  }

  private String status(UUID id) {
    return jdbc.queryForObject("select status from payment where booking_id = ?::uuid", String.class, id);
  }

  private int repliesFor(UUID id) {
    return jdbc.queryForObject("select count(*) from outbox where topic = 'payment.replies' and message_key = ?", Integer.class, id.toString());
  }

  private int charged(List<UUID> ids) {
    return (int) ids.stream().filter(id -> "CHARGED".equals(status(id)) && repliesFor(id) == 1).count();
  }

  private double secondsUntilDue(UUID id) {
    return jdbc.queryForObject("select extract(epoch from complete_at - now()) from payment where booking_id = ?::uuid", Double.class, id);
  }

  private void assertPushedBack(UUID id) {
    assertThat(status(id)).isEqualTo("PENDING");
    assertThat(jdbc.queryForObject("select payment_ref from payment where booking_id = ?::uuid", String.class, id)).isNull();
    assertThat(repliesFor(id)).isZero();
    assertThat(secondsUntilDue(id)).as("pushed back by the default 60 s").isBetween(50.0, 65.0);
  }

  private void makeDue(UUID id, int secondsAgo) {
    jdbc.update("update payment set complete_at = now() - ? * interval '1 second' where booking_id = ?::uuid", secondsAgo, id);
  }

  private List<String> errors() {
    return logged.list.stream().filter(e -> e.getLevel().isGreaterOrEqual(Level.ERROR)).map(ILoggingEvent::getFormattedMessage).toList();
  }

  @Test
  void aPoisonedRowAtTheFrontOfTheBatchDoesNotStopTheHealthyRowsBehindItEvenWhenItBreaksThePostgresTransaction() {
    UUID poison = dueRow();
    List<UUID> healthy = dueRows(10);
    poisoned.add(poison);
    fault = () -> {
      jdbc.execute("select 1/0");
      return new IllegalStateException("unreachable");
    };

    int taken = completer.completeDue();

    assertThat(taken).as("rows taken, healthy or not").isEqualTo(11);
    assertThat(charged(healthy)).isEqualTo(10);
    assertPushedBack(poison);
    assertThat(jdbc.queryForObject("select count(*) from outbox", Integer.class)).isEqualTo(10);
    assertThat(completer.completeDue()).as("the next tick has nothing due").isZero();
  }

  @Test
  void aPoisonedRowAtTheBackOfALargeBacklogDoesNotStrandTheHealthyRowsInItsBatch() {
    List<UUID> healthy = dueRows(120);
    UUID poison = dueRow();
    poisoned.add(poison);

    List<Integer> ticks = new ArrayList<>();
    for (int taken = completer.completeDue(); ; taken = completer.completeDue()) {
      ticks.add(taken);
      if (taken < PaymentCompleter.BATCH) {
        break;
      }
    }

    assertThat(ticks).as("rows taken per tick, like the scheduler loop").containsExactly(50, 50, 21);
    assertThat(charged(healthy)).isEqualTo(120);
    assertPushedBack(poison);
    assertThat(errors()).as("one ERROR line for the poisoned row, with a bounded message").hasSize(1);
    assertThat(errors().get(0)).contains(poison.toString()).contains("java.lang.IllegalStateException")
        .contains("p".repeat(200)).doesNotContain("p".repeat(201));
  }

  @Test
  void aPoisonedRowIsRetriedLaterAndNeverStarvesTheHealthyRowsOverSeveralTicks() {
    UUID poison = dueRow();
    List<UUID> healthy = dueRows(60);
    poisoned.add(poison);

    assertThat(completer.completeDue()).as("first tick takes a full batch led by the poisoned row").isEqualTo(50);
    assertThat(completer.completeDue()).as("second tick takes the rest of the healthy rows").isEqualTo(11);
    assertThat(completer.completeDue()).isZero();
    assertThat(charged(healthy)).isEqualTo(60);
    assertPushedBack(poison);
    assertThat(poisonedAttempts).hasValue(1);

    List<UUID> later = dueRows(5);
    makeDue(poison, 1_000_000);
    assertThat(completer.completeDue()).as("the retry leads the batch again, the new healthy rows still complete").isEqualTo(6);
    assertThat(poisonedAttempts).hasValue(2);
    assertThat(charged(later)).isEqualTo(5);
    assertPushedBack(poison);

    poisoned.clear();
    makeDue(poison, 1);
    assertThat(completer.completeDue()).isEqualTo(1);
    assertThat(status(poison)).isEqualTo("CHARGED");
    assertThat(repliesFor(poison)).as("charged and replied exactly once").isEqualTo(1);
    assertThat(jdbc.queryForObject("select payment_ref from payment where booking_id = ?::uuid", String.class, poison)).startsWith("pay_");
    assertThat(jdbc.queryForObject("select count(*) from outbox", Integer.class)).isEqualTo(66);
    assertThat(errors()).hasSize(2);
  }
}
