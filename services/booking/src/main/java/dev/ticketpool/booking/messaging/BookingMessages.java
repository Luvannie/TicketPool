package dev.ticketpool.booking.messaging;

import java.util.List;
import java.util.UUID;

/** Hợp đồng thông điệp mà booking gửi đi (ADR 0006 mục 3, 4, 5). Record dây của booking, không dùng lại lớp của service khác. */
public final class BookingMessages {

  public static final String SEAT_COMMANDS = "seat-inventory.commands";
  public static final String PAYMENT_COMMANDS = "payment.commands";
  public static final String EVENTS = "booking.events";

  /** Hai topic trả lời do seat-inventory và payment sở hữu; booking chỉ đọc chúng và sở hữu hai DLT của chúng (E2). */
  public static final String SEAT_REPLIES = "seat-inventory.replies";
  public static final String PAYMENT_REPLIES = "payment.replies";
  public static final String SEAT_REPLIES_DLT = SEAT_REPLIES + ".DLT";
  public static final String PAYMENT_REPLIES_DLT = PAYMENT_REPLIES + ".DLT";

  public static final String HOLD_SEATS = "HoldSeats";
  public static final String CONFIRM_SEATS = "ConfirmSeats";
  public static final String RELEASE_SEATS = "ReleaseSeats";
  public static final String CHARGE_PAYMENT = "ChargePayment";
  public static final String REFUND_PAYMENT = "RefundPayment";

  public static final String BOOKING_CONFIRMED = "BookingConfirmed";
  public static final String BOOKING_FAILED = "BookingFailed";
  public static final String BOOKING_EXPIRED = "BookingExpired";
  public static final String BOOKING_CANCELLED = "BookingCancelled";

  public static final String SEATS_HELD = "SeatsHeld";
  public static final String SEATS_HOLD_FAILED = "SeatsHoldFailed";
  public static final String SEATS_CONFIRMED = "SeatsConfirmed";
  public static final String SEATS_CONFIRM_FAILED = "SeatsConfirmFailed";
  public static final String SEATS_RELEASED = "SeatsReleased";
  public static final String SEATS_RELEASE_FAILED = "SeatsReleaseFailed";
  public static final String PAYMENT_SUCCEEDED = "PaymentSucceeded";
  public static final String PAYMENT_FAILED = "PaymentFailed";
  public static final String PAYMENT_REFUNDED = "PaymentRefunded";
  public static final String REFUND_FAILED = "RefundFailed";

  /** booking.failure_code là varchar(40): một mã dài hơn làm UPDATE ném lỗi và transaction đi vào DLT một cách im lặng. */
  public static final int MAX_FAILURE_CODE_LENGTH = 40;

  private BookingMessages() {}

  public record HoldSeats(UUID bookingId, UUID eventId, String owner, List<String> seats) {}

  public record ConfirmSeats(UUID bookingId) {}

  public record ReleaseSeats(UUID bookingId) {}

  /** amountMinor là long nên Jackson ghi 2500, không 2500.0 (EnvelopeCodec của payment từ chối số thực). */
  public record ChargePayment(UUID bookingId, long amountMinor, String currency, String paymentToken) {}

  public record RefundPayment(UUID bookingId, String reason) {}

  /** contactEmail có thể null (E11); chỉ sự kiện này mang email. */
  public record BookingConfirmed(UUID bookingId, UUID eventId, String owner, List<String> seats, String contactEmail) {}

  public record BookingFailed(UUID bookingId, String code) {}

  public record BookingExpired(UUID bookingId) {}

  public record BookingCancelled(UUID bookingId) {}

  /** Trả lời: chỉ các trường booking ĐỌC (E19). Phần định danh của mọi trả lời; không mang gì khác. */
  public record BookingRef(UUID bookingId) {}

  /** expiresAt là chuỗi để mọi dạng khác ISO-8601 (số epoch, ngày không giờ) bị từ chối thay vì bị Jackson ép kiểu. */
  public record SeatsHeldReply(UUID bookingId, String expiresAt) {}

  /** Dùng chung cho SeatsHoldFailed, SeatsConfirmFailed, SeatsReleaseFailed, PaymentFailed, RefundFailed. */
  public record FailureReply(UUID bookingId, String code) {}
}
