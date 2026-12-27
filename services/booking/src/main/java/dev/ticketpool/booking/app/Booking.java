package dev.ticketpool.booking.app;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Ảnh chụp một dòng booking. `due` do SQL tính (deadline_at <= now()) để saga và job không phải đọc đồng hồ. `deadlineAt` là cột deadline_at:
 * hạn chờ trả lời hoặc giờ gửi lại tùy trạng thái, null khi không có hạn.
 */
public record Booking(
    UUID id,
    String owner,
    UUID eventId,
    List<String> seats,
    String paymentToken,
    long amountMinor,
    String currency,
    String contactEmail,
    String traceId,
    BookingState state,
    Outcome outcome,
    String failureCode,
    Instant holdExpiresAt,
    Instant deadlineAt,
    int attempts,
    boolean attention,
    boolean due,
    Instant createdAt,
    Instant updatedAt) {

  public Booking {
    Objects.requireNonNull(id, "id");
    Objects.requireNonNull(state, "state");
    seats = List.copyOf(seats);
    requireConsistent(state, outcome, failureCode, attempts, attention);
  }

  /** Cùng các ràng buộc check của V1__booking.sql: một trạng thái mà dòng SQL không giữ được thì không biểu diễn được. */
  static void requireConsistent(BookingState state, Outcome outcome, String failureCode, int attempts, boolean attention) {
    if ((state == BookingState.REFUNDING) != (outcome != null)) {
      throw new IllegalArgumentException("outcome must be set exactly while REFUNDING: state=" + state + " outcome=" + outcome);
    }
    if ((state == BookingState.FAILED || outcome == Outcome.FAILED) && failureCode == null) {
      throw new IllegalArgumentException("a failed booking needs a failure code: state=" + state + " outcome=" + outcome);
    }
    if (state.isTerminal() && attention) {
      throw new IllegalArgumentException("a terminal booking cannot need attention: state=" + state);
    }
    if (attempts < 0) {
      throw new IllegalArgumentException("attempts must not be negative: " + attempts);
    }
  }
}
