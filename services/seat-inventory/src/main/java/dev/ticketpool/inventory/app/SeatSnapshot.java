package dev.ticketpool.inventory.app;

import java.util.List;
import java.util.UUID;

public record SeatSnapshot(UUID eventId, long version, List<Section> sections) {
  public record Section(String code, List<Row> rows) {}

  /** seats: mỗi ký tự là một ghế theo số ghế tăng dần: A trống, H đang giữ, S đã bán. */
  public record Row(String label, String seats) {}
}
