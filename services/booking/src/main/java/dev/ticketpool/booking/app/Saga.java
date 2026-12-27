package dev.ticketpool.booking.app;

import static dev.ticketpool.booking.app.BookingState.CANCELLED;
import static dev.ticketpool.booking.app.BookingState.CONFIRMED;
import static dev.ticketpool.booking.app.BookingState.CONFIRMING;
import static dev.ticketpool.booking.app.BookingState.EXPIRED;
import static dev.ticketpool.booking.app.BookingState.FAILED;
import static dev.ticketpool.booking.app.BookingState.PAYMENT_PENDING;
import static dev.ticketpool.booking.app.BookingState.PENDING;
import static dev.ticketpool.booking.app.BookingState.REFUNDING;

import dev.ticketpool.booking.app.SagaInput.Cancel;
import dev.ticketpool.booking.app.SagaInput.Deadline;
import dev.ticketpool.booking.app.SagaInput.PaymentFailed;
import dev.ticketpool.booking.app.SagaInput.PaymentRefunded;
import dev.ticketpool.booking.app.SagaInput.PaymentSucceeded;
import dev.ticketpool.booking.app.SagaInput.RefundFailed;
import dev.ticketpool.booking.app.SagaInput.SeatsConfirmFailed;
import dev.ticketpool.booking.app.SagaInput.SeatsConfirmed;
import dev.ticketpool.booking.app.SagaInput.SeatsHeld;
import dev.ticketpool.booking.app.SagaInput.SeatsHoldFailed;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Bảng (trạng thái x đầu vào) của ADR 0008 mục 5 là một hàm thuần: không đồng hồ, không I/O, không log. Cặp không có trong bảng là Transition.ignored. */
public final class Saga {

  private static final String HOLD_TIMEOUT = "HOLD_TIMEOUT";
  private static final String PAYMENT_TIMEOUT = "PAYMENT_TIMEOUT";
  private static final String HOLD_EXPIRED = "HOLD_EXPIRED";
  private static final String HOLD_NOT_FOUND = "HOLD_NOT_FOUND";
  private static final String LATE_PAYMENT = "LATE_PAYMENT";

  private Saga() {}

  public static Transition create() {
    return new Transition(false, PENDING, null, null, 0, false, DeadlineRule.HOLD_REPLY, null,
        List.of(new Command.HoldSeats()), Optional.empty());
  }

  public static Transition step(Booking b, SagaInput in, SagaTimeouts timeouts) {
    return switch (b.state()) {
      case PENDING -> pending(b, in);
      case PAYMENT_PENDING -> paymentPending(b, in);
      case CONFIRMING -> confirming(b, in, timeouts);
      case REFUNDING -> refunding(b, in, timeouts);
      case FAILED, EXPIRED, CANCELLED -> afterTheEnd(b, in);
      case CONFIRMED -> Transition.ignored(b);
    };
  }

  private static Transition pending(Booking b, SagaInput in) {
    return switch (in) {
      case SeatsHeld held -> new Transition(false, PAYMENT_PENDING, null, null, 0, false, DeadlineRule.PAYMENT_WINDOW,
          held.holdExpiresAt(), List.of(new Command.ChargePayment()), Optional.empty());
      case SeatsHoldFailed failed -> failWith(b, failed.code());
      case Deadline _ -> failWith(b, HOLD_TIMEOUT, new Command.ReleaseSeats());
      case Cancel _ -> finish(b, CANCELLED, null, new BookingEvent.Cancelled(), new Command.ReleaseSeats());
      default -> Transition.ignored(b);
    };
  }

  private static Transition paymentPending(Booking b, SagaInput in) {
    return switch (in) {
      case PaymentSucceeded _ -> enter(b, CONFIRMING, DeadlineRule.CONFIRM_REPLY, new Command.ConfirmSeats());
      case PaymentFailed failed -> failWith(b, failed.code(), new Command.ReleaseSeats());
      case Deadline _ -> startRefund(b, Outcome.FAILED, PAYMENT_TIMEOUT, new Command.ReleaseSeats());
      case Cancel _ -> startRefund(b, Outcome.CANCELLED, null, new Command.ReleaseSeats());
      default -> Transition.ignored(b);
    };
  }

  private static Transition confirming(Booking b, SagaInput in, SagaTimeouts timeouts) {
    return switch (in) {
      case SeatsConfirmed _ -> finish(b, CONFIRMED, null, new BookingEvent.Confirmed());
      case SeatsConfirmFailed failed when HOLD_EXPIRED.equals(failed.code()) || HOLD_NOT_FOUND.equals(failed.code()) ->
          startRefund(b, Outcome.EXPIRED, null);
      case Deadline _ -> resend(b, timeouts, DeadlineRule.CONFIRM_REPLY, new Command.ConfirmSeats());
      default -> Transition.ignored(b);
    };
  }

  private static Transition refunding(Booking b, SagaInput in, SagaTimeouts timeouts) {
    return switch (in) {
      case PaymentRefunded _ -> finish(b, b.outcome().terminalState(), b.failureCode(), refundedEvent(b));
      case RefundFailed _, Deadline _ -> resend(b, timeouts, DeadlineRule.REFUND_REPLY, new Command.RefundPayment(refundReason(b.outcome())));
      default -> Transition.ignored(b);
    };
  }

  private static Transition afterTheEnd(Booking b, SagaInput in) {
    if (in instanceof PaymentSucceeded) {
      return new Transition(false, b.state(), null, b.failureCode(), b.attempts(), false, DeadlineRule.NONE, b.holdExpiresAt(),
          List.of(new Command.RefundPayment(LATE_PAYMENT)), Optional.empty());
    }
    return Transition.ignored(b);
  }

  private static Transition enter(Booking b, BookingState state, DeadlineRule deadline, Command... commands) {
    return new Transition(false, state, null, null, 0, false, deadline, b.holdExpiresAt(), List.of(commands), Optional.empty());
  }

  private static Transition startRefund(Booking b, Outcome outcome, String failureCode, Command... before) {
    var commands = new ArrayList<Command>(List.of(before));
    commands.add(new Command.RefundPayment(refundReason(outcome)));
    return new Transition(false, REFUNDING, outcome, failureCode, 0, false, DeadlineRule.REFUND_REPLY, b.holdExpiresAt(), commands, Optional.empty());
  }

  private static Transition failWith(Booking b, String code, Command... commands) {
    return finish(b, FAILED, code, new BookingEvent.Failed(code), commands);
  }

  private static Transition finish(Booking b, BookingState state, String failureCode, BookingEvent event, Command... commands) {
    return new Transition(false, state, null, failureCode, 0, false, DeadlineRule.NONE, b.holdExpiresAt(), List.of(commands), Optional.of(event));
  }

  /** Gửi lại cho tới trần; quá trần thì giữ nguyên, đặt attention và bỏ hạn (job không quét dòng attention). */
  private static Transition resend(Booking b, SagaTimeouts timeouts, DeadlineRule deadline, Command command) {
    if (b.attempts() < timeouts.maxAttempts()) {
      return new Transition(false, b.state(), b.outcome(), b.failureCode(), b.attempts() + 1, false, deadline, b.holdExpiresAt(),
          List.of(command), Optional.empty());
    }
    return new Transition(false, b.state(), b.outcome(), b.failureCode(), b.attempts(), true, DeadlineRule.NONE, b.holdExpiresAt(),
        List.of(), Optional.empty());
  }

  private static BookingEvent refundedEvent(Booking b) {
    return switch (b.outcome()) {
      case EXPIRED -> new BookingEvent.Expired();
      case CANCELLED -> new BookingEvent.Cancelled();
      case FAILED -> new BookingEvent.Failed(b.failureCode());
    };
  }

  private static String refundReason(Outcome outcome) {
    return switch (outcome) {
      case EXPIRED -> "EXPIRED_HOLD";
      case CANCELLED -> "CANCELLED";
      case FAILED -> PAYMENT_TIMEOUT;
    };
  }
}
