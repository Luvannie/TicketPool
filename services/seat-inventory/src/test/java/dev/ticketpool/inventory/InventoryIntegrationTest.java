package dev.ticketpool.inventory;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest(properties = {"spring.datasource.hikari.maximum-pool-size=40", "inventory.sweeper.enabled=false"})
@Import({TestcontainersConfig.class, FakeCatalogConfig.class})
abstract class InventoryIntegrationTest {

  @Autowired protected JdbcTemplate jdbc;

  @BeforeEach
  void cleanDatabase() {
    jdbc.execute("truncate table seat, hold, outbox, processed_messages");
  }

  /** Khu A: hàng 1, 2 mỗi hàng 10 ghế; khu B: hàng 1 có 8 ghế. Tổng 28 ghế, tất cả AVAILABLE. */
  protected UUID openEvent() {
    UUID eventId = UUID.randomUUID();
    jdbc.update("""
        insert into seat (event_id, section_code, row_label, seat_number, section_order, row_order, status)
        select ?::uuid, 'A', r::text, n, 1, r, 'AVAILABLE'
        from generate_series(1, 2) r, generate_series(1, 10) n
        """, eventId);
    jdbc.update("""
        insert into seat (event_id, section_code, row_label, seat_number, section_order, row_order, status)
        select ?::uuid, 'B', '1', n, 2, 1, 'AVAILABLE' from generate_series(1, 8) n
        """, eventId);
    return eventId;
  }

  protected String seatStatus(UUID eventId, String seatKey) {
    String[] p = seatKey.split(":");
    return jdbc.queryForObject(
        "select status from seat where event_id = ?::uuid and section_code = ? and row_label = ? and seat_number = ?",
        String.class, eventId, p[0], p[1], Integer.parseInt(p[2]));
  }

  protected UUID seatHoldId(UUID eventId, String seatKey) {
    String[] p = seatKey.split(":");
    return jdbc.queryForObject(
        "select hold_id from seat where event_id = ?::uuid and section_code = ? and row_label = ? and seat_number = ?",
        UUID.class, eventId, p[0], p[1], Integer.parseInt(p[2]));
  }

  /** Lùi thời gian hết hạn của hold về quá khứ: test không dùng sleep. */
  protected void expireHold(UUID holdId) {
    jdbc.update("update seat set hold_expires_at = now() - interval '1 second' where hold_id = ?::uuid and status = 'HELD'", holdId);
    jdbc.update("update hold set expires_at = now() - interval '1 second' where hold_id = ?::uuid", holdId);
  }

  protected int holdRows() {
    return jdbc.queryForObject("select count(*) from hold", Integer.class);
  }
}
