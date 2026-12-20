package dev.ticketpool.inventory.persistence;

import static dev.ticketpool.inventory.jooq.Tables.SEAT;

import dev.ticketpool.inventory.app.SeatKey;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.jooq.CommonTableExpression;
import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Record3;
import org.jooq.Row3;
import org.jooq.impl.DSL;
import org.jooq.impl.SQLDataType;
import org.springframework.stereotype.Repository;

@Repository
public class SeatRepository {

  public record SeatRow(String sectionCode, String rowLabel, int sectionOrder, int rowOrder, int seatNumber, String status) {}

  public record NewSeat(String sectionCode, String rowLabel, int sectionOrder, int rowOrder, int seatNumber) {}

  private final DSLContext dsl;

  public SeatRepository(DSLContext dsl) {
    this.dsl = dsl;
  }

  private static Field<java.time.OffsetDateTime> expiryIn(Duration ttl) {
    return DSL.field("now() + make_interval(secs => {0})", SQLDataType.TIMESTAMPWITHTIMEZONE, DSL.val(ttl.toSeconds()));
  }

  private static Field<Long> nextSeq() {
    return DSL.field("nextval('seat_change_seq')", SQLDataType.BIGINT);
  }

  private static List<Row3<String, String, Integer>> rows(List<SeatKey> keys) {
    return keys.stream().map(k -> DSL.row(k.sectionCode(), k.rowLabel(), k.seatNumber())).toList();
  }

  /** Số ghế mới được tạo; ghế đã có thì bỏ qua (mở bán idempotent). */
  public int insertAll(UUID eventId, List<NewSeat> seats) {
    int created = 0;
    for (NewSeat s : seats) {
      created += dsl.insertInto(SEAT)
          .columns(SEAT.EVENT_ID, SEAT.SECTION_CODE, SEAT.ROW_LABEL, SEAT.SEAT_NUMBER, SEAT.SECTION_ORDER, SEAT.ROW_ORDER, SEAT.STATUS)
          .values(eventId, s.sectionCode(), s.rowLabel(), s.seatNumber(), s.sectionOrder(), s.rowOrder(), "AVAILABLE")
          .onConflictDoNothing()
          .execute();
    }
    return created;
  }

  /**
   * Một câu lệnh: chọn ghế đủ điều kiện (AVAILABLE, hoặc HELD đã quá hạn) theo thứ tự cố định FOR UPDATE,
   * rồi đổi sang HELD. Trả số dòng bị ảnh hưởng; bên gọi so với số ghế yêu cầu.
   */
  public int hold(UUID eventId, List<SeatKey> keys, UUID holdId, Duration ttl) {
    CommonTableExpression<Record3<String, String, Integer>> picked = DSL.name("picked").as(
        DSL.select(SEAT.SECTION_CODE, SEAT.ROW_LABEL, SEAT.SEAT_NUMBER)
            .from(SEAT)
            .where(SEAT.EVENT_ID.eq(eventId))
            .and(DSL.row(SEAT.SECTION_CODE, SEAT.ROW_LABEL, SEAT.SEAT_NUMBER).in(rows(keys)))
            .and(SEAT.STATUS.eq("AVAILABLE")
                .or(SEAT.STATUS.eq("HELD").and(SEAT.HOLD_EXPIRES_AT.le(DSL.currentOffsetDateTime()))))
            .orderBy(SEAT.SECTION_CODE, SEAT.ROW_LABEL, SEAT.SEAT_NUMBER)
            .forUpdate());
    return dsl.with(picked)
        .update(SEAT)
        .set(SEAT.STATUS, "HELD")
        .set(SEAT.HOLD_ID, holdId)
        .set(SEAT.HOLD_EXPIRES_AT, expiryIn(ttl))
        .set(SEAT.UPDATED_SEQ, nextSeq())
        .from(picked)
        .where(SEAT.EVENT_ID.eq(eventId))
        .and(SEAT.SECTION_CODE.eq(picked.field(SEAT.SECTION_CODE)))
        .and(SEAT.ROW_LABEL.eq(picked.field(SEAT.ROW_LABEL)))
        .and(SEAT.SEAT_NUMBER.eq(picked.field(SEAT.SEAT_NUMBER)))
        .execute();
  }

  /** HELD chưa hết hạn của đúng hold này sang SOLD. Số dòng phải bằng số ghế của hold. */
  public int confirm(UUID eventId, UUID holdId) {
    CommonTableExpression<Record3<String, String, Integer>> picked = DSL.name("picked").as(
        DSL.select(SEAT.SECTION_CODE, SEAT.ROW_LABEL, SEAT.SEAT_NUMBER)
            .from(SEAT)
            .where(SEAT.EVENT_ID.eq(eventId))
            .and(SEAT.HOLD_ID.eq(holdId))
            .and(SEAT.STATUS.eq("HELD"))
            .and(SEAT.HOLD_EXPIRES_AT.gt(DSL.currentOffsetDateTime()))
            .orderBy(SEAT.SECTION_CODE, SEAT.ROW_LABEL, SEAT.SEAT_NUMBER)
            .forUpdate());
    return dsl.with(picked)
        .update(SEAT)
        .set(SEAT.STATUS, "SOLD")
        .setNull(SEAT.HOLD_EXPIRES_AT)
        .set(SEAT.UPDATED_SEQ, nextSeq())
        .from(picked)
        .where(SEAT.EVENT_ID.eq(eventId))
        .and(SEAT.SECTION_CODE.eq(picked.field(SEAT.SECTION_CODE)))
        .and(SEAT.ROW_LABEL.eq(picked.field(SEAT.ROW_LABEL)))
        .and(SEAT.SEAT_NUMBER.eq(picked.field(SEAT.SEAT_NUMBER)))
        .execute();
  }

  /**
   * Nhả các ghế còn HELD của đúng hold này (kể cả đã quá hạn nhưng chưa bị ai giữ lại) và trả khóa các ghế
   * THỰC SỰ được nhả (có thể ít hơn số ghế của hold nếu người khác đã giữ lại ghế quá hạn).
   */
  public List<String> release(UUID eventId, UUID holdId) {
    return dsl.resultQuery("""
            with picked as (
              select section_code, row_label, seat_number from seat
              where event_id = {0} and hold_id = {1} and status = 'HELD'
              order by section_code, row_label, seat_number for update)
            update seat set status = 'AVAILABLE', hold_id = null, hold_expires_at = null,
                            updated_seq = nextval('seat_change_seq')
            from picked
            where seat.event_id = {0} and seat.section_code = picked.section_code
              and seat.row_label = picked.row_label and seat.seat_number = picked.seat_number
            returning seat.section_code, seat.row_label, seat.seat_number
            """, DSL.val(eventId), DSL.val(holdId))
        .fetch(r -> new SeatKey(r.get(0, String.class), r.get(1, String.class), r.get(2, Integer.class)).value());
  }

  /** Các khóa không tồn tại cho sự kiện này (dùng sau khi hold thiếu dòng, để phân biệt "không có" và "đã bị giữ"). */
  public List<String> missing(UUID eventId, List<SeatKey> keys) {
    var existing = dsl.select(SEAT.SECTION_CODE, SEAT.ROW_LABEL, SEAT.SEAT_NUMBER)
        .from(SEAT)
        .where(SEAT.EVENT_ID.eq(eventId))
        .and(DSL.row(SEAT.SECTION_CODE, SEAT.ROW_LABEL, SEAT.SEAT_NUMBER).in(rows(keys)))
        .fetch(r -> new SeatKey(r.value1(), r.value2(), r.value3()));
    return keys.stream().filter(k -> !existing.contains(k)).map(SeatKey::value).toList();
  }

  /**
   * Các ghế trong danh sách hiện không giữ được (SOLD hoặc HELD chưa hết hạn) bởi hold khác.
   * Gọi trong cùng giao dịch với hold(): loại ghế vừa được chính holdId này giữ.
   */
  public List<String> unavailable(UUID eventId, List<SeatKey> keys, UUID holdId) {
    return dsl.select(SEAT.SECTION_CODE, SEAT.ROW_LABEL, SEAT.SEAT_NUMBER)
        .from(SEAT)
        .where(SEAT.EVENT_ID.eq(eventId))
        .and(DSL.row(SEAT.SECTION_CODE, SEAT.ROW_LABEL, SEAT.SEAT_NUMBER).in(rows(keys)))
        .and(SEAT.HOLD_ID.ne(holdId))
        .and(SEAT.STATUS.eq("SOLD")
            .or(SEAT.STATUS.eq("HELD").and(SEAT.HOLD_EXPIRES_AT.gt(DSL.currentOffsetDateTime()))))
        .orderBy(SEAT.SECTION_CODE, SEAT.ROW_LABEL, SEAT.SEAT_NUMBER)
        .fetch(r -> new SeatKey(r.value1(), r.value2(), r.value3()).value());
  }

  /** Trạng thái hiệu lực: HELD đã quá hạn tính là AVAILABLE. Sắp xếp theo section_order, row_order, seat_number. */
  public List<SeatRow> snapshot(UUID eventId) {
    Field<String> effective = DSL.case_()
        .when(SEAT.STATUS.eq("HELD").and(SEAT.HOLD_EXPIRES_AT.le(DSL.currentOffsetDateTime())), DSL.inline("AVAILABLE"))
        .else_(SEAT.STATUS);
    return dsl.select(SEAT.SECTION_CODE, SEAT.ROW_LABEL, SEAT.SECTION_ORDER, SEAT.ROW_ORDER, SEAT.SEAT_NUMBER, effective)
        .from(SEAT)
        .where(SEAT.EVENT_ID.eq(eventId))
        .orderBy(SEAT.SECTION_ORDER, SEAT.ROW_ORDER, SEAT.SEAT_NUMBER)
        .fetch(r -> new SeatRow(r.value1(), r.value2(), r.value3(), r.value4(), r.value5(), r.value6()));
  }

  public long version(UUID eventId) {
    Long max = dsl.select(DSL.max(SEAT.UPDATED_SEQ)).from(SEAT).where(SEAT.EVENT_ID.eq(eventId)).fetchOne(0, Long.class);
    return max == null ? 0 : max;
  }
}
