package dev.ticketpool.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.sql.SQLException;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

/**
 * Mỗi hàng sai chỉ vi phạm đúng một ràng buộc: bài kiểm tra đọc tên ràng buộc từ lỗi của Postgres rồi tra định nghĩa
 * của nó trong pg_constraint, nên một ràng buộc khác (hoặc không ràng buộc nào) làm test đỏ. Mỗi hàng sai có một hàng đúng
 * chỉ khác ở đúng điểm đó.
 */
class BookingSchemaTest extends BookingIntegrationTest {

  private static final String CHECK_VIOLATION = "23514";
  private static final String UNIQUE_VIOLATION = "23505";
  private static final Pattern CONSTRAINT = Pattern.compile("constraint \"([^\"]+)\"");

  /** Hàng hợp lệ mặc định; mỗi test đổi đúng một thuộc tính. */
  private static final class Row {
    String owner = "alice";
    String key = "key-1";
    String seats = "A:1:1";
    String state = "PENDING";
    String outcome;
    String failureCode;
    boolean deadline;
    boolean attention;

    Row owner(String v) { owner = v; return this; }
    Row key(String v) { key = v; return this; }
    Row seats(String v) { seats = v; return this; }
    Row state(String v) { state = v; return this; }
    Row outcome(String v) { outcome = v; return this; }
    Row failureCode(String v) { failureCode = v; return this; }
    Row deadline() { deadline = true; return this; }
    Row attention() { attention = true; return this; }
  }

  private record Violation(String sqlState, String constraint, String definition) {}

  private void insert(Row r) {
    jdbc.update("""
        insert into booking (id, owner, idempotency_key, request_hash, event_id, seats, amount_minor, currency, trace_id,
                             state, outcome, failure_code, deadline_at, attention)
        values (gen_random_uuid(), ?, ?, repeat('a', 64), gen_random_uuid(), string_to_array(?, ','), 2500, 'USD', 'trace',
                ?, ?, ?, case when ? then now() + interval '1 minute' end, ?)
        """, r.owner, r.key, r.seats, r.state, r.outcome, r.failureCode, r.deadline, r.attention);
  }

  private Violation violation(Row r) {
    var thrown = catchThrowableOfType(DataIntegrityViolationException.class, () -> insert(r));
    assertThat(thrown).as("the insert must be rejected by a constraint").isNotNull();
    var sql = (SQLException) thrown.getMostSpecificCause();
    Matcher m = CONSTRAINT.matcher(sql.getMessage());
    assertThat(m.find()).as("the error names a constraint: %s", sql.getMessage()).isTrue();
    String name = m.group(1);
    String definition = jdbc.queryForObject(
        "select pg_get_constraintdef(oid) from pg_constraint where conrelid = 'booking'::regclass and conname = ?",
        String.class, name);
    return new Violation(sql.getSQLState(), name, definition);
  }

  private int bookings() {
    return jdbc.queryForObject("select count(*) from booking", Integer.class);
  }

  @Test
  void idempotencyKeyIsUniquePerOwner() {
    insert(new Row().owner("alice").key("k"));

    Violation v = violation(new Row().owner("alice").key("k"));
    assertThat(v.sqlState()).isEqualTo(UNIQUE_VIOLATION);
    assertThat(v.definition()).isEqualTo("UNIQUE (owner, idempotency_key)");

    insert(new Row().owner("bob").key("k"));
    assertThat(bookings()).isEqualTo(2);
  }

  @Test
  void stateMustBeOneOfTheEight() {
    insert(new Row().key("1").state("PENDING"));
    insert(new Row().key("2").state("PAYMENT_PENDING").deadline());
    insert(new Row().key("3").state("CONFIRMING").deadline());
    insert(new Row().key("4").state("REFUNDING").outcome("EXPIRED").deadline());
    insert(new Row().key("5").state("CONFIRMED"));
    insert(new Row().key("6").state("FAILED").failureCode("CARD_DECLINED"));
    insert(new Row().key("7").state("EXPIRED"));
    insert(new Row().key("8").state("CANCELLED"));
    assertThat(jdbc.queryForList("select state from booking order by idempotency_key", String.class))
        .containsExactly("PENDING", "PAYMENT_PENDING", "CONFIRMING", "REFUNDING", "CONFIRMED", "FAILED", "EXPIRED", "CANCELLED");

    for (String bad : List.of("BOGUS", "pending", "REFUND")) {
      Violation v = violation(new Row().key("bad-" + bad).state(bad));
      assertThat(v.sqlState()).as(bad).isEqualTo(CHECK_VIOLATION);
      assertThat(v.definition()).as(bad).contains("state").contains("'PAYMENT_PENDING'").contains("'CANCELLED'");
    }
    assertThat(bookings()).isEqualTo(8);
  }

  @Test
  void refundingRequiresAnOutcomeAndNothingElseHasOne() {
    insert(new Row().key("ok").state("REFUNDING").outcome("CANCELLED").deadline());

    Violation missing = violation(new Row().key("a").state("REFUNDING").deadline());
    assertThat(missing.sqlState()).isEqualTo(CHECK_VIOLATION);
    assertThat(missing.definition()).contains("'REFUNDING'").contains("outcome IS NOT NULL");

    Violation stray = violation(new Row().key("b").state("PENDING").outcome("EXPIRED"));
    assertThat(stray.sqlState()).isEqualTo(CHECK_VIOLATION);
    assertThat(stray.definition()).contains("'REFUNDING'").contains("outcome IS NOT NULL");
    assertThat(stray.constraint()).isEqualTo(missing.constraint());

    assertThat(bookings()).isEqualTo(1);
  }

  @Test
  void atMostEightSeats() {
    insert(new Row().key("eight").seats("A:1:1,A:1:2,A:1:3,A:1:4,A:1:5,A:1:6,A:1:7,A:1:8"));

    Violation v = violation(new Row().key("nine").seats("A:1:1,A:1:2,A:1:3,A:1:4,A:1:5,A:1:6,A:1:7,A:1:8,A:1:9"));
    assertThat(v.sqlState()).isEqualTo(CHECK_VIOLATION);
    assertThat(v.definition()).contains("cardinality(seats)");
    assertThat(bookings()).isEqualTo(1);
  }

  @Test
  void atLeastOneSeat() {
    insert(new Row().key("one").seats("A:1:1"));

    Violation v = violation(new Row().key("none").seats(""));
    assertThat(v.sqlState()).isEqualTo(CHECK_VIOLATION);
    assertThat(v.definition()).contains("cardinality(seats)");
    assertThat(bookings()).isEqualTo(1);
  }

  @Test
  void aFailedBookingNeedsAFailureCode() {
    insert(new Row().key("failed").state("FAILED").failureCode("HOLD_TIMEOUT"));
    insert(new Row().key("refunding-failed").state("REFUNDING").outcome("FAILED").failureCode("PAYMENT_TIMEOUT").deadline());

    Violation state = violation(new Row().key("a").state("FAILED"));
    assertThat(state.sqlState()).isEqualTo(CHECK_VIOLATION);
    assertThat(state.definition()).contains("state").contains("<> 'FAILED'").contains("failure_code IS NOT NULL");

    Violation outcome = violation(new Row().key("b").state("REFUNDING").outcome("FAILED").deadline());
    assertThat(outcome.sqlState()).isEqualTo(CHECK_VIOLATION);
    assertThat(outcome.definition()).contains("IS DISTINCT FROM 'FAILED'").contains("failure_code IS NOT NULL");

    assertThat(state.constraint()).isNotEqualTo(outcome.constraint());
    assertThat(bookings()).isEqualTo(2);
  }

  @Test
  void aFinishedBookingHasNoDeadlineAndNoAttention() {
    insert(new Row().key("confirmed").state("CONFIRMED"));
    insert(new Row().key("waiting").state("CONFIRMING").deadline().attention());

    Violation deadline = violation(new Row().key("a").state("CANCELLED").deadline());
    assertThat(deadline.sqlState()).isEqualTo(CHECK_VIOLATION);
    assertThat(deadline.definition()).contains("deadline_at IS NULL").contains("NOT attention");

    Violation attention = violation(new Row().key("b").state("EXPIRED").attention());
    assertThat(attention.sqlState()).isEqualTo(CHECK_VIOLATION);
    assertThat(attention.constraint()).isEqualTo(deadline.constraint());
    assertThat(bookings()).isEqualTo(2);
  }
}
