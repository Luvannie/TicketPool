package dev.ticketpool.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import dev.ticketpool.booking.app.Booking;
import dev.ticketpool.booking.app.BookingState;
import dev.ticketpool.booking.app.LockedBooking;
import dev.ticketpool.booking.app.Outcome;
import dev.ticketpool.booking.app.SagaInput;
import dev.ticketpool.booking.app.SagaRunner;
import dev.ticketpool.booking.persistence.BookingRepository;
import dev.ticketpool.booking.persistence.BookingRepository.InsertResult;
import dev.ticketpool.booking.persistence.BookingRepository.NewBooking;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.IllegalTransactionStateException;

/** SagaRunner trên Postgres thật: lệnh theo thứ tự trong cùng transaction với dòng, và các đường không được ghi gì. */
class SagaRunnerTest extends BookingIntegrationTest {

  private static final String LATER = "now() + interval '10 minutes'";

  @Autowired SagaRunner runner;
  @Autowired BookingRepository repo;

  private final Logger runnerLog = (Logger) LoggerFactory.getLogger(SagaRunner.class);
  private final ListAppender<ILoggingEvent> logged = new ListAppender<>();

  @BeforeEach
  void captureTheLog() {
    logged.start();
    runnerLog.addAppender(logged);
  }

  @AfterEach
  void detachTheLog() {
    runnerLog.detachAppender(logged);
  }

  private List<Map<String, Object>> outboxRows() {
    return jdbc.queryForList("select topic, type, message_key, envelope ->> 'traceId' as trace, envelope -> 'payload' ->> 'reason' as reason from outbox order by id");
  }

  private Optional<Booking> run(UUID id, SagaInput input) {
    return tx.execute(status -> runner.run(repo.lock(id).orElseThrow(), input));
  }

  @Test
  void cancelInPaymentPendingReleasesTheSeatsThenRefundsInThatOrderAndMovesToRefunding() {
    UUID id = seed(new Seed().state("PAYMENT_PENDING").hold(LATER).deadline("now() + interval '1 minute'").trace("trace-run"));

    Optional<Booking> after = run(id, new SagaInput.Cancel());

    assertThat(after).hasValueSatisfying(b -> {
      assertThat(b.state()).isEqualTo(BookingState.REFUNDING);
      assertThat(b.outcome()).isEqualTo(Outcome.CANCELLED);
    });
    List<Map<String, Object>> rows = outboxRows();
    assertThat(rows).extracting(r -> r.get("type")).containsExactly("ReleaseSeats", "RefundPayment");
    assertThat(rows).extracting(r -> r.get("topic")).containsExactly("seat-inventory.commands", "payment.commands");
    assertThat(rows).allSatisfy(r -> assertThat(r).containsEntry("message_key", id.toString()).containsEntry("trace", "trace-run"));
    assertThat(rows.get(1)).containsEntry("reason", "CANCELLED");
    assertThat(jdbc.queryForObject("select state || '/' || outcome from booking where id = ?", String.class, id)).isEqualTo("REFUNDING/CANCELLED");
  }

  @Test
  void aTerminalStepWritesTheEventAndTheCommandsTogether() {
    UUID id = seed(new Seed().state("PAYMENT_PENDING").hold(LATER).deadline("now() + interval '1 minute'"));

    run(id, new SagaInput.PaymentFailed("CARD_DECLINED"));

    assertThat(outboxRows()).extracting(r -> r.get("type")).containsExactly("ReleaseSeats", "BookingFailed");
    assertThat(jdbc.queryForObject("select count(*) from outbox where topic = 'booking.events'", Integer.class)).isEqualTo(1);
  }

  @Test
  void anIgnoredStepLeavesTheRowAndTheOutboxUntouchedAndReturnsEmpty() {
    UUID id = seed(new Seed().state("CONFIRMED"));
    String before = jdbc.queryForObject("select to_jsonb(b)::text from booking b where id = ?", String.class, id);

    Optional<Booking> after = run(id, new SagaInput.PaymentFailed("CARD_DECLINED"));

    assertThat(after).isEmpty();
    assertThat(jdbc.queryForObject("select to_jsonb(b)::text from booking b where id = ?", String.class, id)).as("not even updated_at moves").isEqualTo(before);
    assertThat(jdbc.queryForObject("select count(*) from outbox", Integer.class)).isZero();
  }

  @Test
  void aStepAtTheRetryCapRaisesAttentionSendsNothingAndLogsAnError() {
    UUID id = seed(new Seed().state("REFUNDING").outcome("CANCELLED").attempts(5).hold(LATER).deadline("now() - interval '1 second'"));

    Optional<Booking> after = run(id, new SagaInput.Deadline());

    assertThat(after).hasValueSatisfying(b -> assertThat(b.attention()).isTrue());
    assertThat(jdbc.queryForObject("select count(*) from outbox", Integer.class)).isZero();
    assertThat(logged.list).filteredOn(e -> e.getLevel() == Level.ERROR).singleElement().satisfies(e ->
        assertThat(e.getFormattedMessage()).contains(id.toString()).contains("REFUNDING").contains("Deadline"));
  }

  @Test
  void theRowAndTheMessagesRollBackTogetherWithTheCallersTransaction() {
    UUID id = seed(new Seed().state("PAYMENT_PENDING").hold(LATER).deadline("now() + interval '1 minute'"));

    tx.executeWithoutResult(status -> {
      assertThat(runner.run(repo.lock(id).orElseThrow(), new SagaInput.Cancel())).isPresent();
      status.setRollbackOnly();
    });

    assertThat(jdbc.queryForObject("select state from booking where id = ?", String.class, id)).isEqualTo("PAYMENT_PENDING");
    assertThat(jdbc.queryForObject("select count(*) from outbox", Integer.class)).isZero();
  }

  @Test
  void startSendsTheHoldSeatsOfANewBookingAndNothingElse() {
    NewBooking n = new NewBooking(UUID.randomUUID(), "alice", "k", "e".repeat(64), UUID.randomUUID(), List.of("A:1:2", "A:1:1"), "test_ok", 5000, "USD",
        "alice@example.test", "trace-start");

    tx.executeWithoutResult(status -> runner.start(((InsertResult.Created) repo.insert(n)).locked()));

    assertThat(outboxRows()).singleElement().satisfies(r -> assertThat(r)
        .containsEntry("topic", "seat-inventory.commands").containsEntry("type", "HoldSeats")
        .containsEntry("message_key", n.id().toString()).containsEntry("trace", "trace-start"));
    assertThat(jdbc.queryForObject("select state || '/' || (deadline_at is not null) from booking where id = ?", String.class, n.id())).isEqualTo("PENDING/true");
  }

  @Test
  void runAndStartRefuseToRunWithoutATransaction() {
    UUID id = seed(new Seed().state("PAYMENT_PENDING").hold(LATER).deadline("now() + interval '1 minute'"));
    LockedBooking token = tx.execute(status -> repo.lock(id).orElseThrow());

    assertThatThrownBy(() -> runner.run(token, new SagaInput.Cancel())).isInstanceOf(IllegalTransactionStateException.class);
    assertThatThrownBy(() -> runner.start(token)).isInstanceOf(IllegalTransactionStateException.class);
    assertThat(jdbc.queryForObject("select state from booking where id = ?", String.class, id)).isEqualTo("PAYMENT_PENDING");
    assertThat(jdbc.queryForObject("select count(*) from outbox", Integer.class)).isZero();
  }
}
