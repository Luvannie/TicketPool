package dev.ticketpool.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ticketpool.inventory.app.HoldService;
import dev.ticketpool.inventory.app.SeatAlreadyHeldException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Facts nằm trong cùng transaction với thay đổi ghế: cùng sống, cùng chết, và mang version của snapshot. */
class SeatFactsTest extends InventoryIntegrationTest {

  @Autowired HoldService service;
  @Autowired PlatformTransactionManager tm;

  private List<Map<String, Object>> facts() {
    return jdbc.queryForList("""
        select type, message_key, topic, envelope->'payload'->>'version' as version,
               envelope->'payload'->'seats' as seats, envelope->'payload'->>'reason' as reason
        from outbox order by id
        """);
  }

  private long snapshotVersion(UUID event) {
    return jdbc.queryForObject("select max(updated_seq) from seat where event_id = ?::uuid", Long.class, event);
  }

  @Test
  void holdWritesASeatsHeldFactCarryingTheSnapshotVersion() {
    UUID event = openEvent();

    service.hold(UUID.randomUUID(), event, "alice", List.of("A:1:2", "A:1:1"));

    assertThat(facts()).singleElement().satisfies(f -> {
      assertThat(f.get("type")).isEqualTo("SeatsHeld");
      assertThat(f.get("topic")).isEqualTo("seat-inventory.facts");
      assertThat(f.get("message_key")).isEqualTo(event.toString());
      assertThat(f.get("seats").toString()).contains("A:1:1").contains("A:1:2");
      assertThat(Long.parseLong((String) f.get("version"))).isEqualTo(snapshotVersion(event));
    });
  }

  @Test
  void aRolledBackOuterTransactionLeavesNoSeatChangeAndNoFact() {
    UUID event = openEvent();

    assertThatThrownBy(() -> new TransactionTemplate(tm).executeWithoutResult(status -> {
      service.hold(UUID.randomUUID(), event, "alice", List.of("A:1:1"));
      throw new IllegalStateException("boom after the hold");
    })).isInstanceOf(IllegalStateException.class);

    assertThat(seatStatus(event, "A:1:1")).isEqualTo("AVAILABLE");
    assertThat(facts()).isEmpty();
    assertThat(holdRows()).isZero();
  }

  @Test
  void aFailedHoldInsideASavepointWritesNoFactButTheOuterTransactionKeepsItsOwn() {
    UUID event = openEvent();
    service.hold(UUID.randomUUID(), event, "bob", List.of("A:1:2"));
    jdbc.execute("truncate table outbox");

    new TransactionTemplate(tm).executeWithoutResult(status -> {
      service.hold(UUID.randomUUID(), event, "alice", List.of("A:1:5"));
      assertThatThrownBy(() -> service.hold(UUID.randomUUID(), event, "carol", List.of("A:1:3", "A:1:2")))
          .isInstanceOf(SeatAlreadyHeldException.class);
    });

    assertThat(facts()).singleElement().satisfies(f -> assertThat(f.get("seats").toString()).contains("A:1:5"));
    assertThat(seatStatus(event, "A:1:3")).isEqualTo("AVAILABLE");
  }

  @Test
  void aFailedHoldWithoutAnOuterTransactionWritesNoFact() {
    UUID event = openEvent();
    service.hold(UUID.randomUUID(), event, "bob", List.of("A:1:2"));
    jdbc.execute("truncate table outbox");

    assertThatThrownBy(() -> service.hold(UUID.randomUUID(), event, "carol", List.of("A:1:3", "A:1:2")))
        .isInstanceOf(SeatAlreadyHeldException.class);

    assertThat(facts()).isEmpty();
  }

  @Test
  void idempotentRepeatsOfHoldAndConfirmWriteNoSecondFact() {
    UUID event = openEvent();
    UUID holdId = UUID.randomUUID();

    service.hold(holdId, event, "alice", List.of("A:1:1"));
    service.hold(holdId, event, "alice", List.of("A:1:1"));
    service.confirm(holdId);
    service.confirm(holdId);

    assertThat(facts()).extracting(f -> f.get("type")).containsExactly("SeatsHeld", "SeatsSold");
  }

  @Test
  void confirmWritesSeatsSoldWithAHigherVersionThanTheHold() {
    UUID event = openEvent();
    UUID holdId = UUID.randomUUID();

    service.hold(holdId, event, "alice", List.of("A:1:1", "A:1:2"));
    service.confirm(holdId);

    List<Map<String, Object>> facts = facts();
    assertThat(facts).extracting(f -> f.get("type")).containsExactly("SeatsHeld", "SeatsSold");
    long heldVersion = Long.parseLong((String) facts.get(0).get("version"));
    long soldVersion = Long.parseLong((String) facts.get(1).get("version"));
    assertThat(soldVersion).isGreaterThan(heldVersion).isEqualTo(snapshotVersion(event));
  }

  @Test
  void releaseListsOnlySeatsThatWereReallyFreedAndWritesNothingTheSecondTime() {
    UUID event = openEvent();
    UUID holdId = UUID.randomUUID();
    service.hold(holdId, event, "alice", List.of("A:1:1", "A:1:2"));
    expireHold(holdId);
    service.hold(UUID.randomUUID(), event, "bob", List.of("A:1:2"));
    jdbc.execute("truncate table outbox");

    service.release(holdId);
    service.release(holdId);

    assertThat(facts()).singleElement().satisfies(f -> {
      assertThat(f.get("type")).isEqualTo("SeatsReleased");
      assertThat(f.get("reason")).isEqualTo("RELEASED");
      assertThat(f.get("seats").toString()).contains("A:1:1").doesNotContain("A:1:2");
      assertThat(Long.parseLong((String) f.get("version"))).isEqualTo(snapshotVersion(event));
    });
  }
}
