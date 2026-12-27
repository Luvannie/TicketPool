package dev.ticketpool.booking.web;

import dev.ticketpool.booking.app.Booking;
import dev.ticketpool.booking.app.BookingState;
import dev.ticketpool.booking.app.Outcome;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Cái khách được thấy của một booking. Không có owner, token thanh toán, email, trace id, attention và attempts. `paymentDeadline` là
 * thời điểm Deadline làm hỏng khoản thanh toán chưa xong (deadline_at) và CHỈ có ở PAYMENT_PENDING: ở PENDING, CONFIRMING và REFUNDING
 * deadline_at là hạn chờ trả lời hoặc giờ gửi lại, người dùng không làm được gì trước nó.
 */
record BookingView(
    UUID id,
    UUID eventId,
    List<String> seats,
    BookingState state,
    Outcome outcome,
    String failureCode,
    Instant paymentDeadline,
    long amountMinor,
    String currency,
    Instant createdAt,
    Instant updatedAt) {

  static BookingView of(Booking b) {
    Instant paymentDeadline = b.state() == BookingState.PAYMENT_PENDING ? b.deadlineAt() : null;
    return new BookingView(b.id(), b.eventId(), b.seats(), b.state(), b.outcome(), b.failureCode(), paymentDeadline, b.amountMinor(),
        b.currency(), b.createdAt(), b.updatedAt());
  }
}
