package dev.ticketpool.booking.app;

import static dev.ticketpool.booking.app.BookingState.CANCELLED;
import static dev.ticketpool.booking.app.BookingState.CONFIRMED;
import static dev.ticketpool.booking.app.BookingState.CONFIRMING;
import static dev.ticketpool.booking.app.BookingState.EXPIRED;
import static dev.ticketpool.booking.app.BookingState.FAILED;
import static dev.ticketpool.booking.app.BookingState.PAYMENT_PENDING;
import static dev.ticketpool.booking.app.BookingState.PENDING;
import static dev.ticketpool.booking.app.BookingState.REFUNDING;
import static dev.ticketpool.booking.app.SagaSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import dev.ticketpool.booking.app.Command.ChargePayment;
import dev.ticketpool.booking.app.Command.ConfirmSeats;
import dev.ticketpool.booking.app.Command.RefundPayment;
import dev.ticketpool.booking.app.Command.ReleaseSeats;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Bảng của ADR 0008 mục 5 viết lại bằng tay thành dữ liệu: 18 cặp có kết quả, 94 cặp bị bỏ qua, mỗi bên liệt kê riêng để
 * "bị bỏ qua" không chỉ là phần bù của bảng. Kết quả mong đợi dựng bằng Transition thô, không dùng Transition.ignored hay hàm phụ của Saga;
 * SagaInvariantsTest.anIgnoredStepChangesNothing kiểm lại với attempts, attention, outcome và hold khác không.
 */
class SagaTableTest {

  private static final Instant H = HOLD_EXPIRES;

  /** Một hàng của bảng: booking trước bước, đầu vào, và Transition đầy đủ mong đợi. */
  record Row(String name, Booking before, SagaInput input, Transition expected) {
    @Override public String toString() { return name; }
  }

  private static final class Exp {
    private final BookingState state;
    private Outcome outcome;
    private String code;
    private int attempts;
    private boolean attention;
    private DeadlineRule deadline = DeadlineRule.NONE;
    private Instant hold = H;
    private List<Command> commands = List.of();
    private BookingEvent event;

    private Exp(BookingState state) { this.state = state; }

    static Exp to(BookingState state) { return new Exp(state); }
    Exp outcome(Outcome v) { outcome = v; return this; }
    Exp code(String v) { code = v; return this; }
    Exp attempts(int v) { attempts = v; return this; }
    Exp attention() { attention = true; return this; }
    Exp deadline(DeadlineRule v) { deadline = v; return this; }
    Exp hold(Instant v) { hold = v; return this; }
    Exp sends(Command... v) { commands = List.of(v); return this; }
    Exp emits(BookingEvent v) { event = v; return this; }

    Transition build() {
      return new Transition(false, state, outcome, code, attempts, attention, deadline, hold, commands, Optional.ofNullable(event));
    }
  }

  private static Row row(Booking before, SagaInput input, Exp expected) {
    String attempts = before.attempts() == 0 ? "" : " attempts=" + before.attempts();
    String outcome = before.outcome() == null ? "" : "(" + before.outcome() + ")";
    return new Row(before.state() + outcome + attempts + " x " + label(input), before, input, expected.build());
  }

  private static Row row(BookingState from, SagaInput input, Exp expected) {
    return row(base(from), input, expected);
  }

  /** 18 cặp có kết quả; attempts = 0, REFUNDING chờ hoàn tiền vì EXPIRED. */
  static final List<Row> TABLE = List.of(
      row(PENDING, HELD, Exp.to(PAYMENT_PENDING).deadline(DeadlineRule.PAYMENT_WINDOW).hold(HELD_UNTIL).sends(new ChargePayment())),
      row(PENDING, HOLD_FAILED, Exp.to(FAILED).code("SEAT_ALREADY_HELD").hold(null).emits(new BookingEvent.Failed("SEAT_ALREADY_HELD"))),
      row(PENDING, DEADLINE, Exp.to(FAILED).code("HOLD_TIMEOUT").hold(null).sends(new ReleaseSeats()).emits(new BookingEvent.Failed("HOLD_TIMEOUT"))),
      row(PENDING, CANCEL, Exp.to(CANCELLED).hold(null).sends(new ReleaseSeats()).emits(new BookingEvent.Cancelled())),

      row(PAYMENT_PENDING, PAID, Exp.to(CONFIRMING).deadline(DeadlineRule.CONFIRM_REPLY).sends(new ConfirmSeats())),
      row(PAYMENT_PENDING, PAY_FAILED, Exp.to(FAILED).code("CARD_DECLINED").sends(new ReleaseSeats()).emits(new BookingEvent.Failed("CARD_DECLINED"))),
      row(PAYMENT_PENDING, DEADLINE, Exp.to(REFUNDING).outcome(Outcome.FAILED).code("PAYMENT_TIMEOUT").deadline(DeadlineRule.REFUND_REPLY)
          .sends(new ReleaseSeats(), new RefundPayment("PAYMENT_TIMEOUT"))),
      row(PAYMENT_PENDING, CANCEL, Exp.to(REFUNDING).outcome(Outcome.CANCELLED).deadline(DeadlineRule.REFUND_REPLY)
          .sends(new ReleaseSeats(), new RefundPayment("CANCELLED"))),

      row(CONFIRMING, SEATS_CONFIRMED, Exp.to(CONFIRMED).emits(new BookingEvent.Confirmed())),
      row(CONFIRMING, CONFIRM_EXPIRED, Exp.to(REFUNDING).outcome(Outcome.EXPIRED).deadline(DeadlineRule.REFUND_REPLY)
          .sends(new RefundPayment("EXPIRED_HOLD"))),
      row(CONFIRMING, CONFIRM_NOT_FOUND, Exp.to(REFUNDING).outcome(Outcome.EXPIRED).deadline(DeadlineRule.REFUND_REPLY)
          .sends(new RefundPayment("EXPIRED_HOLD"))),
      row(CONFIRMING, DEADLINE, Exp.to(CONFIRMING).attempts(1).deadline(DeadlineRule.CONFIRM_REPLY).sends(new ConfirmSeats())),

      row(REFUNDING, REFUNDED, Exp.to(EXPIRED).emits(new BookingEvent.Expired())),
      row(REFUNDING, REFUND_FAILED, Exp.to(REFUNDING).outcome(Outcome.EXPIRED).attempts(1).deadline(DeadlineRule.REFUND_REPLY)
          .sends(new RefundPayment("EXPIRED_HOLD"))),
      row(REFUNDING, DEADLINE, Exp.to(REFUNDING).outcome(Outcome.EXPIRED).attempts(1).deadline(DeadlineRule.REFUND_REPLY)
          .sends(new RefundPayment("EXPIRED_HOLD"))),

      row(FAILED, PAID, Exp.to(FAILED).code("CARD_DECLINED").sends(new RefundPayment("LATE_PAYMENT"))),
      row(EXPIRED, PAID, Exp.to(EXPIRED).sends(new RefundPayment("LATE_PAYMENT"))),
      row(CANCELLED, PAID, Exp.to(CANCELLED).sends(new RefundPayment("LATE_PAYMENT"))));

  /** 94 cặp bị bỏ qua, liệt kê theo trạng thái. */
  static final Map<BookingState, List<SagaInput>> IGNORED = Map.of(
      PENDING, List.of(SEATS_CONFIRMED, CONFIRM_EXPIRED, CONFIRM_NOT_FOUND, CONFIRM_OTHER, RELEASED, RELEASE_FAILED, PAID, PAY_FAILED, REFUNDED, REFUND_FAILED),
      PAYMENT_PENDING, List.of(HELD, HOLD_FAILED, SEATS_CONFIRMED, CONFIRM_EXPIRED, CONFIRM_NOT_FOUND, CONFIRM_OTHER, RELEASED, RELEASE_FAILED, REFUNDED, REFUND_FAILED),
      CONFIRMING, List.of(HELD, HOLD_FAILED, CONFIRM_OTHER, RELEASED, RELEASE_FAILED, PAID, PAY_FAILED, REFUNDED, REFUND_FAILED, CANCEL),
      REFUNDING, List.of(HELD, HOLD_FAILED, SEATS_CONFIRMED, CONFIRM_EXPIRED, CONFIRM_NOT_FOUND, CONFIRM_OTHER, RELEASED, RELEASE_FAILED, PAID, PAY_FAILED, CANCEL),
      CONFIRMED, INPUTS,
      FAILED, withoutLatePayment(),
      EXPIRED, withoutLatePayment(),
      CANCELLED, withoutLatePayment());

  private static List<SagaInput> withoutLatePayment() {
    return INPUTS.stream().filter(i -> i != PAID).toList();
  }

  /** Cùng cặp, khác attempts hoặc outcome: trần gửi lại và ba đích của REFUNDING. */
  static final List<Row> VARIANTS = variants();

  private static List<Row> variants() {
    var rows = new ArrayList<Row>();
    rows.add(row(booking(CONFIRMING, null, null, 4, false), DEADLINE,
        Exp.to(CONFIRMING).attempts(5).deadline(DeadlineRule.CONFIRM_REPLY).sends(new ConfirmSeats())));
    rows.add(row(booking(CONFIRMING, null, null, 5, false), DEADLINE, Exp.to(CONFIRMING).attempts(5).attention()));
    rows.add(row(booking(CONFIRMING, null, null, 5, true), DEADLINE, Exp.to(CONFIRMING).attempts(5).attention()));

    // outcome, failure code của booking, reason của RefundPayment, trạng thái cuối, sự kiện cuối
    record Refunding(Outcome outcome, String code, String reason, BookingState done, BookingEvent event) {}
    var targets = List.of(
        new Refunding(Outcome.EXPIRED, null, "EXPIRED_HOLD", EXPIRED, new BookingEvent.Expired()),
        new Refunding(Outcome.CANCELLED, null, "CANCELLED", CANCELLED, new BookingEvent.Cancelled()),
        new Refunding(Outcome.FAILED, "PAYMENT_TIMEOUT", "PAYMENT_TIMEOUT", FAILED, new BookingEvent.Failed("PAYMENT_TIMEOUT")));
    for (var t : targets) {
      rows.add(row(booking(REFUNDING, t.outcome(), t.code(), 0, false), REFUNDED, Exp.to(t.done()).code(t.code()).emits(t.event())));
      for (SagaInput retried : List.of(REFUND_FAILED, DEADLINE)) {
        for (int attempts : new int[] {0, 4}) {
          rows.add(row(booking(REFUNDING, t.outcome(), t.code(), attempts, false), retried,
              Exp.to(REFUNDING).outcome(t.outcome()).code(t.code()).attempts(attempts + 1).deadline(DeadlineRule.REFUND_REPLY)
                  .sends(new RefundPayment(t.reason()))));
        }
        rows.add(row(booking(REFUNDING, t.outcome(), t.code(), 5, false), retried,
            Exp.to(REFUNDING).outcome(t.outcome()).code(t.code()).attempts(5).attention()));
      }
    }
    return List.copyOf(rows);
  }

  private record Pair(BookingState state, SagaInput input) {}

  private static Set<Pair> pairsOf(List<Row> rows) {
    return rows.stream().map(r -> new Pair(r.before().state(), r.input())).collect(Collectors.toSet());
  }

  static Stream<Row> everyPair() {
    var ignored = Arrays.stream(BookingState.values()).flatMap(state -> IGNORED.get(state).stream().map(input -> {
      var before = base(state);
      var unchanged = new Transition(true, before.state(), before.outcome(), before.failureCode(), before.attempts(), before.attention(),
          DeadlineRule.UNCHANGED, before.holdExpiresAt(), List.of(), Optional.empty());
      return new Row(state + " x " + label(input), before, input, unchanged);
    }));
    return Stream.concat(TABLE.stream(), ignored);
  }

  static Stream<Row> variantRows() {
    return VARIANTS.stream();
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("everyPair")
  void everyPairHasExactlyTheExpectedResult(Row row) {
    Transition actual = Saga.step(row.before(), row.input(), TIMEOUTS);

    assertThat(actual).as("%s", row.name()).isEqualTo(row.expected());
    if (row.expected().ignored()) {
      assertThat(actual.commands()).as("%s", row.name()).isEmpty();
      assertThat(actual.event()).as("%s", row.name()).isEmpty();
      assertThat(actual.state()).as("%s", row.name()).isEqualTo(row.before().state());
      assertThat(actual.outcome()).as("%s", row.name()).isEqualTo(row.before().outcome());
      assertThat(actual.attempts()).as("%s", row.name()).isEqualTo(row.before().attempts());
    }
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("variantRows")
  void theRetryCapAndTheThreeRefundOutcomesBehaveAsTheTableSays(Row row) {
    assertThat(Saga.step(row.before(), row.input(), TIMEOUTS)).as("%s", row.name()).isEqualTo(row.expected());
  }

  @Test
  void theTableCoversEveryPairExactlyOnce() {
    var sampleClasses = INPUTS.stream().map(Object::getClass).collect(Collectors.toSet());
    var permitted = new HashSet<>(Arrays.asList(SagaInput.class.getPermittedSubclasses()));
    assertThat(sampleClasses).as("every SagaInput type has a sample, and every sample is a SagaInput type").isEqualTo(permitted);
    assertThat(INPUTS).as("the sample inputs").doesNotHaveDuplicates().hasSize(14);

    var active = pairsOf(TABLE);
    assertThat(TABLE).as("table rows").hasSize(18);
    assertThat(active).as("a pair has at most one row").hasSize(18);

    var ignored = IGNORED.entrySet().stream()
        .flatMap(e -> e.getValue().stream().map(input -> new Pair(e.getKey(), input))).toList();
    assertThat(IGNORED.keySet()).containsExactlyInAnyOrder(PENDING, PAYMENT_PENDING, CONFIRMING, REFUNDING, CONFIRMED, FAILED, EXPIRED, CANCELLED);
    assertThat(ignored).as("ignored pairs").hasSize(94).doesNotHaveDuplicates();
    assertThat(ignored).as("a pair is either in the table or ignored").doesNotContainAnyElementsOf(active);

    var every = new HashSet<Pair>();
    for (BookingState state : BookingState.values()) {
      INPUTS.forEach(input -> every.add(new Pair(state, input)));
    }
    var union = new HashSet<>(active);
    union.addAll(ignored);
    assertThat(every).hasSize(112);
    assertThat(union).as("table and ignored list together").isEqualTo(every);

    assertThat(pairsOf(VARIANTS)).as("variants only vary pairs the table has").isSubsetOf(active);
  }
}
