package dev.ticketpool.booking.app;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Giá trị mới của dòng booking cùng các lệnh và sự kiện phải ghi trong cùng transaction. `holdExpiresAt` là giá trị mới của cột
 * hold_expires_at (của SeatsHeld khi vừa nhận, còn lại giữ nguyên) để SQL tính PAYMENT_WINDOW từ tham số chứ không từ dòng cũ.
 */
public record Transition(
    boolean ignored,
    BookingState state,
    Outcome outcome,
    String failureCode,
    int attempts,
    boolean attention,
    DeadlineRule deadline,
    Instant holdExpiresAt,
    List<Command> commands,
    Optional<BookingEvent> event) {

  public Transition {
    Objects.requireNonNull(state, "state");
    Objects.requireNonNull(deadline, "deadline");
    commands = List.copyOf(commands);
    Objects.requireNonNull(event, "event");
    Booking.requireConsistent(state, outcome, failureCode, attempts, attention);
    if (ignored != (deadline == DeadlineRule.UNCHANGED)) {
      throw new IllegalArgumentException("UNCHANGED is the deadline of an ignored step and of nothing else: " + deadline);
    }
    if (ignored && (!commands.isEmpty() || event.isPresent())) {
      throw new IllegalArgumentException("an ignored step sends and emits nothing");
    }
    if (state.isTerminal() && deadline != DeadlineRule.NONE && deadline != DeadlineRule.UNCHANGED) {
      throw new IllegalArgumentException("a terminal state has no deadline: " + deadline);
    }
  }

  /** Bước bị bỏ qua: mọi trường là của chính booking, không lệnh, không sự kiện, hạn giữ nguyên. */
  public static Transition ignored(Booking b) {
    return new Transition(true, b.state(), b.outcome(), b.failureCode(), b.attempts(), b.attention(), DeadlineRule.UNCHANGED,
        b.holdExpiresAt(), List.of(), Optional.empty());
  }
}
