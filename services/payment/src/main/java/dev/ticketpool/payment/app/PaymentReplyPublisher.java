package dev.ticketpool.payment.app;

/**
 * Cổng ra trả lời. Một lớp cài đặt duy nhất (messaging.OutboxPaymentReplyPublisher) ghi outbox trong CÙNG transaction
 * với bên gọi: handler (đường trực tiếp) và PaymentCompleter (đường bất đồng bộ) dùng chung, nên traceId được chặn và
 * thông báo lỗi được cắt ở đúng một chỗ. Pending không sinh trả lời.
 */
public interface PaymentReplyPublisher {

  void publish(PaymentOutcome outcome, String traceId);
}
