package dev.ticketpool.inventory.app;

import java.util.List;
import java.util.UUID;

/**
 * Cổng phát sự kiện ghế (ADR 0006 mục 3.3). Phải được gọi trong transaction đang chạy:
 * bản cài đặt ghi vào outbox cùng transaction với thay đổi ghế.
 */
public interface SeatEventPublisher {

  enum ReleaseReason { RELEASED, EXPIRED }

  void seatsHeld(UUID eventId, List<String> seats, long version);

  void seatsSold(UUID eventId, List<String> seats, long version);

  void seatsReleased(UUID eventId, List<String> seats, long version, ReleaseReason reason);
}
