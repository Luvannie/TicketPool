package dev.ticketpool.payment.app;

import dev.ticketpool.payment.persistence.PaymentRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Hoàn tất các dòng PENDING đã đến hạn. Mỗi nhịp là MỘT transaction: khóa lô dòng (FOR UPDATE, chỉ dòng còn PENDING),
 * quyết định bằng đúng hàm của đường trực tiếp (PaymentService.complete) và ghi trả lời vào outbox. Refund khóa cùng
 * dòng nên hai bên loại trừ nhau: dòng đã VOIDED không bao giờ bị tính tiền.
 */
@Service
public class PaymentCompleter {

  public static final int BATCH = 50;

  private final PaymentRepository payments;
  private final PaymentService service;
  private final PaymentReplyPublisher replies;
  private final TransactionTemplate tx;

  public PaymentCompleter(PaymentRepository payments, PaymentService service, PaymentReplyPublisher replies,
      PlatformTransactionManager transactionManager) {
    this.payments = payments;
    this.service = service;
    this.replies = replies;
    this.tx = new TransactionTemplate(transactionManager);
  }

  /** Số dòng đã hoàn tất trong nhịp này (tối đa BATCH). */
  public int completeDue() {
    Integer completed = tx.execute(status -> {
      List<Payment> due = payments.lockDuePending(BATCH);
      for (Payment row : due) {
        replies.publish(service.complete(row), row.traceId());
      }
      return due.size();
    });
    return completed == null ? 0 : completed;
  }
}
