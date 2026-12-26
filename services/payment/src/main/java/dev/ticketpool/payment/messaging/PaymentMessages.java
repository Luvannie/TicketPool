package dev.ticketpool.payment.messaging;

import dev.ticketpool.messaging.LenientTextDeserializer;
import dev.ticketpool.messaging.Text;
import dev.ticketpool.payment.app.PaymentFailure;
import java.util.UUID;
import tools.jackson.databind.annotation.JsonDeserialize;

/** Hợp đồng thông điệp của payment (ADR 0006 mục 4, ADR 0008 mục 3 và 4). Tên topic và type là chuỗi cố định. */
public final class PaymentMessages {

  public static final String COMMANDS = "payment.commands";
  public static final String REPLIES = "payment.replies";
  public static final String COMMANDS_DLT = COMMANDS + ".DLT";

  public static final String CHARGE_PAYMENT = "ChargePayment";
  public static final String REFUND_PAYMENT = "RefundPayment";

  public static final String PAYMENT_SUCCEEDED = "PaymentSucceeded";
  public static final String PAYMENT_FAILED = "PaymentFailed";
  public static final String PAYMENT_REFUNDED = "PaymentRefunded";
  public static final String REFUND_FAILED = "RefundFailed";

  public static final int MAX_REPLY_MESSAGE_LENGTH = 200;

  private PaymentMessages() {}

  /** Chỉ phần định danh của một lệnh: đọc được thì có chỗ để trả lời, kể cả khi phần còn lại của payload sai kiểu. */
  public record BookingRef(UUID bookingId) {}

  /** amountMinor là Long để thiếu trường thành null (lỗi nghiệp vụ INVALID_PAYMENT_REQUEST), không thành 0. */
  public record ChargePayment(UUID bookingId, Long amountMinor, String currency, String paymentToken) {}

  /** reason chỉ để log, nhận mọi giá trị JSON (ADR 0008 Errata 5: không bao giờ bị từ chối). */
  public record RefundPayment(UUID bookingId, @JsonDeserialize(using = LenientTextDeserializer.class) String reason) {}

  public record PaymentSucceededReply(UUID bookingId, String paymentRef) {}

  /** paymentRef null khi chưa từng tính tiền. */
  public record PaymentRefundedReply(UUID bookingId, String paymentRef) {}

  /** Dùng chung cho PaymentFailed và RefundFailed. */
  public record Failure(UUID bookingId, String code, String message) {}

  public static Failure failure(UUID bookingId, PaymentFailure failure) {
    return failure(bookingId, failure.name(), failure.message());
  }

  /** Cắt thông báo còn 200 ký tự: một dòng outbox không gửi được sẽ chặn cả relay (ADR 0006 mục 6). */
  public static Failure failure(UUID bookingId, String code, String message) {
    return new Failure(bookingId, code, Text.truncate(message, MAX_REPLY_MESSAGE_LENGTH));
  }
}
