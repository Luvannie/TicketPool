package dev.ticketpool.payment.app;

import dev.ticketpool.payment.persistence.PaymentRepository;
import java.time.Duration;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Hoàn tất các dòng PENDING đã đến hạn. Mỗi nhịp là MỘT transaction: khóa lô dòng (FOR UPDATE, chỉ dòng còn PENDING),
 * quyết định bằng đúng hàm của đường trực tiếp (PaymentService.complete) và ghi trả lời vào outbox. Refund khóa cùng
 * dòng nên hai bên loại trừ nhau: dòng đã VOIDED không bao giờ bị tính tiền.
 * Mỗi dòng chạy trong savepoint riêng (NESTED): một dòng hỏng được hoàn tác riêng, ghi log ERROR và bị lùi complete_at
 * thêm retryDelay (đồng hồ Postgres) để không đứng đầu mọi lô; các dòng khỏe trong cùng nhịp vẫn được hoàn tất.
 */
@Service
public class PaymentCompleter {

  public static final int BATCH = 50;
  static final int ERROR_MESSAGE_MAX = 200;

  private static final Logger log = LoggerFactory.getLogger(PaymentCompleter.class);

  private final PaymentRepository payments;
  private final PaymentService service;
  private final PaymentReplyPublisher replies;
  private final TransactionTemplate tx;
  private final TransactionTemplate rowTx;
  private final Duration retryDelay;

  public PaymentCompleter(PaymentRepository payments, PaymentService service, PaymentReplyPublisher replies,
      PlatformTransactionManager transactionManager, @Value("${payment.completer.retry-delay:PT60S}") Duration retryDelay) {
    if (retryDelay.isZero() || retryDelay.isNegative()) {
      throw new IllegalArgumentException("payment.completer.retry-delay must be positive: a row that always fails would lead every batch");
    }
    this.payments = payments;
    this.service = service;
    this.replies = replies;
    this.tx = new TransactionTemplate(transactionManager);
    this.rowTx = new TransactionTemplate(transactionManager);
    this.rowTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_NESTED);
    this.retryDelay = retryDelay;
  }

  /** Số dòng đã lấy trong nhịp này (tối đa BATCH), hoàn tất hay bị lùi lịch: vòng lặp của scheduler dựa vào nó để biết còn dòng đến hạn. */
  public int completeDue() {
    Integer taken = tx.execute(status -> {
      List<Payment> due = payments.lockDuePending(BATCH);
      for (Payment row : due) {
        try {
          rowTx.executeWithoutResult(savepoint -> replies.publish(service.complete(row), row.traceId()));
        } catch (RuntimeException e) {
          payments.postpone(row.bookingId(), retryDelay);
          log.error("Completing payment {} failed, retrying after {}: {}: {}", row.bookingId(), retryDelay,
              e.getClass().getName(), Bounded.text(e.getMessage(), ERROR_MESSAGE_MAX));
        }
      }
      return due.size();
    });
    return taken == null ? 0 : taken;
  }
}
