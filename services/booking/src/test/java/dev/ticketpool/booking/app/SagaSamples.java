package dev.ticketpool.booking.app;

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
import dev.ticketpool.booking.app.SagaInput.SeatsReleaseFailed;
import dev.ticketpool.booking.app.SagaInput.SeatsReleased;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Mười bốn đầu vào mẫu và dòng booking dựng sẵn dùng chung cho test của saga. */
final class SagaSamples {

  static final int MAX_ATTEMPTS = 5;
  static final SagaTimeouts TIMEOUTS = new SagaTimeouts(MAX_ATTEMPTS);

  static final Instant CREATED = Instant.parse("2026-12-27T10:00:00Z");
  /** hold_expires_at của mọi booking dựng sẵn ngoài PENDING. */
  static final Instant HOLD_EXPIRES = Instant.parse("2026-12-27T10:10:00Z");
  /** expiresAt mà mẫu SeatsHeld mang, khác HOLD_EXPIRES để test thấy giá trị của đầu vào được dùng. */
  static final Instant HELD_UNTIL = Instant.parse("2026-12-27T10:20:00Z");

  static final SagaInput HELD = new SeatsHeld(HELD_UNTIL);
  static final SagaInput HOLD_FAILED = new SeatsHoldFailed("SEAT_ALREADY_HELD");
  static final SagaInput SEATS_CONFIRMED = new SeatsConfirmed();
  static final SagaInput CONFIRM_EXPIRED = new SeatsConfirmFailed("HOLD_EXPIRED");
  static final SagaInput CONFIRM_NOT_FOUND = new SeatsConfirmFailed("HOLD_NOT_FOUND");
  static final SagaInput CONFIRM_OTHER = new SeatsConfirmFailed("OTHER");
  static final SagaInput RELEASED = new SeatsReleased();
  static final SagaInput RELEASE_FAILED = new SeatsReleaseFailed("HOLD_ALREADY_CONFIRMED");
  static final SagaInput PAID = new PaymentSucceeded();
  static final SagaInput PAY_FAILED = new PaymentFailed("CARD_DECLINED");
  static final SagaInput REFUNDED = new PaymentRefunded();
  static final SagaInput REFUND_FAILED = new RefundFailed("REFUND_REJECTED");
  static final SagaInput CANCEL = new Cancel();
  static final SagaInput DEADLINE = new Deadline();

  static final List<SagaInput> INPUTS = List.of(HELD, HOLD_FAILED, SEATS_CONFIRMED, CONFIRM_EXPIRED, CONFIRM_NOT_FOUND, CONFIRM_OTHER,
      RELEASED, RELEASE_FAILED, PAID, PAY_FAILED, REFUNDED, REFUND_FAILED, CANCEL, DEADLINE);

  private SagaSamples() {}

  static String label(SagaInput in) {
    String code = switch (in) {
      case SeatsHoldFailed i -> i.code();
      case SeatsConfirmFailed i -> i.code();
      case SeatsReleaseFailed i -> i.code();
      case PaymentFailed i -> i.code();
      case RefundFailed i -> i.code();
      default -> null;
    };
    return in.getClass().getSimpleName() + (code == null ? "" : "(" + code + ")");
  }

  static Booking booking(BookingState state, Outcome outcome, String failureCode, int attempts, boolean attention) {
    Instant hold = state == BookingState.PENDING ? null : HOLD_EXPIRES;
    return new Booking(UUID.fromString("00000000-0000-0000-0000-000000000001"), "alice", UUID.fromString("00000000-0000-0000-0000-0000000000e1"),
        List.of("A:1:1", "A:1:2"), "test_ok", 5000, "USD", "alice@example.test", "trace", state, outcome, failureCode, hold, null, attempts,
        attention, false, CREATED, CREATED);
  }

  /** Booking dựng sẵn của một trạng thái trong bảng 112 cặp: REFUNDING đang chờ hoàn tiền vì EXPIRED, FAILED mang CARD_DECLINED. */
  static Booking base(BookingState state) {
    return switch (state) {
      case REFUNDING -> booking(state, Outcome.EXPIRED, null, 0, false);
      case FAILED -> booking(state, null, "CARD_DECLINED", 0, false);
      default -> booking(state, null, null, 0, false);
    };
  }

  /** Mọi trạng thái trước bước (kể cả ba outcome của REFUNDING, attempts 0/1/4/5, attention bật tắt) hợp lệ với ràng buộc của V1. */
  static List<Booking> everyPreState() {
    var out = new ArrayList<Booking>();
    for (int attempts : new int[] {0, 1, 4, MAX_ATTEMPTS}) {
      for (boolean attention : new boolean[] {false, true}) {
        out.add(booking(BookingState.PENDING, null, null, attempts, attention));
        out.add(booking(BookingState.PAYMENT_PENDING, null, null, attempts, attention));
        out.add(booking(BookingState.CONFIRMING, null, null, attempts, attention));
        out.add(booking(BookingState.REFUNDING, Outcome.EXPIRED, null, attempts, attention));
        out.add(booking(BookingState.REFUNDING, Outcome.CANCELLED, null, attempts, attention));
        out.add(booking(BookingState.REFUNDING, Outcome.FAILED, "PAYMENT_TIMEOUT", attempts, attention));
      }
    }
    for (int attempts : new int[] {0, 2}) {
      out.add(booking(BookingState.CONFIRMED, null, null, attempts, false));
      out.add(booking(BookingState.FAILED, null, "CARD_DECLINED", attempts, false));
      out.add(booking(BookingState.FAILED, null, "HOLD_TIMEOUT", attempts, false));
      out.add(booking(BookingState.EXPIRED, null, null, attempts, false));
      out.add(booking(BookingState.CANCELLED, null, null, attempts, false));
    }
    return List.copyOf(out);
  }

  /** Áp một bước vào ảnh chụp, như SQL của apply sẽ làm (bước bị bỏ qua không đổi gì). */
  static Booking applied(Booking b, Transition t) {
    if (t.ignored()) {
      return b;
    }
    return new Booking(b.id(), b.owner(), b.eventId(), b.seats(), b.paymentToken(), b.amountMinor(), b.currency(), b.contactEmail(),
        b.traceId(), t.state(), t.outcome(), t.failureCode(), t.holdExpiresAt(), null, t.attempts(), t.attention(), false, b.createdAt(), b.updatedAt());
  }
}
