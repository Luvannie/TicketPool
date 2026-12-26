package dev.ticketpool.payment.persistence;

import static dev.ticketpool.payment.jooq.Tables.PAYMENT;

import dev.ticketpool.payment.app.ChargeRequest;
import dev.ticketpool.payment.app.Payment;
import dev.ticketpool.payment.app.PaymentStatus;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.impl.DSL;
import org.jooq.impl.SQLDataType;
import org.springframework.stereotype.Repository;

/** Mọi thời điểm lấy từ đồng hồ Postgres (now()), không bao giờ từ JVM. */
@Repository
public class PaymentRepository {

  private final DSLContext dsl;

  public PaymentRepository(DSLContext dsl) {
    this.dsl = dsl;
  }

  /** 1 nếu tạo dòng PENDING mới, 0 nếu bookingId đã có dòng (gửi lại hoặc đua với giao dịch khác). */
  public int insertPending(ChargeRequest request, String token, Duration latency) {
    Field<OffsetDateTime> completeAt =
        DSL.field("now() + make_interval(secs => {0})", SQLDataType.TIMESTAMPWITHTIMEZONE, DSL.val(latency.toNanos() / 1e9));
    return dsl.insertInto(PAYMENT)
        .set(PAYMENT.BOOKING_ID, request.bookingId())
        .set(PAYMENT.STATUS, PaymentStatus.PENDING.name())
        .set(PAYMENT.AMOUNT_MINOR, request.amountMinor())
        .set(PAYMENT.CURRENCY, request.currency())
        .set(PAYMENT.PAYMENT_TOKEN, token)
        .set(PAYMENT.TRACE_ID, request.traceId())
        .set(PAYMENT.COMPLETE_AT, completeAt)
        .onConflict(PAYMENT.BOOKING_ID).doNothing()
        .execute();
  }

  /** Bia mộ: Refund đến trước Charge. Không có số tiền; Charge đến sau thấy VOIDED. */
  public int insertVoided(UUID bookingId) {
    return dsl.insertInto(PAYMENT)
        .set(PAYMENT.BOOKING_ID, bookingId)
        .set(PAYMENT.STATUS, PaymentStatus.VOIDED.name())
        .onConflict(PAYMENT.BOOKING_ID).doNothing()
        .execute();
  }

  public Optional<Payment> lock(UUID bookingId) {
    return dsl.selectFrom(PAYMENT).where(PAYMENT.BOOKING_ID.eq(bookingId)).forUpdate()
        .fetchOptional(PaymentRepository::toPayment);
  }

  /** Dòng PENDING đã đến hạn, khóa bằng FOR UPDATE. Điều kiện status là thứ ngăn completer tính tiền dòng đã VOIDED. */
  public List<Payment> lockDuePending(int limit) {
    return dsl.selectFrom(PAYMENT)
        .where(PAYMENT.STATUS.eq(PaymentStatus.PENDING.name()))
        .and(PAYMENT.COMPLETE_AT.le(DSL.currentOffsetDateTime()))
        .orderBy(PAYMENT.COMPLETE_AT)
        .limit(limit)
        .forUpdate()
        .fetch(PaymentRepository::toPayment);
  }

  /** Lùi complete_at của một dòng PENDING đang hỏng thêm delay (đồng hồ Postgres), để nó không đứng đầu mọi lô. Dòng không còn PENDING thì không đổi. */
  public void postpone(UUID bookingId, Duration delay) {
    dsl.update(PAYMENT)
        .set(PAYMENT.COMPLETE_AT,
            DSL.field("now() + make_interval(secs => {0})", SQLDataType.TIMESTAMPWITHTIMEZONE, DSL.val(delay.toNanos() / 1e9)))
        .set(PAYMENT.UPDATED_AT, DSL.currentOffsetDateTime())
        .where(PAYMENT.BOOKING_ID.eq(bookingId))
        .and(PAYMENT.STATUS.eq(PaymentStatus.PENDING.name()))
        .execute();
  }

  public void markCharged(UUID bookingId, String paymentRef) {
    transition(bookingId, PaymentStatus.CHARGED, paymentRef, null);
  }

  public void markDeclined(UUID bookingId, String failureCode) {
    transition(bookingId, PaymentStatus.DECLINED, null, failureCode);
  }

  public void markVoided(UUID bookingId) {
    transition(bookingId, PaymentStatus.VOIDED, null, null);
  }

  public void markRefunded(UUID bookingId) {
    transition(bookingId, PaymentStatus.REFUNDED, null, null);
  }

  private void transition(UUID bookingId, PaymentStatus status, String paymentRef, String failureCode) {
    var step = dsl.update(PAYMENT)
        .set(PAYMENT.STATUS, status.name())
        .set(PAYMENT.UPDATED_AT, DSL.currentOffsetDateTime());
    if (paymentRef != null) {
      step = step.set(PAYMENT.PAYMENT_REF, paymentRef);
    }
    if (failureCode != null) {
      step = step.set(PAYMENT.FAILURE_CODE, failureCode);
    }
    step.where(PAYMENT.BOOKING_ID.eq(bookingId)).execute();
  }

  private static Payment toPayment(org.jooq.Record r) {
    return new Payment(
        r.get(PAYMENT.BOOKING_ID), PaymentStatus.valueOf(r.get(PAYMENT.STATUS)), r.get(PAYMENT.AMOUNT_MINOR),
        r.get(PAYMENT.CURRENCY), r.get(PAYMENT.PAYMENT_TOKEN), r.get(PAYMENT.PAYMENT_REF),
        r.get(PAYMENT.FAILURE_CODE), r.get(PAYMENT.TRACE_ID));
  }
}
