package dev.ticketpool.booking.app;

import dev.ticketpool.booking.persistence.BookingRepository;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Chỗ DUY NHẤT gọi Saga.step, BookingRepository.apply và BookingOutbox: một bước = dòng mới + lệnh theo thứ tự + sự kiện, trong
 * transaction của người gọi (MANDATORY). Saga là hàm thuần nên log của nó nằm ở đây: cặp bị bỏ qua ghi INFO (ADR 0008), trừ ba
 * dấu hiệu bất thường (E8) ghi WARN và RefundFailed lúc booking đã FAILED, EXPIRED hoặc CANCELLED ghi ERROR (hoàn tiền LATE_PAYMENT bị từ chối: tiền có thể kẹt);
 * bước chạm trần ghi ERROR (E6). Log chỉ có id, trạng thái, kiểu đầu vào và mã cắt còn 100
 * ký tự, không bao giờ in cả đầu vào (payload). Mỗi LockedBooking chỉ chạy MỘT bước: ảnh chụp của nó không theo kịp bước trước.
 */
@Component
public class SagaRunner {

  private static final int LOGGED_CODE_MAX = 100;
  /** RefundFailed ở các trạng thái này là hoàn tiền LATE_PAYMENT bị từ chối: Saga bỏ qua nó (không thử lại, không attention), nên chỉ log mới báo được tiền có thể kẹt. */
  private static final Set<BookingState> ENDED_WITHOUT_REFUND = EnumSet.of(BookingState.FAILED, BookingState.EXPIRED, BookingState.CANCELLED);
  private static final Logger log = LoggerFactory.getLogger(SagaRunner.class);

  private final BookingRepository repo;
  private final BookingOutbox outbox;
  private final SagaTimeouts timeouts;

  public SagaRunner(BookingRepository repo, BookingOutbox outbox, BookingProperties props) {
    this.repo = repo;
    this.outbox = outbox;
    this.timeouts = new SagaTimeouts(props.maxAttempts());
  }

  /** Bước tạo: dòng đã được insert ở trạng thái và hạn của Saga.create(); ở đây chỉ gửi lệnh của nó (HoldSeats). */
  @Transactional(propagation = Propagation.MANDATORY)
  public void start(LockedBooking booking) {
    for (Command command : Saga.create().commands()) {
      outbox.send(booking, command);
    }
  }

  /** Dòng mới sau bước, hoặc rỗng nếu cặp (trạng thái, đầu vào) bị bỏ qua (không ghi gì). */
  @Transactional(propagation = Propagation.MANDATORY)
  public Optional<Booking> run(LockedBooking locked, SagaInput input) {
    Booking before = locked.booking();
    Transition t = Saga.step(before, input, timeouts);
    if (t.ignored()) {
      logIgnored(before, input);
      return Optional.empty();
    }
    Booking after = repo.apply(locked, t);
    for (Command command : t.commands()) {
      outbox.send(locked, command);
    }
    t.event().ifPresent(event -> outbox.emit(locked, event));
    if (t.attention()) {
      log.error("Booking {} needs attention: {} in state {} reached {} attempts", before.id(), input.getClass().getSimpleName(),
          before.state(), t.attempts());
    }
    return Optional.of(after);
  }

  private static void logIgnored(Booking b, SagaInput input) {
    if (input instanceof SagaInput.RefundFailed && ENDED_WITHOUT_REFUND.contains(b.state())) {
      log.error("Ignored RefundFailed in state {} for booking {}: a refund was rejected after the booking ended, the money may be stuck", b.state(), b.id());
      return;
    }
    String what = describe(input);
    if (isAnomaly(b.state(), input)) {
      log.warn("Ignored {} in state {} for booking {}", what, b.state(), b.id());
    } else {
      log.info("Ignored {} in state {} for booking {}", what, b.state(), b.id());
    }
  }

  /** SeatsReleaseFailed không bao giờ đổi trạng thái; SeatsConfirmFailed bị bỏ qua trong CONFIRMING là mã lạ; PaymentFailed trong CONFIRMING không thể có. */
  private static boolean isAnomaly(BookingState state, SagaInput input) {
    return input instanceof SagaInput.SeatsReleaseFailed
        || (state == BookingState.CONFIRMING && (input instanceof SagaInput.SeatsConfirmFailed || input instanceof SagaInput.PaymentFailed));
  }

  /** Kiểu đầu vào, kèm mã nếu có. Mã của thông điệp ngoài: cắt trước, rồi đổi ký tự điều khiển và dấu ngắt dòng Unicode thành '?' để không làm giả dòng log. */
  private static String describe(SagaInput input) {
    String type = input.getClass().getSimpleName();
    String code = switch (input) {
      case SagaInput.SeatsHoldFailed i -> i.code();
      case SagaInput.SeatsConfirmFailed i -> i.code();
      case SagaInput.SeatsReleaseFailed i -> i.code();
      case SagaInput.PaymentFailed i -> i.code();
      case SagaInput.RefundFailed i -> i.code();
      default -> null;
    };
    return code == null ? type : type + "(" + LogText.oneLine(code, LOGGED_CODE_MAX) + ")";
  }
}
