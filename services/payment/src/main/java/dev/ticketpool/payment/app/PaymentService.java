package dev.ticketpool.payment.app;

import dev.ticketpool.payment.app.PaymentOutcome.Failed;
import dev.ticketpool.payment.app.PaymentOutcome.Pending;
import dev.ticketpool.payment.app.PaymentOutcome.RefundFailed;
import dev.ticketpool.payment.app.PaymentOutcome.Refunded;
import dev.ticketpool.payment.app.PaymentOutcome.Succeeded;
import dev.ticketpool.payment.persistence.PaymentRepository;
import java.time.Duration;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Bảng quyết định của ADR 0008 mục 4. Kết quả nghiệp vụ là giá trị trả về (PaymentOutcome), không ném exception, nên
 * transaction của handler không bao giờ rollback-only vì lỗi nghiệp vụ. Mọi đầu vào mà DB không lưu được bị từ chối
 * trước khi chạm DB (độ dài, ký tự điều khiển). Service không ghi outbox: người gọi ghi trả lời.
 * Transaction REQUIRED: gọi từ handler thì tham gia transaction của handler; gọi trần thì tự có transaction.
 */
@Service
public class PaymentService {

  static final int MAX_TOKEN_LENGTH = 50;
  static final int MAX_REASON_LENGTH = 50;
  private static final Pattern CURRENCY = Pattern.compile("[A-Z]{3}");
  private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

  private final PaymentRepository payments;
  private final PaymentDecision decision;
  private final TransactionTemplate tx;

  public PaymentService(PaymentRepository payments, PaymentDecision decision, PlatformTransactionManager transactionManager) {
    this.payments = payments;
    this.decision = decision;
    this.tx = new TransactionTemplate(transactionManager);
  }

  public PaymentOutcome charge(ChargeRequest request) {
    if (!isValid(request)) {
      return new Failed(request.bookingId(), PaymentFailure.INVALID_PAYMENT_REQUEST);
    }
    String token = PaymentDecision.tokenOrDefault(request.paymentToken());
    Duration latency = decision.latency(token);
    return tx.execute(status -> {
      boolean created = payments.insertPending(request, token, latency) == 1;
      Payment row = payments.lock(request.bookingId()).orElseThrow();
      return onCharge(row, request, created && latency.isZero());
    });
  }

  private PaymentOutcome onCharge(Payment row, ChargeRequest request, boolean decideNow) {
    UUID id = row.bookingId();
    if (row.amountMinor() != null
        && !(row.amountMinor().equals(request.amountMinor()) && row.currency().equals(request.currency()))) {
      return new Failed(id, PaymentFailure.PAYMENT_ID_REUSED);
    }
    return switch (row.status()) {
      case PENDING -> decideNow ? complete(row) : new Pending(id);
      case CHARGED -> new Succeeded(id, row.paymentRef());
      case DECLINED -> new Failed(id, PaymentFailure.valueOf(row.failureCode()));
      case VOIDED, REFUNDED -> new Failed(id, PaymentFailure.PAYMENT_VOIDED);
    };
  }

  public PaymentOutcome refund(UUID bookingId, String reason) {
    log.info("Refund requested for booking {} (reason: {})", bookingId, Bounded.text(reason, MAX_REASON_LENGTH));
    return tx.execute(status -> {
      boolean tombstone = payments.insertVoided(bookingId) == 1;
      Payment row = payments.lock(bookingId).orElseThrow();
      if (tombstone) {
        return new Refunded(bookingId, null);
      }
      return switch (row.status()) {
        case PENDING -> {
          payments.markVoided(bookingId);
          yield new Refunded(bookingId, null);
        }
        case CHARGED -> {
          if (decision.refundRejected(row.paymentToken())) {
            yield new RefundFailed(bookingId, PaymentFailure.REFUND_REJECTED);
          }
          payments.markRefunded(bookingId);
          yield new Refunded(bookingId, row.paymentRef());
        }
        case REFUNDED -> new Refunded(bookingId, row.paymentRef());
        case DECLINED, VOIDED -> new Refunded(bookingId, null);
      };
    });
  }

  /** Quyết định cho một dòng PENDING đã khóa. Dùng chung cho đường trực tiếp (độ trễ 0) và PaymentCompleter. */
  PaymentOutcome complete(Payment row) {
    PaymentDecision.Verdict verdict = decision.verdict(row.paymentToken());
    if (verdict.approved()) {
      String paymentRef = "pay_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
      payments.markCharged(row.bookingId(), paymentRef);
      return new Succeeded(row.bookingId(), paymentRef);
    }
    payments.markDeclined(row.bookingId(), verdict.failure().name());
    return new Failed(row.bookingId(), verdict.failure());
  }

  private static boolean isValid(ChargeRequest request) {
    String token = request.paymentToken();
    return request.amountMinor() != null && request.amountMinor() > 0
        && request.currency() != null && CURRENCY.matcher(request.currency()).matches()
        && (token == null || (token.length() <= MAX_TOKEN_LENGTH && token.chars().noneMatch(Character::isISOControl)));
  }
}
