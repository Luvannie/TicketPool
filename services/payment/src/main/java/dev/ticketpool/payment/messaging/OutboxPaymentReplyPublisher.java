package dev.ticketpool.payment.messaging;

import dev.ticketpool.messaging.OutboxWriter;
import dev.ticketpool.payment.app.Bounded;
import dev.ticketpool.payment.app.PaymentOutcome;
import dev.ticketpool.payment.app.PaymentOutcome.Failed;
import dev.ticketpool.payment.app.PaymentOutcome.Pending;
import dev.ticketpool.payment.app.PaymentOutcome.RefundFailed;
import dev.ticketpool.payment.app.PaymentOutcome.Refunded;
import dev.ticketpool.payment.app.PaymentOutcome.Succeeded;
import dev.ticketpool.payment.app.PaymentReplyPublisher;
import org.springframework.stereotype.Component;

/** Ghi trả lời vào outbox, key = bookingId. Mỗi lệnh sinh đúng một trả lời, trừ Pending (completer sẽ trả sau). */
@Component
class OutboxPaymentReplyPublisher implements PaymentReplyPublisher {

  private final OutboxWriter outbox;

  OutboxPaymentReplyPublisher(OutboxWriter outbox) {
    this.outbox = outbox;
  }

  @Override
  public void publish(PaymentOutcome outcome, String traceId) {
    String trace = Bounded.text(traceId, Bounded.TRACE_ID_MAX);
    switch (outcome) {
      case Succeeded o -> write(o, PaymentMessages.PAYMENT_SUCCEEDED,
          new PaymentMessages.PaymentSucceededReply(o.bookingId(), o.paymentRef()), trace);
      case Failed o -> write(o, PaymentMessages.PAYMENT_FAILED, PaymentMessages.failure(o.bookingId(), o.failure()), trace);
      case Refunded o -> write(o, PaymentMessages.PAYMENT_REFUNDED,
          new PaymentMessages.PaymentRefundedReply(o.bookingId(), o.paymentRef()), trace);
      case RefundFailed o -> write(o, PaymentMessages.REFUND_FAILED, PaymentMessages.failure(o.bookingId(), o.failure()), trace);
      case Pending o -> { }
    }
  }

  private void write(PaymentOutcome outcome, String type, Object payload, String traceId) {
    outbox.write(PaymentMessages.REPLIES, type, outcome.bookingId().toString(), payload, traceId);
  }
}
