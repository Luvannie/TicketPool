package dev.ticketpool.payment.app;

import java.util.UUID;

/** Kết quả nghiệp vụ của một lệnh. Lỗi nghiệp vụ là giá trị trả về, không phải exception (xem ADR 0009 về NESTED). */
public sealed interface PaymentOutcome {

  UUID bookingId();

  record Succeeded(UUID bookingId, String paymentRef) implements PaymentOutcome {}

  record Failed(UUID bookingId, PaymentFailure failure) implements PaymentOutcome {}

  /** paymentRef null khi chưa từng tính tiền (bia mộ, đã bị từ chối, đã hủy lúc PENDING). */
  record Refunded(UUID bookingId, String paymentRef) implements PaymentOutcome {}

  record RefundFailed(UUID bookingId, PaymentFailure failure) implements PaymentOutcome {}

  /** Dòng đang PENDING: chưa có trả lời lúc này, PaymentCompleter sẽ trả khi đến hạn. */
  record Pending(UUID bookingId) implements PaymentOutcome {}
}
