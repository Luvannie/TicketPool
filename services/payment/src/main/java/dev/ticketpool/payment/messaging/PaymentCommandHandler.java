package dev.ticketpool.payment.messaging;

import dev.ticketpool.messaging.Envelope;
import dev.ticketpool.messaging.EnvelopeCodec;
import dev.ticketpool.messaging.Inbox;
import dev.ticketpool.messaging.MalformedMessageException;
import dev.ticketpool.payment.app.Bounded;
import dev.ticketpool.payment.app.ChargeRequest;
import dev.ticketpool.payment.app.PaymentFailure;
import dev.ticketpool.payment.app.PaymentOutcome;
import dev.ticketpool.payment.app.PaymentReplyPublisher;
import dev.ticketpool.payment.app.PaymentService;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Xử lý một lệnh trong MỘT transaction: dòng inbox, PaymentService và trả lời. Lỗi nghiệp vụ là giá trị
 * PaymentOutcome nên transaction VẪN commit (không cần savepoint NESTED như seat-inventory); lỗi kỹ thuật bay ra
 * ngoài, rollback tất cả (kể cả dòng inbox) để consumer retry rồi DLT. Message của exception không chứa dữ liệu client.
 */
@Component
public class PaymentCommandHandler {

  static final String CONSUMER = PaymentMessages.COMMANDS;

  private static final Logger log = LoggerFactory.getLogger(PaymentCommandHandler.class);

  private final PaymentService payments;
  private final Inbox inbox;
  private final EnvelopeCodec codec;
  private final PaymentReplyPublisher replies;
  private final TransactionTemplate tx;

  PaymentCommandHandler(PaymentService payments, Inbox inbox, EnvelopeCodec codec, PaymentReplyPublisher replies,
      PlatformTransactionManager transactionManager) {
    this.payments = payments;
    this.inbox = inbox;
    this.codec = codec;
    this.replies = replies;
    this.tx = new TransactionTemplate(transactionManager);
  }

  public void handle(Envelope envelope) {
    tx.executeWithoutResult(status -> {
      if (!inbox.firstDelivery(envelope.messageId(), CONSUMER)) {
        log.info("Duplicate delivery of {} {} ignored", Bounded.text(envelope.type(), 50), envelope.messageId());
        return;
      }
      switch (envelope.type()) {
        case PaymentMessages.CHARGE_PAYMENT -> charge(envelope);
        case PaymentMessages.REFUND_PAYMENT -> refund(envelope);
        default -> throw new MalformedMessageException("Unknown command type");
      }
    });
  }

  /**
   * Thiếu hoặc sai bookingId là thông điệp hỏng (không có chỗ để trả lời): DLT. Payload đọc được bookingId mà các trường
   * còn lại sai kiểu (số tiền 10.5, "100", 1e3, [1], tiền tệ là object...) là đầu vào sai của một booking cụ thể:
   * INVALID_PAYMENT_REQUEST, khách phải biết (ADR 0008 mục 4), không tạo dòng thanh toán.
   */
  private void charge(Envelope envelope) {
    UUID bookingId = requireBookingId(envelope, codec.payload(envelope, PaymentMessages.BookingRef.class).bookingId());
    PaymentMessages.ChargePayment cmd;
    try {
      cmd = codec.payload(envelope, PaymentMessages.ChargePayment.class);
    } catch (MalformedMessageException e) {
      replies.publish(new PaymentOutcome.Failed(bookingId, PaymentFailure.INVALID_PAYMENT_REQUEST), envelope.traceId());
      return;
    }
    PaymentOutcome outcome = payments.charge(
        new ChargeRequest(bookingId, cmd.amountMinor(), cmd.currency(), cmd.paymentToken(), envelope.traceId()));
    replies.publish(outcome, envelope.traceId());
  }

  private void refund(Envelope envelope) {
    PaymentMessages.RefundPayment cmd = codec.payload(envelope, PaymentMessages.RefundPayment.class);
    UUID bookingId = requireBookingId(envelope, cmd.bookingId());
    replies.publish(payments.refund(bookingId, cmd.reason()), envelope.traceId());
  }

  private static UUID requireBookingId(Envelope envelope, UUID bookingId) {
    if (bookingId == null || !bookingId.toString().equals(envelope.key())) {
      throw new MalformedMessageException("Envelope key must equal the bookingId in the payload");
    }
    return bookingId;
  }
}
