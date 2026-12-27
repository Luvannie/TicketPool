package dev.ticketpool.booking.app;

import static dev.ticketpool.booking.app.SagaSamples.*;
import static org.assertj.core.api.Assertions.assertThat;

import dev.ticketpool.booking.app.Command.RefundPayment;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Các tính chất đúng với mọi bước, kiểm trên hai nguồn: mọi trạng thái trước bước hợp lệ nhân mười bốn đầu vào (đầy đủ), và
 * một lượt đi ngẫu nhiên seed cố định, 10.000 bước, mỗi lần chạm trạng thái cuối thì bắt đầu lại từ Saga.create().
 */
class SagaInvariantsTest {

  private record Step(Booking before, SagaInput input, Transition result) {}

  private static final List<Step> EXHAUSTIVE = everyPreState().stream()
      .flatMap(before -> INPUTS.stream().map(input -> new Step(before, input, Saga.step(before, input, TIMEOUTS)))).toList();

  private static final List<Step> WALK = walk();

  private static Booking fresh() {
    return applied(base(BookingState.PENDING), Saga.create());
  }

  private static List<Step> walk() {
    var random = new Random(20261227L);
    var steps = new ArrayList<Step>();
    var booking = fresh();
    for (int i = 0; i < 10_000; i++) {
      SagaInput input = random.nextInt(100) < 30 ? DEADLINE : INPUTS.get(random.nextInt(INPUTS.size()));
      var result = Saga.step(booking, input, TIMEOUTS);
      steps.add(new Step(booking, input, result));
      booking = applied(booking, result);
      if (booking.state().isTerminal()) {
        booking = fresh();
      }
    }
    return List.copyOf(steps);
  }

  private static Stream<Step> everyStep() {
    return Stream.concat(EXHAUSTIVE.stream(), WALK.stream());
  }

  private static Stream<Step> everyChange() {
    return everyStep().filter(s -> !s.result().ignored());
  }

  @Test
  void aTerminalStateIsNeverLeft() {
    var terminal = EXHAUSTIVE.stream().filter(s -> s.before().state().isTerminal()).toList();
    assertThat(terminal).as("terminal pre-states x 14 inputs").hasSize(10 * 14);

    for (Step s : terminal) {
      var name = s.before().state() + " x " + label(s.input());
      if (s.result().ignored()) {
        continue;
      }
      assertThat(s.input()).as(name).isInstanceOf(SagaInput.PaymentSucceeded.class);
      assertThat(s.before().state()).as(name + ": a confirmed booking is never refunded").isNotEqualTo(BookingState.CONFIRMED);
      assertThat(s.result().state()).as(name).isEqualTo(s.before().state());
      assertThat(s.result().commands()).as(name).containsExactly(new RefundPayment("LATE_PAYMENT"));
      assertThat(s.result().event()).as(name).isEmpty();
      assertThat(s.result().attention()).as(name).isFalse();
      assertThat(s.result().deadline()).as(name).isEqualTo(DeadlineRule.NONE);
      assertThat(s.result().attempts()).as(name + ": attempts are kept").isEqualTo(s.before().attempts());
      assertThat(s.result().failureCode()).as(name + ": failure code is kept").isEqualTo(s.before().failureCode());
    }
    assertThat(terminal.stream().filter(s -> !s.result().ignored()).count()).as("late payments: FAILED x4, EXPIRED x2, CANCELLED x2").isEqualTo(8L);
  }

  @Test
  void anEventIsEmittedExactlyWhenATerminalStateIsEntered() {
    everyChange().forEach(s -> {
      boolean entered = !s.before().state().isTerminal() && s.result().state().isTerminal();
      assertThat(s.result().event().isPresent())
          .as("%s x %s -> %s", s.before().state(), label(s.input()), s.result().state()).isEqualTo(entered);
    });
  }

  @Test
  void anEventDescribesTheTerminalStateThatWasEntered() {
    everyChange().filter(s -> s.result().event().isPresent()).forEach(s -> {
      var name = s.before().state() + " x " + label(s.input());
      switch (s.result().state()) {
        case CONFIRMED -> assertThat(s.result().event()).as(name).contains(new BookingEvent.Confirmed());
        case EXPIRED -> assertThat(s.result().event()).as(name).contains(new BookingEvent.Expired());
        case CANCELLED -> assertThat(s.result().event()).as(name).contains(new BookingEvent.Cancelled());
        case FAILED -> assertThat(s.result().event()).as(name).contains(new BookingEvent.Failed(s.result().failureCode()));
        default -> throw new AssertionError(name + " emitted an event on a non-terminal state " + s.result().state());
      }
    });
  }

  @Test
  void attemptsNeverExceedTheCap() {
    everyChange().forEach(s -> {
      var name = s.before().state() + " attempts=" + s.before().attempts() + " x " + label(s.input());
      assertThat(s.result().attempts()).as(name).isBetween(0, MAX_ATTEMPTS);
      if (s.result().state() != s.before().state()) {
        assertThat(s.result().attempts()).as(name + ": a state change starts counting again").isZero();
      } else if (s.result().attempts() != s.before().attempts()) {
        assertThat(s.result().attempts()).as(name + ": only a resend counts").isEqualTo(s.before().attempts() + 1);
        assertThat(s.result().commands()).as(name + ": a counted attempt is a resend").hasSize(1);
      }
    });
  }

  @Test
  void everyTransitionClearsAttention() {
    var capInputs = Set.of(DEADLINE, REFUND_FAILED);
    everyChange().forEach(s -> {
      var name = s.before().state() + " attention=" + s.before().attention() + " x " + label(s.input());
      if (s.result().attention()) {
        assertThat(s.result().state()).as(name + ": only the retry cap sets attention").isEqualTo(s.before().state());
        assertThat(EnumSet.of(BookingState.CONFIRMING, BookingState.REFUNDING)).as(name).contains(s.result().state());
        assertThat(capInputs).as(name).contains(s.input());
        assertThat(s.result().attempts()).as(name).isEqualTo(MAX_ATTEMPTS);
        assertThat(s.result().commands()).as(name).isEmpty();
        assertThat(s.result().deadline()).as(name).isEqualTo(DeadlineRule.NONE);
      }
      if (s.before().attention() && s.result().state() != s.before().state()) {
        assertThat(s.result().attention()).as(name + ": a late reply that moves the booking clears attention").isFalse();
      }
    });
  }

  @Test
  void refundReasonFollowsTheOutcome() {
    var reasonOf = Map.of(Outcome.EXPIRED, "EXPIRED_HOLD", Outcome.CANCELLED, "CANCELLED", Outcome.FAILED, "PAYMENT_TIMEOUT");
    int refunds = 0;
    for (Step s : everyChange().toList()) {
      var name = s.before().state() + " x " + label(s.input());
      var reasons = s.result().commands().stream().filter(RefundPayment.class::isInstance).map(c -> ((RefundPayment) c).reason()).toList();
      if (s.result().state() == BookingState.REFUNDING && s.result().attention()) {
        assertThat(reasons).as(name + ": at the retry cap nothing is sent").isEmpty();
      } else if (s.result().state() == BookingState.REFUNDING) {
        assertThat(reasons).as(name + ": a refunding booking asks for exactly the refund of its outcome").containsExactly(reasonOf.get(s.result().outcome()));
      } else if (s.result().state().isTerminal() && !reasons.isEmpty()) {
        assertThat(reasons).as(name + ": a terminal booking only refunds a late payment").containsExactly("LATE_PAYMENT");
      } else {
        assertThat(reasons).as(name + ": no refund outside REFUNDING and late payments").isEmpty();
      }
      refunds += reasons.size();
    }
    assertThat(refunds).as("the sources exercised refunds").isPositive();
  }

  @Test
  void anIgnoredStepChangesNothing() {
    var ignored = everyStep().filter(s -> s.result().ignored()).toList();
    for (Step s : ignored) {
      var name = "%s attempts=%d attention=%s x %s".formatted(s.before().state(), s.before().attempts(), s.before().attention(), label(s.input()));
      var before = s.before();
      var result = s.result();
      assertThat(result.state()).as(name).isEqualTo(before.state());
      assertThat(result.outcome()).as(name).isEqualTo(before.outcome());
      assertThat(result.failureCode()).as(name).isEqualTo(before.failureCode());
      assertThat(result.attempts()).as(name).isEqualTo(before.attempts());
      assertThat(result.attention()).as(name).isEqualTo(before.attention());
      assertThat(result.holdExpiresAt()).as(name).isEqualTo(before.holdExpiresAt());
      assertThat(result.deadline()).as(name).isEqualTo(DeadlineRule.UNCHANGED);
      assertThat(result.commands()).as(name).isEmpty();
      assertThat(result.event()).as(name).isEmpty();
    }
    assertThat(ignored.stream().anyMatch(s -> s.before().attempts() > 0)).as("ignored steps seen with attempts > 0").isTrue();
    assertThat(ignored.stream().anyMatch(s -> s.before().attention())).as("ignored steps seen with attention").isTrue();
    assertThat(ignored.stream().anyMatch(s -> s.before().outcome() != null)).as("ignored steps seen while REFUNDING").isTrue();
    assertThat(ignored.stream().anyMatch(s -> s.before().failureCode() != null)).as("ignored steps seen with a failure code").isTrue();
    assertThat(ignored.stream().anyMatch(s -> s.before().holdExpiresAt() != null)).as("ignored steps seen with a hold").isTrue();
  }

  @Test
  void aSecondSagaStepWithTheSameInputGivesTheSameTransition() {
    everyStep().forEach(s -> assertThat(Saga.step(s.before(), s.input(), TIMEOUTS))
        .as("%s x %s", s.before().state(), label(s.input())).isEqualTo(s.result()));
  }

  @Test
  void aNewBookingStartsPendingAndAsksSeatInventoryForTheHold() {
    var created = Saga.create();
    assertThat(created.ignored()).isFalse();
    assertThat(created.state()).isEqualTo(BookingState.PENDING);
    assertThat(created.deadline()).isEqualTo(DeadlineRule.HOLD_REPLY);
    assertThat(created.commands()).containsExactly(new Command.HoldSeats());
    assertThat(created.event()).isEmpty();
    assertThat(created.attempts()).isZero();
    assertThat(created.attention()).isFalse();
  }

  @Test
  void theWalkVisitsWhatTheInvariantsNeed() {
    var visited = EnumSet.noneOf(BookingState.class);
    var refundOutcomes = EnumSet.noneOf(Outcome.class);
    boolean capInConfirming = false;
    boolean capInRefunding = false;
    boolean leftAttention = false;
    for (Step s : WALK) {
      visited.add(s.before().state());
      if (!s.result().ignored()) {
        visited.add(s.result().state());
      }
      if (s.before().state() == BookingState.REFUNDING) {
        refundOutcomes.add(s.before().outcome());
      }
      capInConfirming |= s.result().attention() && s.result().state() == BookingState.CONFIRMING;
      capInRefunding |= s.result().attention() && s.result().state() == BookingState.REFUNDING;
      leftAttention |= s.before().attention() && !s.result().ignored() && !s.result().attention();
    }
    assertThat(visited).as("states the walk was in or entered").containsExactlyInAnyOrder(BookingState.values());
    assertThat(refundOutcomes).containsExactlyInAnyOrder(Outcome.values());
    assertThat(capInConfirming).as("the walk reached the retry cap while CONFIRMING").isTrue();
    assertThat(capInRefunding).as("the walk reached the retry cap while REFUNDING").isTrue();
    assertThat(leftAttention).as("the walk saw a booking leave attention").isTrue();
    assertThat(WALK).hasSize(10_000);
  }
}
