package dev.ticketpool.inventory.app;

import dev.ticketpool.inventory.persistence.HoldRepository;
import dev.ticketpool.inventory.persistence.SeatRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Nhả hold đã hết hạn. Mỗi nhịp là MỘT transaction: khóa dòng hold (SKIP LOCKED, nên bỏ qua hold đang bị confirm
 * giữ), nhả ghế, bump updated_seq, đặt hold RELEASED và ghi fact vào outbox. Confirm khóa dòng hold trước,
 * nên confirm và sweeper loại trừ nhau: không bao giờ vừa SOLD vừa có sự kiện nhả.
 */
@Service
public class ExpirySweeper {

  public static final int BATCH = 50;

  private final SeatRepository seats;
  private final HoldRepository holds;
  private final SeatEventPublisher events;
  private final TransactionTemplate tx;

  public ExpirySweeper(SeatRepository seats, HoldRepository holds, SeatEventPublisher events,
      PlatformTransactionManager transactionManager) {
    this.seats = seats;
    this.holds = holds;
    this.events = events;
    this.tx = new TransactionTemplate(transactionManager);
  }

  /** Số hold đã xử lý trong nhịp này (tối đa BATCH). */
  public int sweepOnce() {
    Integer swept = tx.execute(status -> {
      List<Hold> expired = holds.lockExpiredActive(BATCH);
      for (Hold hold : expired) {
        List<String> freed = seats.release(hold.eventId(), hold.holdId());
        holds.setStatus(hold.holdId(), HoldStatus.RELEASED);
        if (!freed.isEmpty()) {
          events.seatsReleased(hold.eventId(), freed, seats.version(hold.eventId()), SeatEventPublisher.ReleaseReason.EXPIRED);
        }
      }
      return expired.size();
    });
    return swept == null ? 0 : swept;
  }
}
