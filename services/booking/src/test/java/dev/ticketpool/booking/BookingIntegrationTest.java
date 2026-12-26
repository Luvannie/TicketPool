package dev.ticketpool.booking;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Job hạn TẮT trong mọi context test: nó quét mọi dòng đến hạn của CÙNG một Postgres, nên một context còn sống ở cache sẽ xử lý những
 * dòng mà test khác vừa đặt hạn bằng SQL. Test của job tự điều khiển đồng hồ (đặt deadline_at rồi gọi runOnce()); chỉ DeadlineSchedulerWiringTest
 * bật nó, trong một context riêng bị đóng sau lớp.
 */
@SpringBootTest(properties = "booking.deadline.enabled=false")
@Import(TestcontainersConfig.class)
abstract class BookingIntegrationTest {

  @Autowired protected JdbcTemplate jdbc;
  @Autowired protected PlatformTransactionManager tm;
  protected TransactionTemplate tx;

  @BeforeEach
  void cleanDatabase() {
    tx = new TransactionTemplate(tm);
    jdbc.execute("truncate table booking, outbox, processed_messages");
  }

  /** Một dòng booking đặt thẳng bằng SQL (không qua repository), mặc định hợp lệ; hold và deadline là biểu thức SQL của test. */
  protected static final class Seed {
    String state = "PENDING";
    String outcome;
    String failureCode;
    int attempts;
    boolean attention;
    String hold;
    String deadline;
    String owner = "alice";
    String key = UUID.randomUUID().toString();
    String token = "test_ok";
    String seats = "A:1:1,A:1:2";
    String email = "alice@example.test";
    String trace = "trace-1";

    Seed state(String v) { state = v; return this; }
    Seed outcome(String v) { outcome = v; return this; }
    Seed failureCode(String v) { failureCode = v; return this; }
    Seed attempts(int v) { attempts = v; return this; }
    Seed attention() { attention = true; return this; }
    Seed hold(String sql) { hold = sql; return this; }
    Seed deadline(String sql) { deadline = sql; return this; }
    Seed token(String v) { token = v; return this; }
    Seed email(String v) { email = v; return this; }
    Seed trace(String v) { trace = v; return this; }
    Seed seats(String v) { seats = v; return this; }
  }

  protected UUID seed(Seed s) {
    UUID id = UUID.randomUUID();
    jdbc.update("""
        insert into booking (id, owner, idempotency_key, request_hash, event_id, seats, payment_token, amount_minor, currency,
                             contact_email, trace_id, state, outcome, failure_code, hold_expires_at, deadline_at, attempts, attention)
        values (?, ?, ?, repeat('a', 64), gen_random_uuid(), string_to_array(?, ','), ?, 5000, 'USD', ?, ?, ?, ?, ?, %s, %s, ?, ?)
        """.formatted(s.hold == null ? "null" : s.hold, s.deadline == null ? "null" : s.deadline),
        id, s.owner, s.key, s.seats, s.token, s.email, s.trace, s.state, s.outcome, s.failureCode, s.attempts, s.attention);
    return id;
  }
}
