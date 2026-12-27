package dev.ticketpool.booking.persistence;

import static dev.ticketpool.booking.jooq.Tables.BOOKING;

import dev.ticketpool.booking.app.Booking;
import dev.ticketpool.booking.app.BookingProperties;
import dev.ticketpool.booking.app.BookingState;
import dev.ticketpool.booking.app.DeadlineRule;
import dev.ticketpool.booking.app.LockedBooking;
import dev.ticketpool.booking.app.Outcome;
import dev.ticketpool.booking.app.Saga;
import dev.ticketpool.booking.app.Transition;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.SelectFieldOrAsterisk;
import org.jooq.impl.DSL;
import org.jooq.impl.SQLDataType;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cách duy nhất để đọc-để-ghi một booking: lock và insert trả LockedBooking, apply nhận nó. Mọi thời điểm lấy từ now() của
 * Postgres. lock, insert và apply chỉ chạy trong transaction của người gọi (FOR UPDATE ngoài transaction nhả khóa ngay).
 */
@Repository
public class BookingRepository {

  /** Dòng mới. requestHash là hash của yêu cầu để so khi gặp lại cùng (owner, idempotencyKey). */
  public record NewBooking(UUID id, String owner, String idempotencyKey, String requestHash, UUID eventId, List<String> seats,
      String paymentToken, long amountMinor, String currency, String contactEmail, String traceId) {}

  /** Existing mang requestHash vì Booking không có nó; chỉ Created mang LockedBooking (ArchUnit chừa đúng lớp này). */
  public sealed interface InsertResult {

    record Created(LockedBooking locked) implements InsertResult {}

    record Existing(Booking booking, String requestHash) implements InsertResult {}
  }

  /** Booking.due: hạn đã tới, tính bằng đồng hồ Postgres để saga và job không đọc đồng hồ. */
  private static final Field<Boolean> DUE =
      DSL.coalesce(DSL.field(BOOKING.DEADLINE_AT.le(DSL.currentOffsetDateTime())), DSL.inline(false)).as("due");

  private static final SelectFieldOrAsterisk[] COLUMNS = {
      BOOKING.ID, BOOKING.OWNER, BOOKING.EVENT_ID, BOOKING.SEATS, BOOKING.PAYMENT_TOKEN, BOOKING.AMOUNT_MINOR, BOOKING.CURRENCY,
      BOOKING.CONTACT_EMAIL, BOOKING.TRACE_ID, BOOKING.STATE, BOOKING.OUTCOME, BOOKING.FAILURE_CODE, BOOKING.HOLD_EXPIRES_AT,
      BOOKING.DEADLINE_AT, BOOKING.ATTEMPTS, BOOKING.ATTENTION, DUE, BOOKING.CREATED_AT, BOOKING.UPDATED_AT};

  private final DSLContext dsl;
  private final BookingProperties props;

  public BookingRepository(DSLContext dsl, BookingProperties props) {
    this.dsl = dsl;
    this.props = props;
  }

  /** SELECT ... FOR UPDATE. Rỗng nếu không có dòng. */
  @Transactional(propagation = Propagation.MANDATORY)
  public Optional<LockedBooking> lock(UUID id) {
    return dsl.select(COLUMNS).from(BOOKING).where(BOOKING.ID.eq(id)).forUpdate()
        .fetchOptional(BookingRepository::toBooking)
        .<LockedBooking>map(Locked::new);
  }

  /**
   * ON CONFLICT (owner, idempotency_key) DO NOTHING rồi đọc lại: không bắt DuplicateKeyException, vì lỗi đó làm transaction
   * Postgres bị hủy. Dòng mới lấy trạng thái và hạn từ Saga.create(), nên người gọi chỉ cần SagaRunner.start.
   */
  @Transactional(propagation = Propagation.MANDATORY)
  public InsertResult insert(NewBooking n) {
    Transition created = Saga.create();
    Optional<Booking> inserted = dsl.insertInto(BOOKING)
        .set(BOOKING.ID, n.id())
        .set(BOOKING.OWNER, n.owner())
        .set(BOOKING.IDEMPOTENCY_KEY, n.idempotencyKey())
        .set(BOOKING.REQUEST_HASH, n.requestHash())
        .set(BOOKING.EVENT_ID, n.eventId())
        .set(BOOKING.SEATS, n.seats().toArray(String[]::new))
        .set(BOOKING.PAYMENT_TOKEN, n.paymentToken())
        .set(BOOKING.AMOUNT_MINOR, n.amountMinor())
        .set(BOOKING.CURRENCY, n.currency())
        .set(BOOKING.CONTACT_EMAIL, n.contactEmail())
        .set(BOOKING.TRACE_ID, n.traceId())
        .set(BOOKING.STATE, created.state().name())
        .set(BOOKING.ATTEMPTS, created.attempts())
        .set(BOOKING.ATTENTION, created.attention())
        .set(BOOKING.DEADLINE_AT, deadline(created.deadline(), created.holdExpiresAt()))
        .onConflict(BOOKING.OWNER, BOOKING.IDEMPOTENCY_KEY).doNothing()
        .returningResult(COLUMNS)
        .fetchOptional(BookingRepository::toBooking);
    if (inserted.isPresent()) {
      return new InsertResult.Created(new Locked(inserted.get()));
    }
    List<SelectFieldOrAsterisk> columns = new ArrayList<>(List.of(COLUMNS));
    columns.add(BOOKING.REQUEST_HASH);
    return dsl.select(columns).from(BOOKING)
        .where(BOOKING.OWNER.eq(n.owner())).and(BOOKING.IDEMPOTENCY_KEY.eq(n.idempotencyKey()))
        .fetchOptional(r -> (InsertResult) new InsertResult.Existing(toBooking(r), r.get(BOOKING.REQUEST_HASH)))
        .orElseThrow(() -> new IllegalStateException("The row that blocked the insert is gone: booking " + n.id()));
  }

  /**
   * Ghi giá trị mới của Transition vào dòng đã khóa và trả dòng mới. Hạn tính bằng now() của Postgres. hold_expires_at lấy từ
   * GIÁ TRỊ RÀNG BUỘC của transition (giữ cột cũ chỉ khi transition không mang giá trị): trong một câu UPDATE, vế phải thấy dòng
   * CŨ (NULL lúc PENDING) và least() bỏ qua NULL, nên PAYMENT_WINDOW tính từ cột sẽ mất biên margin mà không báo lỗi.
   */
  @Transactional(propagation = Propagation.MANDATORY)
  public Booking apply(LockedBooking locked, Transition t) {
    return dsl.update(BOOKING)
        .set(BOOKING.STATE, t.state().name())
        .set(BOOKING.OUTCOME, t.outcome() == null ? null : t.outcome().name())
        .set(BOOKING.FAILURE_CODE, t.failureCode())
        .set(BOOKING.HOLD_EXPIRES_AT, DSL.coalesce(offset(t.holdExpiresAt()), BOOKING.HOLD_EXPIRES_AT))
        .set(BOOKING.ATTEMPTS, t.attempts())
        .set(BOOKING.ATTENTION, t.attention())
        .set(BOOKING.DEADLINE_AT, deadline(t.deadline(), t.holdExpiresAt()))
        .set(BOOKING.UPDATED_AT, DSL.currentOffsetDateTime())
        .where(BOOKING.ID.eq(locked.id()))
        .returningResult(COLUMNS)
        .fetchOptional(BookingRepository::toBooking)
        .orElseThrow(() -> new IllegalStateException("Booking " + locked.id() + " is gone while it was locked"));
  }

  /** Booking đã đến hạn và không cần người, cũ nhất trước. Không khóa: người gọi khóa từng dòng rồi kiểm lại. */
  public List<UUID> dueIds(int limit) {
    return dsl.select(BOOKING.ID).from(BOOKING)
        .where(BOOKING.DEADLINE_AT.le(DSL.currentOffsetDateTime())).and(BOOKING.ATTENTION.isFalse())
        .orderBy(BOOKING.DEADLINE_AT, BOOKING.ID)
        .limit(limit)
        .fetch(BOOKING.ID);
  }

  /**
   * Lùi hạn của một dòng đang hỏng thêm `by` (đồng hồ Postgres), trong transaction riêng của người gọi. Chỉ đụng dòng còn hạn đã
   * đến và không attention: dòng đã sang trạng thái cuối (không được có hạn, V1) hoặc có hạn mới thì không đổi.
   */
  public void postpone(UUID id, Duration by) {
    dsl.update(BOOKING)
        .set(BOOKING.DEADLINE_AT, after(by))
        .set(BOOKING.UPDATED_AT, DSL.currentOffsetDateTime())
        .where(BOOKING.ID.eq(id))
        .and(BOOKING.DEADLINE_AT.le(DSL.currentOffsetDateTime()))
        .and(BOOKING.ATTENTION.isFalse())
        .execute();
  }

  /** Đọc không khóa, cho GET. */
  public Optional<Booking> find(UUID id) {
    return dsl.select(COLUMNS).from(BOOKING).where(BOOKING.ID.eq(id)).fetchOptional(BookingRepository::toBooking);
  }

  private Field<OffsetDateTime> deadline(DeadlineRule rule, Instant holdExpiresAt) {
    return switch (rule) {
      case NONE -> DSL.inline((OffsetDateTime) null, SQLDataType.TIMESTAMPWITHTIMEZONE);
      case UNCHANGED -> BOOKING.DEADLINE_AT;
      case HOLD_REPLY -> after(props.holdReplyTimeout());
      case CONFIRM_REPLY -> after(props.confirmReplyTimeout());
      case REFUND_REPLY -> after(props.refundReplyTimeout());
      case PAYMENT_WINDOW -> {
        if (holdExpiresAt == null) {
          throw new IllegalArgumentException("PAYMENT_WINDOW needs the hold expiry on the transition: the column is the OLD row inside an UPDATE");
        }
        Field<OffsetDateTime> beforeTheHoldEnds = DSL.field("{0} - make_interval(secs => {1})", SQLDataType.TIMESTAMPWITHTIMEZONE,
            offset(holdExpiresAt), DSL.val(seconds(props.paymentMargin())));
        yield DSL.least(after(props.paymentTimeout()), beforeTheHoldEnds);
      }
    };
  }

  private static Field<OffsetDateTime> after(Duration d) {
    return DSL.field("now() + make_interval(secs => {0})", SQLDataType.TIMESTAMPWITHTIMEZONE, DSL.val(seconds(d)));
  }

  private static double seconds(Duration d) {
    return d.toNanos() / 1e9;
  }

  private static Field<OffsetDateTime> offset(Instant instant) {
    return DSL.val(instant == null ? null : OffsetDateTime.ofInstant(instant, ZoneOffset.UTC), SQLDataType.TIMESTAMPWITHTIMEZONE);
  }

  private static Booking toBooking(org.jooq.Record r) {
    String outcome = r.get(BOOKING.OUTCOME);
    return new Booking(
        r.get(BOOKING.ID), r.get(BOOKING.OWNER), r.get(BOOKING.EVENT_ID), List.of(r.get(BOOKING.SEATS)), r.get(BOOKING.PAYMENT_TOKEN),
        r.get(BOOKING.AMOUNT_MINOR), r.get(BOOKING.CURRENCY), r.get(BOOKING.CONTACT_EMAIL), r.get(BOOKING.TRACE_ID),
        BookingState.valueOf(r.get(BOOKING.STATE)), outcome == null ? null : Outcome.valueOf(outcome), r.get(BOOKING.FAILURE_CODE),
        instant(r.get(BOOKING.HOLD_EXPIRES_AT)), instant(r.get(BOOKING.DEADLINE_AT)), r.get(BOOKING.ATTEMPTS), r.get(BOOKING.ATTENTION),
        r.get(DUE),
        r.get(BOOKING.CREATED_AT).toInstant(), r.get(BOOKING.UPDATED_AT).toInstant());
  }

  private static Instant instant(OffsetDateTime t) {
    return t == null ? null : t.toInstant();
  }

  /** Cài đặt DUY NHẤT của LockedBooking (ArchUnit ép): chỉ lock và insert tạo ra nó. */
  private static final class Locked implements LockedBooking {

    private final Booking booking;

    private Locked(Booking booking) {
      this.booking = booking;
    }

    @Override
    public UUID id() {
      return booking.id();
    }

    @Override
    public Booking booking() {
      return booking;
    }
  }
}
