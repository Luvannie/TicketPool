package dev.ticketpool.booking.messaging;

import dev.ticketpool.booking.app.ReplyService;
import dev.ticketpool.booking.app.SagaInput;
import dev.ticketpool.messaging.Envelope;
import dev.ticketpool.messaging.EnvelopeCodec;
import dev.ticketpool.messaging.Inbox;
import dev.ticketpool.messaging.MalformedMessageException;
import dev.ticketpool.messaging.Text;
import java.time.DateTimeException;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Một trả lời của seat-inventory hoặc payment: giải mã và kiểm TRƯỚC (thông điệp hỏng không chạm DB, đi thẳng DLT), rồi trong MỘT
 * transaction: dòng inbox (khóa là messageId và topic, E15), dòng booking, lệnh kế tiếp và sự kiện cuối. Lỗi kỹ thuật bay ra ngoài
 * và hoàn tác tất cả (kể cả dòng inbox) để consumer thử lại rồi DLT. Thông báo của MalformedMessageException do lớp này ném không
 * chứa dữ liệu của thông điệp (kiểu, mã, thời điểm): chúng đi vào log và header của DLT. Dòng log chỉ mang id và kiểu đã được khớp
 * với một hằng, nên không có chuỗi nào từ ngoài vào log.
 */
@Component
public class ReplyHandler {

  private static final Logger log = LoggerFactory.getLogger(ReplyHandler.class);
  /** EnvelopeCodec không có trạng thái và service không tùy biến nó; toInput là hàm thuần (Task 7a gọi nó cho pact) nên không nhận bean. */
  private static final EnvelopeCodec CODEC = new EnvelopeCodec();

  private final Inbox inbox;
  private final ReplyService replies;
  private final TransactionTemplate tx;

  ReplyHandler(Inbox inbox, ReplyService replies, PlatformTransactionManager transactionManager) {
    this.inbox = inbox;
    this.replies = replies;
    this.tx = new TransactionTemplate(transactionManager);
  }

  public void handle(String topic, Envelope envelope) {
    SagaInput input = toInput(topic, envelope);
    UUID bookingId = requireBookingId(envelope);
    tx.executeWithoutResult(status -> {
      if (!inbox.firstDelivery(envelope.messageId(), topic)) {
        log.info("Duplicate delivery of {} {} on {} ignored", envelope.type(), envelope.messageId(), topic);
        return;
      }
      replies.apply(bookingId, input);
    });
  }

  /** Ánh xạ thuần (topic, type) sang đầu vào của saga. Kiểu lạ, hoặc kiểu của topic kia, là thông điệp hỏng. */
  public static SagaInput toInput(String topic, Envelope e) {
    return switch (topic) {
      case BookingMessages.SEAT_REPLIES -> fromSeatInventory(e);
      case BookingMessages.PAYMENT_REPLIES -> fromPayment(e);
      default -> throw new MalformedMessageException("Not a reply topic");
    };
  }

  private static SagaInput fromSeatInventory(Envelope e) {
    return switch (e.type()) {
      case BookingMessages.SEATS_HELD -> new SagaInput.SeatsHeld(holdExpiry(e));
      case BookingMessages.SEATS_HOLD_FAILED -> new SagaInput.SeatsHoldFailed(failureCode(e));
      case BookingMessages.SEATS_CONFIRMED -> new SagaInput.SeatsConfirmed();
      case BookingMessages.SEATS_CONFIRM_FAILED -> new SagaInput.SeatsConfirmFailed(failureCode(e));
      case BookingMessages.SEATS_RELEASED -> new SagaInput.SeatsReleased();
      case BookingMessages.SEATS_RELEASE_FAILED -> new SagaInput.SeatsReleaseFailed(failureCode(e));
      default -> throw unknownType();
    };
  }

  private static SagaInput fromPayment(Envelope e) {
    return switch (e.type()) {
      case BookingMessages.PAYMENT_SUCCEEDED -> new SagaInput.PaymentSucceeded();
      case BookingMessages.PAYMENT_FAILED -> new SagaInput.PaymentFailed(failureCode(e));
      case BookingMessages.PAYMENT_REFUNDED -> new SagaInput.PaymentRefunded();
      case BookingMessages.REFUND_FAILED -> new SagaInput.RefundFailed(failureCode(e));
      default -> throw unknownType();
    };
  }

  /**
   * Saga cần holdExpiresAt để tính cửa sổ thanh toán: thiếu hoặc sai dạng mà vẫn đi tiếp thì biên margin biến mất lần nữa mà không
   * báo lỗi (Task 3). Chỉ nhận chuỗi ISO-8601 (Instant.parse); số epoch hay ngày không giờ là thông điệp hỏng. Không gắn nguyên
   * nhân vào ngoại lệ vì thông báo của DateTimeException chứa nguyên văn chuỗi đã gửi.
   */
  private static Instant holdExpiry(Envelope e) {
    String expiresAt = CODEC.payload(e, BookingMessages.SeatsHeldReply.class).expiresAt();
    if (expiresAt == null) {
      throw new MalformedMessageException("SeatsHeld needs an expiresAt");
    }
    try {
      return Instant.parse(expiresAt);
    } catch (DateTimeException ex) {
      throw new MalformedMessageException("SeatsHeld.expiresAt is not an ISO-8601 instant");
    }
  }

  /**
   * failure_code là varchar(40) và là một phần của BookingFailed (jsonb): mã dài hơn thì cắt (Text.truncate), mã trống là thông
   * điệp hỏng, mã có NUL cũng vậy (không lưu được vào varchar hay jsonb). Nếu không, UPDATE ném lỗi, transaction hủy, ba lần thử
   * rồi DLT mà booking vẫn kẹt đến hạn kế tiếp.
   */
  private static String failureCode(Envelope e) {
    String code = Text.truncate(CODEC.payload(e, BookingMessages.FailureReply.class).code(), BookingMessages.MAX_FAILURE_CODE_LENGTH);
    if (code == null || code.isBlank()) {
      throw new MalformedMessageException("A failure reply needs a code");
    }
    if (code.indexOf('\0') >= 0) {
      throw new MalformedMessageException("A failure code cannot hold a NUL character");
    }
    return code;
  }

  private static MalformedMessageException unknownType() {
    return new MalformedMessageException("Unknown reply type for this topic");
  }

  /** Thiếu hoặc sai bookingId là thông điệp hỏng: không có dòng nào để áp dụng và không có chỗ để trả lời. */
  private static UUID requireBookingId(Envelope e) {
    UUID bookingId = CODEC.payload(e, BookingMessages.BookingRef.class).bookingId();
    if (bookingId == null || !bookingId.toString().equals(e.key())) {
      throw new MalformedMessageException("Envelope key must equal the bookingId in the payload");
    }
    return bookingId;
  }
}
