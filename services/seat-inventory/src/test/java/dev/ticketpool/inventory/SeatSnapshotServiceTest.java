package dev.ticketpool.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ticketpool.inventory.app.EventNotOpenException;
import dev.ticketpool.inventory.app.HoldService;
import dev.ticketpool.inventory.app.SeatSnapshot;
import dev.ticketpool.inventory.app.SeatSnapshotService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class SeatSnapshotServiceTest extends InventoryIntegrationTest {

  @Autowired SeatSnapshotService snapshots;
  @Autowired HoldService holds;

  @Test
  void rendersOneStatusCharacterPerSeatInLayoutOrder() {
    UUID event = openEvent();
    UUID h = UUID.randomUUID();
    holds.hold(h, event, "alice", List.of("A:1:2"));
    UUID sold = UUID.randomUUID();
    holds.hold(sold, event, "bob", List.of("B:1:8"));
    holds.confirm(sold);

    SeatSnapshot snapshot = snapshots.snapshot(event);

    assertThat(snapshot.eventId()).isEqualTo(event);
    assertThat(snapshot.sections()).extracting("code").containsExactly("A", "B");
    assertThat(snapshot.sections().get(0).rows().get(0).seats()).isEqualTo("AHAAAAAAAA");
    assertThat(snapshot.sections().get(0).rows().get(1).seats()).isEqualTo("AAAAAAAAAA");
    assertThat(snapshot.sections().get(1).rows().get(0).seats()).isEqualTo("AAAAAAAS");
  }

  @Test
  void expiredHoldShowsAsAvailable() {
    UUID event = openEvent();
    UUID h = UUID.randomUUID();
    holds.hold(h, event, "alice", List.of("A:1:1"));
    expireHold(h);

    assertThat(snapshots.snapshot(event).sections().get(0).rows().get(0).seats()).startsWith("A");
  }

  @Test
  void rowsFollowRowOrderNotAlphabeticalOrder() {
    UUID event = UUID.randomUUID();
    jdbc.update("""
        insert into seat (event_id, section_code, row_label, seat_number, section_order, row_order, status)
        select ?::uuid, 'A', lbl, 1, 1, ord, 'AVAILABLE'
        from (values ('2', 1), ('10', 2)) as t(lbl, ord)
        """, event);

    var rows = snapshots.snapshot(event).sections().get(0).rows();

    assertThat(rows).extracting("label").containsExactly("2", "10");
  }

  @Test
  void versionAdvancesOnEveryChangeWithoutAHotCounterRow() {
    UUID event = openEvent();
    long initial = snapshots.snapshot(event).version();
    UUID h = UUID.randomUUID();

    holds.hold(h, event, "alice", List.of("A:1:1"));
    long afterHold = snapshots.snapshot(event).version();
    holds.confirm(h);
    long afterConfirm = snapshots.snapshot(event).version();

    assertThat(afterHold).isGreaterThan(initial);
    assertThat(afterConfirm).isGreaterThan(afterHold);
    assertThat(jdbc.queryForObject("select count(*) from information_schema.tables where table_name in ('event_version','inventory_event')", Integer.class))
        .as("không có bảng bộ đếm theo sự kiện").isZero();
  }

  @Test
  void unopenedEventIsNotOpen() {
    assertThatThrownBy(() -> snapshots.snapshot(UUID.randomUUID()))
        .isInstanceOf(EventNotOpenException.class)
        .extracting("code").isEqualTo("EVENT_NOT_OPEN");
  }
}
