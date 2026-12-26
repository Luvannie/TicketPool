package dev.ticketpool.booking.app;

import dev.ticketpool.booking.persistence.BookingRepository;
import dev.ticketpool.messaging.Text;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Job hạn: mọi trạng thái chờ có hạn (ADR 0008 mục 5). Mỗi nhịp lấy tối đa booking.deadline.batch id đến hạn (không khóa), rồi xử lý từng
 * dòng trong transaction RIÊNG của nó: khóa dòng, KIỂM LẠI sau khi khóa (một trả lời thắng cuộc đua đã đổi hạn hoặc đã đặt attention thì
 * bỏ qua) rồi chạy một bước Deadline của saga. Một dòng lỗi (E14) hoàn tác transaction của nó, ghi một dòng ERROR (tên lớp và thông báo
 * đã bỏ ký tự điều khiển, cắt 200 ký tự; không bao giờ cả ngoại lệ) và bị lùi hạn retry-delay trong transaction nhỏ riêng, nên không đứng
 * đầu mọi lô và không chặn dòng sau nó. Dòng hỏng vĩnh viễn lại ghi ERROR mỗi retry-delay (không trần).
 */
@Component
public class DeadlineService {

  private static final int ERROR_MESSAGE_MAX = 200;
  private static final Logger log = LoggerFactory.getLogger(DeadlineService.class);

  private final BookingRepository repo;
  private final SagaRunner runner;
  private final TransactionTemplate rowTx;
  private final int batch;
  private final Duration retryDelay;

  public DeadlineService(BookingRepository repo, SagaRunner runner, BookingProperties props, PlatformTransactionManager transactionManager) {
    this.repo = repo;
    this.runner = runner;
    this.rowTx = new TransactionTemplate(transactionManager);
    this.batch = props.deadline().batch();
    this.retryDelay = props.deadline().retryDelay();
  }

  public int batch() {
    return batch;
  }

  /**
   * Số dòng đã lấy trong nhịp này (tối đa batch) và đã rời khỏi tập đến hạn: xử lý xong hoặc bị lùi hạn. Một dòng vừa hỏng vừa không lùi hạn
   * được vẫn đến hạn nên KHÔNG tính: vòng lặp của scheduler dựa vào số này để biết còn dòng đến hạn, và nếu đếm nó thì một lô đầy toàn
   * dòng không ghi được (DB chỉ đọc) làm vòng lặp quay không nghỉ.
   */
  public int runOnce() {
    List<UUID> ids = repo.dueIds(batch);
    int stuck = 0;
    for (UUID id : ids) {
      try {
        rowTx.executeWithoutResult(status -> expire(id));
      } catch (RuntimeException e) {
        log.error("Deadline of booking {} failed, retrying after {}: {}: {}", id, retryDelay, e.getClass().getName(), safe(e));
        if (!postpone(id)) {
          stuck++;
        }
      }
    }
    return ids.size() - stuck;
  }

  private void expire(UUID id) {
    repo.lock(id).ifPresent(locked -> {
      Booking booking = locked.booking();
      if (booking.due() && !booking.attention()) {
        runner.run(locked, new SagaInput.Deadline());
      }
    });
  }

  private boolean postpone(UUID id) {
    try {
      rowTx.executeWithoutResult(status -> repo.postpone(id, retryDelay));
      return true;
    } catch (RuntimeException e) {
      log.error("Postponing the deadline of booking {} failed: {}: {}", id, e.getClass().getName(), safe(e));
      return false;
    }
  }

  /** Thông báo của ngoại lệ có thể mang chuỗi từ ngoài vào (câu SQL, giá trị cột): cắt trước, rồi đổi ký tự điều khiển và dấu ngắt dòng thành '?'. */
  private static String safe(RuntimeException e) {
    String message = Text.truncate(e.getMessage(), ERROR_MESSAGE_MAX);
    return message == null ? "" : message.replaceAll("[\\p{Cc}\\p{Zl}\\p{Zp}]", "?");
  }
}
