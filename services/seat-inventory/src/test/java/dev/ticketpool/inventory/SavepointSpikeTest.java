package dev.ticketpool.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import dev.ticketpool.inventory.app.HoldService;
import dev.ticketpool.inventory.app.InventoryException;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import javax.sql.DataSource;
import org.jooq.DSLContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class SavepointSpikeTest extends InventoryIntegrationTest {

  @Autowired HoldService holds;
  @Autowired PlatformTransactionManager tm;
  @Autowired JdbcClient jdbcClient;
  @Autowired DSLContext dsl;
  @Autowired DataSource dataSource;

  /** Mô phỏng handler của consumer: inbox, hold, trả lời (thành công hoặc lỗi) trong một transaction. */
  private void handleHold(UUID messageId, UUID bookingId, UUID eventId, List<String> seats) {
    new TransactionTemplate(tm).executeWithoutResult(status -> {
      int first = jdbcClient.sql("insert into processed_messages (message_id, consumer) values (:id, 'spike') on conflict do nothing")
          .param("id", messageId).update();
      if (first == 0) {
        return;
      }
      String type;
      try {
        holds.hold(bookingId, eventId, "owner", seats);
        type = "SeatsHeld";
      } catch (InventoryException e) {
        type = "SeatsHoldFailed:" + e.code();
      }
      jdbcClient.sql("insert into outbox (message_id, topic, message_key, type, envelope) values (:m, 'replies', :k, :t, '{}'::jsonb)")
          .param("m", UUID.randomUUID()).param("k", bookingId.toString()).param("t", type).update();
    });
  }

  private List<String> replyTypes(UUID bookingId) {
    return jdbc.queryForList("select type from outbox where message_key = ? order by id", String.class, bookingId.toString());
  }

  private int inboxRows() {
    return jdbc.queryForObject("select count(*) from processed_messages", Integer.class);
  }

  @Test
  void holdOfATakenSeatYieldsOneFailureReplyAndOneInboxRow() {
    jdbc.execute("truncate table outbox, processed_messages");
    UUID event = openEvent();
    holds.hold(UUID.randomUUID(), event, "first", List.of("A:1:1"));
    UUID booking = UUID.randomUUID();

    handleHold(UUID.randomUUID(), booking, event, List.of("A:1:1", "A:1:2"));

    assertThat(replyTypes(booking)).containsExactly("SeatsHoldFailed:SEAT_ALREADY_HELD");
    assertThat(inboxRows()).isEqualTo(1);
    assertThat(jdbc.queryForObject("select count(*) from hold where hold_id = ?::uuid", Integer.class, booking)).isZero();
    assertThat(seatStatus(event, "A:1:2")).isEqualTo("AVAILABLE");
  }

  @Test
  void redeliveringTheSameMessageYieldsNoSecondReply() {
    jdbc.execute("truncate table outbox, processed_messages");
    UUID event = openEvent();
    holds.hold(UUID.randomUUID(), event, "first", List.of("A:1:1"));
    UUID booking = UUID.randomUUID();
    UUID messageId = UUID.randomUUID();

    handleHold(messageId, booking, event, List.of("A:1:1"));
    handleHold(messageId, booking, event, List.of("A:1:1"));

    assertThat(replyTypes(booking)).hasSize(1);
    assertThat(inboxRows()).isEqualTo(1);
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
    jdbc.execute("truncate table outbox, processed_messages");
    UUID event = openEvent();
    UUID booking = UUID.randomUUID();
    ExecutorService pool = Executors.newSingleThreadExecutor();
    try (Connection other = dataSource.getConnection()) {
      other.setAutoCommit(false);
      try (var st = other.createStatement()) {
        st.execute("set deadlock_timeout = '10s'");
        st.execute("select 1 from seat where event_id = '" + event + "' and section_code = 'A' and row_label = '1' and seat_number = 2 for update");
      }
      Future<?> handler = pool.submit(() -> handleHold(UUID.randomUUID(), booking, event, List.of("A:1:1", "A:1:2")));
      await().atMost(Duration.ofSeconds(10)).until(
          () -> jdbc.queryForObject("select count(*) from pg_locks where not granted", Integer.class) >= 1);
      try (var st = other.createStatement()) {
        st.execute("select 1 from seat where event_id = '" + event + "' and section_code = 'A' and row_label = '1' and seat_number = 1 for update");
      } catch (SQLException e) {
        org.junit.jupiter.api.Assumptions.assumeTrue(false, "the competing session was the deadlock victim: " + e.getSQLState());
      }
      handler.get(30, TimeUnit.SECONDS);
      other.rollback();
    } finally {
      pool.shutdownNow();
    }

    assertThat(replyTypes(booking)).containsExactly("SeatsHoldFailed:SEAT_ALREADY_HELD");
    assertThat(inboxRows()).isEqualTo(1);
  }
}
