package dev.ticketpool.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

import dev.ticketpool.inventory.app.HoldService;
import dev.ticketpool.inventory.app.InvalidSeatRequestException;
import dev.ticketpool.inventory.messaging.SeatCommandHandler;
import dev.ticketpool.messaging.Envelope;
import dev.ticketpool.messaging.EnvelopeCodec;
import dev.ticketpool.messaging.MalformedMessageException;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import javax.sql.DataSource;
import org.jooq.DSLContext;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class SeatCommandHandlerTest extends InventoryIntegrationTest {

  @Autowired SeatCommandHandler handler;
  @MockitoSpyBean HoldService holds;
  @Autowired EnvelopeCodec codec;
  @Autowired PlatformTransactionManager tm;
  @Autowired JdbcClient jdbcClient;
  @Autowired DSLContext dsl;
  @Autowired DataSource dataSource;

  private Envelope command(UUID messageId, String type, UUID bookingId, Object payload) {
    return new Envelope(messageId, type, bookingId.toString(), Instant.now(), "trace-1", codec.toTree(payload));
  }

  private Envelope holdCommand(UUID messageId, UUID bookingId, UUID eventId, List<String> seats) {
    return command(messageId, "HoldSeats", bookingId,
        Map.of("bookingId", bookingId, "eventId", eventId, "owner", "alice", "seats", seats));
  }

  private List<String> replyTypes(UUID bookingId) {
    return jdbc.queryForList("select type from outbox where topic = 'seat-inventory.replies' and message_key = ? order by id",
        String.class, bookingId.toString());
  }

  private String replyField(UUID bookingId, String field) {
    return jdbc.queryForObject("select envelope->'payload'->>? from outbox where topic = 'seat-inventory.replies' and message_key = ?",
        String.class, field, bookingId.toString());
  }

  private int inboxRows() {
    return jdbc.queryForObject("select count(*) from processed_messages", Integer.class);
  }

  @Test
  void aFailureReplyNeverEchoesMoreThanTwoHundredCharactersOfTheErrorMessage() {
    UUID event = openEvent();
    UUID booking = UUID.randomUUID();
    doThrow(new InvalidSeatRequestException("x".repeat(5_000))).when(holds).hold(any(), any(), any(), any());

    handler.handle(holdCommand(UUID.randomUUID(), booking, event, List.of("A:1:1")));

    assertThat(replyTypes(booking)).containsExactly("SeatsHoldFailed");
    assertThat(replyField(booking, "message")).hasSize(200);
  }

  @Test
  void holdSucceedsWithAReplyAndAFact() {
    UUID event = openEvent();
    UUID booking = UUID.randomUUID();

    handler.handle(holdCommand(UUID.randomUUID(), booking, event, List.of("A:1:1", "A:1:2")));

    assertThat(replyTypes(booking)).containsExactly("SeatsHeld");
    assertThat(replyField(booking, "expiresAt")).isNotNull();
    assertThat(seatStatus(event, "A:1:1")).isEqualTo("HELD");
    assertThat(jdbc.queryForList("select type from outbox where topic = 'seat-inventory.facts' and message_key = ?", String.class, event.toString()))
        .containsExactly("SeatsHeld");
    assertThat(inboxRows()).isEqualTo(1);
  }

  @Test
  void holdOfATakenSeatYieldsOneFailureReplyAndOneInboxRow() {
    UUID event = openEvent();
    holds.hold(UUID.randomUUID(), event, "first", List.of("A:1:1"));
    UUID booking = UUID.randomUUID();

    handler.handle(holdCommand(UUID.randomUUID(), booking, event, List.of("A:1:1", "A:1:2")));

    assertThat(replyTypes(booking)).containsExactly("SeatsHoldFailed");
    assertThat(replyField(booking, "code")).isEqualTo("SEAT_ALREADY_HELD");
    assertThat(inboxRows()).isEqualTo(1);
    assertThat(jdbc.queryForObject("select count(*) from hold where hold_id = ?::uuid", Integer.class, booking)).isZero();
    assertThat(seatStatus(event, "A:1:2")).isEqualTo("AVAILABLE");
  }

  @Test
  void redeliveringTheSameMessageYieldsNoSecondReply() {
    UUID event = openEvent();
    holds.hold(UUID.randomUUID(), event, "first", List.of("A:1:1"));
    UUID booking = UUID.randomUUID();
    Envelope cmd = holdCommand(UUID.randomUUID(), booking, event, List.of("A:1:1"));

    handler.handle(cmd);
    handler.handle(cmd);

    assertThat(replyTypes(booking)).hasSize(1);
    assertThat(inboxRows()).isEqualTo(1);
  }

  @Test
  void aDeadHoldReplayBecomesAFailureReplyNotATechnicalError() {
    UUID event = openEvent();
    UUID booking = UUID.randomUUID();
    handler.handle(holdCommand(UUID.randomUUID(), booking, event, List.of("A:1:1")));
    handler.handle(command(UUID.randomUUID(), "ReleaseSeats", booking, Map.of("bookingId", booking)));

    handler.handle(holdCommand(UUID.randomUUID(), booking, event, List.of("A:1:1")));

    assertThat(replyTypes(booking)).containsExactly("SeatsHeld", "SeatsReleased", "SeatsHoldFailed");
    assertThat(jdbc.queryForObject(
        "select envelope->'payload'->>'code' from outbox where type = 'SeatsHoldFailed' and message_key = ?", String.class, booking.toString()))
        .isEqualTo("HOLD_EXPIRED");
  }

  @Test
  void confirmAfterExpiryYieldsConfirmFailedWithHoldExpired() {
    UUID event = openEvent();
    UUID booking = UUID.randomUUID();
    handler.handle(holdCommand(UUID.randomUUID(), booking, event, List.of("A:1:1")));
    expireHold(booking);

    handler.handle(command(UUID.randomUUID(), "ConfirmSeats", booking, Map.of("bookingId", booking)));

    assertThat(replyTypes(booking)).containsExactly("SeatsHeld", "SeatsConfirmFailed");
    assertThat(jdbc.queryForObject(
        "select envelope->'payload'->>'code' from outbox where type = 'SeatsConfirmFailed'", String.class)).isEqualTo("HOLD_EXPIRED");
    assertThat(seatStatus(event, "A:1:1")).isNotEqualTo("SOLD");
  }

  @Test
  void confirmThenReleaseYieldsConfirmedThenReleaseFailed() {
    UUID event = openEvent();
    UUID booking = UUID.randomUUID();
    handler.handle(holdCommand(UUID.randomUUID(), booking, event, List.of("A:1:1")));
    handler.handle(command(UUID.randomUUID(), "ConfirmSeats", booking, Map.of("bookingId", booking)));
    handler.handle(command(UUID.randomUUID(), "ReleaseSeats", booking, Map.of("bookingId", booking)));

    assertThat(replyTypes(booking)).containsExactly("SeatsHeld", "SeatsConfirmed", "SeatsReleaseFailed");
    assertThat(seatStatus(event, "A:1:1")).isEqualTo("SOLD");
    assertThat(jdbc.queryForList("select type from outbox where topic = 'seat-inventory.facts' order by id", String.class))
        .containsExactly("SeatsHeld", "SeatsSold");
  }

  @Test
  void releaseOfAnUnknownHoldIsAcknowledged() {
    UUID booking = UUID.randomUUID();

    handler.handle(command(UUID.randomUUID(), "ReleaseSeats", booking, Map.of("bookingId", booking)));

    assertThat(replyTypes(booking)).containsExactly("SeatsReleased");
  }

  @Test
  void anUnknownCommandTypeIsMalformedAndLeavesNoTraceInTheInbox() {
    UUID booking = UUID.randomUUID();

    assertThatThrownBy(() -> handler.handle(command(UUID.randomUUID(), "Bogus", booking, Map.of("bookingId", booking))))
        .isInstanceOf(MalformedMessageException.class);

    assertThat(inboxRows()).isZero();
    assertThat(replyTypes(booking)).isEmpty();
  }

  @Test
  void aKeyThatDisagreesWithTheBookingIdIsMalformed() {
    UUID booking = UUID.randomUUID();
    Envelope wrongKey = new Envelope(UUID.randomUUID(), "ReleaseSeats", UUID.randomUUID().toString(), Instant.now(), null,
        codec.toTree(Map.of("bookingId", booking)));

    assertThatThrownBy(() -> handler.handle(wrongKey)).isInstanceOf(MalformedMessageException.class);
  }

  @Test
  void jooqAndJdbcClientShareTheTransactionBoundConnection() {
    new TransactionTemplate(tm).executeWithoutResult(status -> {
      Integer viaJdbc = jdbcClient.sql("select pg_backend_pid()").query(Integer.class).single();
      Integer viaJooq = dsl.fetchOne("select pg_backend_pid()").get(0, Integer.class);
      assertThat(viaJooq).isEqualTo(viaJdbc);
    });
  }

  @Test
  void deadlockInsideTheHoldStillCommitsTheFailureReply() throws Exception {
    UUID event = openEvent();
    UUID booking = UUID.randomUUID();
    ExecutorService pool = Executors.newSingleThreadExecutor();
    try (Connection other = dataSource.getConnection()) {
      other.setAutoCommit(false);
      try (var st = other.createStatement()) {
        st.execute("set deadlock_timeout = '10s'");
        st.execute("select 1 from seat where event_id = '" + event + "' and section_code = 'A' and row_label = '1' and seat_number = 2 for update");
      }
      Future<?> running = pool.submit(() -> handler.handle(holdCommand(UUID.randomUUID(), booking, event, List.of("A:1:1", "A:1:2"))));
      await().atMost(Duration.ofSeconds(10)).until(
          () -> jdbc.queryForObject("select count(*) from pg_locks where not granted", Integer.class) >= 1);
      try (var st = other.createStatement()) {
        st.execute("select 1 from seat where event_id = '" + event + "' and section_code = 'A' and row_label = '1' and seat_number = 1 for update");
      } catch (SQLException e) {
        Assumptions.assumeTrue(false, "the competing session was the deadlock victim: " + e.getSQLState());
      }
      running.get(30, TimeUnit.SECONDS);
      other.rollback();
    } finally {
      pool.shutdownNow();
    }

    assertThat(replyTypes(booking)).containsExactly("SeatsHoldFailed");
    assertThat(replyField(booking, "code")).isEqualTo("SEAT_ALREADY_HELD");
    assertThat(inboxRows()).isEqualTo(1);
  }
}
