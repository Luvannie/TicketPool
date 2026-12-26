package dev.ticketpool.booking.messaging;

import java.util.List;
import java.util.UUID;

/** Hợp đồng thông điệp mà booking gửi đi (ADR 0006 mục 3, 4, 5). Record dây của booking, không dùng lại lớp của service khác. */
public final class BookingMessages {

  public static final String SEAT_COMMANDS = "seat-inventory.commands";
  public static final String PAYMENT_COMMANDS = "payment.commands";
  public static final String EVENTS = "booking.events";

  public static final String HOLD_SEATS = "HoldSeats";
  public static final String CONFIRM_SEATS = "ConfirmSeats";
  public static final String RELEASE_SEATS = "ReleaseSeats";
  public static final String CHARGE_PAYMENT = "ChargePayment";
  public static final String REFUND_PAYMENT = "RefundPayment";

  public static final String BOOKING_CONFIRMED = "BookingConfirmed";
  public static final String BOOKING_FAILED = "BookingFailed";
  public static final String BOOKING_EXPIRED = "BookingExpired";
  public static final String BOOKING_CANCELLED = "BookingCancelled";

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
}
