package dev.ticketpool.booking.app;

import static dev.ticketpool.booking.app.SagaSamples.INPUTS;
import static dev.ticketpool.booking.app.SagaSamples.TIMEOUTS;
import static dev.ticketpool.booking.app.SagaSamples.base;
import static dev.ticketpool.booking.app.SagaSamples.booking;
import static dev.ticketpool.booking.app.SagaSamples.label;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import dev.ticketpool.booking.persistence.BookingRepository;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

/**
 * SagaRunner sở hữu log của saga (Saga là hàm thuần). Transition.ignored không mang lý do, nên mức log phân loại theo
 * (trạng thái, kiểu đầu vào). Không DB: repository và outbox là mock vì một bước bị bỏ qua không chạm chúng.
 */
class SagaRunnerLoggingTest {

  private static final BookingProperties PROPS = new BookingProperties(2500, "USD", Duration.ofSeconds(30), Duration.ofSeconds(120),
      Duration.ofSeconds(30), Duration.ofSeconds(30), Duration.ofSeconds(30), SagaSamples.MAX_ATTEMPTS, 8,
      new BookingProperties.Deadline(Duration.ofSeconds(5), 50, Duration.ofSeconds(60), true));

  private final Logger runnerLog = (Logger) LoggerFactory.getLogger(SagaRunner.class);
  private final ListAppender<ILoggingEvent> logged = new ListAppender<>();
  private final BookingRepository repo = mock(BookingRepository.class);
  private final BookingOutbox outbox = mock(BookingOutbox.class);
  private final SagaRunner runner = new SagaRunner(repo, outbox, PROPS);

  @BeforeEach
  void attach() {
    logged.start();
    runnerLog.addAppender(logged);
  }

  @AfterEach
  void detach() {
    runnerLog.detachAppender(logged);
  }

  private static LockedBooking locked(Booking b) {
    return new LockedBooking() {
      @Override public UUID id() { return b.id(); }
      @Override public Booking booking() { return b; }
    };
  }

  @Test
  void everyIgnoredPairIsLoggedOnceTenOfThemAreWarningsAndThreeAreErrors() {
    Set<String> info = new TreeSet<>();
    Set<String> warn = new TreeSet<>();
    Set<String> error = new TreeSet<>();
    for (BookingState state : BookingState.values()) {
      Booking b = base(state);
      for (SagaInput input : INPUTS) {
        if (!Saga.step(b, input, TIMEOUTS).ignored()) {
          continue;
        }
        logged.list.clear();

        assertThat(runner.run(locked(b), input)).isEmpty();

        assertThat(logged.list).as("%s x %s", state, label(input)).hasSize(1);
        ILoggingEvent event = logged.list.get(0);
        assertThat(event.getFormattedMessage()).contains(b.id().toString()).contains(state.name()).contains(input.getClass().getSimpleName());
        assertThat(event.getLevel()).as("%s x %s", state, label(input)).isIn(Level.INFO, Level.WARN, Level.ERROR);
        (event.getLevel() == Level.WARN ? warn : event.getLevel() == Level.ERROR ? error : info).add(state + " x " + label(input));
      }
    }

    assertThat(info.size() + warn.size() + error.size()).as("every ignored pair of the 112 is logged: 94").isEqualTo(94);
    assertThat(error).as("a rejected refund after the booking ended: money may be stuck").containsExactlyInAnyOrder(
        "FAILED x RefundFailed(REFUND_REJECTED)",
        "EXPIRED x RefundFailed(REFUND_REJECTED)",
        "CANCELLED x RefundFailed(REFUND_REJECTED)");
    assertThat(warn).containsExactlyInAnyOrder(
        "PENDING x SeatsReleaseFailed(HOLD_ALREADY_CONFIRMED)",
        "PAYMENT_PENDING x SeatsReleaseFailed(HOLD_ALREADY_CONFIRMED)",
        "CONFIRMING x SeatsReleaseFailed(HOLD_ALREADY_CONFIRMED)",
        "REFUNDING x SeatsReleaseFailed(HOLD_ALREADY_CONFIRMED)",
        "CONFIRMED x SeatsReleaseFailed(HOLD_ALREADY_CONFIRMED)",
        "FAILED x SeatsReleaseFailed(HOLD_ALREADY_CONFIRMED)",
        "EXPIRED x SeatsReleaseFailed(HOLD_ALREADY_CONFIRMED)",
        "CANCELLED x SeatsReleaseFailed(HOLD_ALREADY_CONFIRMED)",
        "CONFIRMING x SeatsConfirmFailed(OTHER)",
        "CONFIRMING x PaymentFailed(CARD_DECLINED)");
    verifyNoInteractions(repo, outbox);
  }

  /** RefundFailed lúc booking đã kết thúc là hoàn tiền LATE_PAYMENT bị từ chối: Saga bỏ qua (không thử lại, không attention), nên dòng log là dấu hiệu duy nhất. Văn bản cố định, không giá trị nào của thông điệp. */
  @Test
  void aRefundRejectedAfterTheBookingEndedIsOneErrorWithFixedTextAndNothingFromTheMessage() {
    for (BookingState ended : List.of(BookingState.FAILED, BookingState.EXPIRED, BookingState.CANCELLED)) {
      logged.list.clear();
      Booking b = base(ended);

      assertThat(runner.run(locked(b), new SagaInput.RefundFailed("ZZMARKERZZ" + "x".repeat(5_000)))).isEmpty();

      assertThat(logged.list).as("%s", ended).singleElement().satisfies(event -> {
        assertThat(event.getLevel()).isEqualTo(Level.ERROR);
        assertThat(event.getFormattedMessage())
            .isEqualTo("Ignored RefundFailed in state " + ended + " for booking " + b.id() + ": a refund was rejected after the booking ended, the money may be stuck");
        assertThat(event.getThrowableProxy()).isNull();
      });
    }
    verifyNoInteractions(repo, outbox);
  }

  @Test
  void aRejectedRefundInAnyOtherStateIsNotAnErrorLine() {
    for (BookingState state : List.of(BookingState.PENDING, BookingState.PAYMENT_PENDING, BookingState.CONFIRMING, BookingState.CONFIRMED)) {
      logged.list.clear();

      runner.run(locked(base(state)), SagaSamples.REFUND_FAILED);

      assertThat(logged.list).as("%s", state).singleElement().satisfies(event -> assertThat(event.getLevel()).isEqualTo(Level.INFO));
    }
  }

  @Test
  void aCodeIsCutToOneHundredCharactersAndControlCharactersAreFlattenedAndTheInputIsNotPrintedWhole() {
    String nul = String.valueOf((char) 0);
    String nasty = "A\nB\r" + nul + "C" + "x".repeat(5_000);
    Booking b = base(BookingState.CONFIRMING);

    assertThat(runner.run(locked(b), new SagaInput.SeatsConfirmFailed(nasty))).isEmpty();

    assertThat(logged.list).singleElement().satisfies(event -> {
      String message = event.getFormattedMessage();
      assertThat(event.getLevel()).isEqualTo(Level.WARN);
      assertThat(message).contains("A?B??C").doesNotContain("\n").doesNotContain("\r").doesNotContain(nul);
      assertThat(message).contains("x".repeat(94)).doesNotContain("x".repeat(95));
      assertThat(message.length()).isLessThan(400);
      assertThat(message).as("the record's toString must not be printed").doesNotContain("code=").doesNotContain("SeatsConfirmFailed[");
    });
  }

  @Test
  void aCodeCutThroughASurrogatePairKeepsNeitherHalf() {
    String emoji = Character.toString(0x1F600);
    String code = "a".repeat(99) + emoji + "zz";
    Booking b = base(BookingState.CONFIRMING);

    runner.run(locked(b), new SagaInput.SeatsConfirmFailed(code));

    assertThat(logged.list).singleElement().satisfies(event ->
        assertThat(event.getFormattedMessage()).contains("a".repeat(99)).doesNotContain(emoji.substring(0, 1)).doesNotContain("zz"));
  }

  @Test
  void aStepThatMovesTheBookingLogsNothing() {
    Booking b = base(BookingState.PENDING);
    var outcome = Saga.step(b, SagaSamples.HELD, TIMEOUTS);
    when(repo.apply(any(), any())).thenReturn(SagaSamples.applied(b, outcome));

    assertThat(runner.run(locked(b), SagaSamples.HELD)).isPresent();

    assertThat(logged.list).isEmpty();
  }

  @Test
  void aStepThatRaisesAttentionLogsOneErrorWithIdsAndStateAndSendsNoCommand() {
    Booking b = booking(BookingState.CONFIRMING, null, null, SagaSamples.MAX_ATTEMPTS, false);
    var outcome = Saga.step(b, SagaSamples.DEADLINE, TIMEOUTS);
    assertThat(outcome.attention()).isTrue();
    when(repo.apply(any(), any())).thenReturn(SagaSamples.applied(b, outcome));

    assertThat(runner.run(locked(b), SagaSamples.DEADLINE)).isPresent();

    assertThat(logged.list).singleElement().satisfies(event -> {
      assertThat(event.getLevel()).isEqualTo(Level.ERROR);
      assertThat(event.getFormattedMessage()).contains(b.id().toString()).contains("CONFIRMING").contains("Deadline");
    });
    verifyNoInteractions(outbox);
  }
}
