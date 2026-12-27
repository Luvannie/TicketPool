package dev.ticketpool.booking.app;

/** Cổng duy nhất tới outbox: mọi phương thức nhận LockedBooking đầu tiên (ArchUnit kiểm), ghi trong transaction của người gọi. */
public interface BookingOutbox {

  /** Lệnh tới seat-inventory hoặc payment; khóa Kafka là bookingId, traceId của booking. Mỗi lần gọi là một messageId mới. */
  void send(LockedBooking booking, Command command);

  /** Sự kiện của booking sang booking.events. */
  void emit(LockedBooking booking, BookingEvent event);
}
