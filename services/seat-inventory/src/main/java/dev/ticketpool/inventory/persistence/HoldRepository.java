package dev.ticketpool.inventory.persistence;

import static dev.ticketpool.inventory.jooq.Tables.HOLD;

import dev.ticketpool.inventory.app.Hold;
import dev.ticketpool.inventory.app.HoldStatus;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.impl.DSL;
import org.jooq.impl.SQLDataType;
import org.springframework.stereotype.Repository;

@Repository
public class HoldRepository {

  private final DSLContext dsl;

  public HoldRepository(DSLContext dsl) {
    this.dsl = dsl;
  }

  /** 1 nếu tạo mới, 0 nếu holdId đã tồn tại (gửi lại). seatKeys phải đã sắp xếp. */
  public int insertIfAbsent(UUID holdId, UUID eventId, String owner, List<String> sortedSeatKeys, Duration ttl) {
    Field<java.time.OffsetDateTime> expiry =
        DSL.field("now() + make_interval(secs => {0})", SQLDataType.TIMESTAMPWITHTIMEZONE, DSL.val(ttl.toSeconds()));
    return dsl.insertInto(HOLD)
        .columns(HOLD.HOLD_ID, HOLD.EVENT_ID, HOLD.OWNER, HOLD.SEAT_KEYS, HOLD.STATUS, HOLD.EXPIRES_AT)
        .values(DSL.val(holdId), DSL.val(eventId), DSL.val(owner), DSL.val(sortedSeatKeys.toArray(String[]::new)),
            DSL.val(HoldStatus.ACTIVE.name()), expiry)
        .onConflict(HOLD.HOLD_ID).doNothing()
        .execute();
  }

  public Optional<Hold> find(UUID holdId) {
    return dsl.selectFrom(HOLD).where(HOLD.HOLD_ID.eq(holdId)).fetchOptional(HoldRepository::toHold);
  }

  /** Khóa dòng hold để tuần tự hóa confirm/release của cùng một hold. */
  public Optional<Hold> findForUpdate(UUID holdId) {
    return dsl.selectFrom(HOLD).where(HOLD.HOLD_ID.eq(holdId)).forUpdate().fetchOptional(HoldRepository::toHold);
  }

  /** Hold ACTIVE đã quá hạn, khóa dòng bằng FOR UPDATE SKIP LOCKED (bỏ qua hold đang bị confirm hoặc release giữ). */
  public List<Hold> lockExpiredActive(int limit) {
    return dsl.selectFrom(HOLD)
        .where(HOLD.STATUS.eq(HoldStatus.ACTIVE.name()))
        .and(HOLD.EXPIRES_AT.le(DSL.currentOffsetDateTime()))
        .orderBy(HOLD.EXPIRES_AT)
        .limit(limit)
        .forUpdate().skipLocked()
        .fetch(HoldRepository::toHold);
  }

  /** Hết hạn theo giờ Postgres (cùng nguồn thời gian với lúc tạo hold). */
  public boolean isExpired(UUID holdId) {
    return dsl.fetchValue("select expires_at <= now() from hold where hold_id = ?", holdId) == Boolean.TRUE;
  }

  public void setStatus(UUID holdId, HoldStatus status) {
    dsl.update(HOLD).set(HOLD.STATUS, status.name()).where(HOLD.HOLD_ID.eq(holdId)).execute();
  }

  private static Hold toHold(org.jooq.Record r) {
    return new Hold(
        r.get(HOLD.HOLD_ID), r.get(HOLD.EVENT_ID), r.get(HOLD.OWNER),
        List.copyOf(Arrays.asList(r.get(HOLD.SEAT_KEYS))),
        HoldStatus.valueOf(r.get(HOLD.STATUS)), r.get(HOLD.EXPIRES_AT).toInstant());
  }
}
