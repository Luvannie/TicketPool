package dev.ticketpool.booking.messaging;

import dev.ticketpool.booking.app.Booking;
import dev.ticketpool.booking.app.BookingEvent;
import dev.ticketpool.booking.app.BookingOutbox;
import dev.ticketpool.booking.app.Command;
import dev.ticketpool.booking.app.LockedBooking;
import dev.ticketpool.messaging.OutboxWriter;
import org.springframework.stereotype.Component;

/**
 * Lớp DUY NHẤT chạm OutboxWriter (ArchUnit ép). Khóa Kafka là bookingId, traceId lấy từ booking (E4). OutboxWriter sinh một
 * messageId mới ở MỖI lần ghi (read-in-repo), nên một lệnh gửi lại không bao giờ bị inbox của bên nhận coi là trùng. Chỉ đọc
 * các cột bất biến của ảnh chụp (id, owner, event, ghế, tiền, token, email, trace); mã và lý do lấy từ lệnh hoặc sự kiện.
 */
@Component
class OutboxBookingOutbox implements BookingOutbox {

  private final OutboxWriter outbox;

  OutboxBookingOutbox(OutboxWriter outbox) {
    this.outbox = outbox;
  }

  @Override
  public void send(LockedBooking locked, Command command) {
    Booking b = locked.booking();
    switch (command) {
      case Command.HoldSeats _ -> write(BookingMessages.SEAT_COMMANDS, BookingMessages.HOLD_SEATS, b,
          new BookingMessages.HoldSeats(b.id(), b.eventId(), b.owner(), b.seats()));
      case Command.ChargePayment _ -> write(BookingMessages.PAYMENT_COMMANDS, BookingMessages.CHARGE_PAYMENT, b,
          new BookingMessages.ChargePayment(b.id(), b.amountMinor(), b.currency(), b.paymentToken()));
      case Command.ConfirmSeats _ -> write(BookingMessages.SEAT_COMMANDS, BookingMessages.CONFIRM_SEATS, b,
          new BookingMessages.ConfirmSeats(b.id()));
      case Command.ReleaseSeats _ -> write(BookingMessages.SEAT_COMMANDS, BookingMessages.RELEASE_SEATS, b,
          new BookingMessages.ReleaseSeats(b.id()));
      case Command.RefundPayment refund -> write(BookingMessages.PAYMENT_COMMANDS, BookingMessages.REFUND_PAYMENT, b,
          new BookingMessages.RefundPayment(b.id(), refund.reason()));
    }
  }

  @Override
  public void emit(LockedBooking locked, BookingEvent event) {
    Booking b = locked.booking();
    switch (event) {
      case BookingEvent.Confirmed _ -> write(BookingMessages.EVENTS, BookingMessages.BOOKING_CONFIRMED, b,
          new BookingMessages.BookingConfirmed(b.id(), b.eventId(), b.owner(), b.seats(), b.contactEmail()));
      case BookingEvent.Failed failed -> write(BookingMessages.EVENTS, BookingMessages.BOOKING_FAILED, b,
          new BookingMessages.BookingFailed(b.id(), failed.code()));
      case BookingEvent.Expired _ -> write(BookingMessages.EVENTS, BookingMessages.BOOKING_EXPIRED, b,
          new BookingMessages.BookingExpired(b.id()));
      case BookingEvent.Cancelled _ -> write(BookingMessages.EVENTS, BookingMessages.BOOKING_CANCELLED, b,
          new BookingMessages.BookingCancelled(b.id()));
    }
  }

  private void write(String topic, String type, Booking b, Object payload) {
    outbox.write(topic, type, b.id().toString(), payload, b.traceId());
  }
}
