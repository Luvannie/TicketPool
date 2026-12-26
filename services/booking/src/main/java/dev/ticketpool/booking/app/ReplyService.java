package dev.ticketpool.booking.app;

import dev.ticketpool.booking.persistence.BookingRepository;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Khóa dòng booking rồi chạy MỘT bước saga trong transaction của người gọi (ReplyHandler: cùng transaction với dòng inbox).
 * Trả lời cho một booking không có dòng (trả lời cũ còn trong topic từ các script verify, hoặc dòng đã xóa) KHÔNG phải lỗi:
 * ném ở đây sẽ làm mỗi trả lời cũ bị thử ba lần rồi vào DLT mỗi lần một group mới đọc topic từ đầu (E3). Log chỉ có id và kiểu.
 */
@Component
public class ReplyService {

  private static final Logger log = LoggerFactory.getLogger(ReplyService.class);

  private final BookingRepository repo;
  private final SagaRunner runner;

  public ReplyService(BookingRepository repo, SagaRunner runner) {
    this.repo = repo;
    this.runner = runner;
  }

  @Transactional(propagation = Propagation.MANDATORY)
  public void apply(UUID bookingId, SagaInput input) {
    Optional<LockedBooking> locked = repo.lock(bookingId);
    if (locked.isEmpty()) {
      log.info("Reply {} for unknown booking {} consumed", input.getClass().getSimpleName(), bookingId);
      return;
    }
    runner.run(locked.get(), input);
  }
}
