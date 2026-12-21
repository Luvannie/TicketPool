package dev.ticketpool.inventory;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ticketpool.inventory.app.ExpirySweeper;
import dev.ticketpool.inventory.app.HoldService;
import dev.ticketpool.inventory.persistence.SeatRepository;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CyclicBarrier;
import dev.ticketpool.inventory.app.SeatSnapshotService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class SweeperTest extends InventoryIntegrationTest {

  @Autowired ExpirySweeper sweeper;
  @Autowired HoldService holds;
  @Autowired SeatRepository seats;
  @Autowired SeatSnapshotService snapshots;

  private List<String> releaseFacts(UUID event) {
    return jdbc.queryForList(
        "select envelope::text from outbox where topic = 'seat-inventory.facts' and type = 'SeatsReleased' and message_key = ? order by id",
        String.class, event.toString());
  }

  private String holdStatus(UUID holdId) {
    return jdbc.queryForObject("select status from hold where hold_id = ?::uuid", String.class, holdId);
  }

  @Test
  void expiredHoldIsReleasedWithAFactAndTheSnapshotVersionMoves() {
    UUID event = openEvent();
    UUID holdId = UUID.randomUUID();
    holds.hold(holdId, event, "alice", List.of("A:1:1", "A:1:2"));
    expireHold(holdId);
    long before = seats.version(event);

    int swept = sweeper.sweepOnce();

    assertThat(swept).isEqualTo(1);
    assertThat(seatStatus(event, "A:1:1")).isEqualTo("AVAILABLE");
    assertThat(holdStatus(holdId)).isEqualTo("RELEASED");
    assertThat(seats.version(event)).isGreaterThan(before);
    List<String> facts = releaseFacts(event);
    assertThat(facts).hasSize(1);
    assertThat(facts.get(0)).contains("\"reason\": \"EXPIRED\"").contains("A:1:1").contains("A:1:2").doesNotContain(holdId.toString());
  }

  @Test
  void aLiveHoldIsLeftAlone() {
    UUID event = openEvent();
    UUID holdId = UUID.randomUUID();
    holds.hold(holdId, event, "alice", List.of("A:1:1"));

    assertThat(sweeper.sweepOnce()).isZero();

    assertThat(seatStatus(event, "A:1:1")).isEqualTo("HELD");
    assertThat(holdStatus(holdId)).isEqualTo("ACTIVE");
    assertThat(releaseFacts(event)).isEmpty();
  }

  @Test
  void sweepingTwiceReleasesOnceAndEmitsOneFact() {
    UUID event = openEvent();
    UUID holdId = UUID.randomUUID();
    holds.hold(holdId, event, "alice", List.of("A:1:1"));
    expireHold(holdId);

    sweeper.sweepOnce();
    sweeper.sweepOnce();

    assertThat(releaseFacts(event)).hasSize(1);
  }

  @Test
  void seatsAlreadyTakenByAnotherHoldAreNotReportedAsReleased() {
    UUID event = openEvent();
    UUID first = UUID.randomUUID();
    holds.hold(first, event, "alice", List.of("A:1:1", "A:1:2"));
    expireHold(first);
    UUID second = UUID.randomUUID();
    holds.hold(second, event, "bob", List.of("A:1:1"));

    sweeper.sweepOnce();

    assertThat(holdStatus(first)).isEqualTo("RELEASED");
    assertThat(seatStatus(event, "A:1:1")).isEqualTo("HELD");
    assertThat(seatHoldId(event, "A:1:1")).isEqualTo(second);
    List<String> facts = releaseFacts(event);
    assertThat(facts).hasSize(1);
    assertThat(facts.get(0)).contains("A:1:2").doesNotContain("A:1:1");
  }

  @Test
  void aConfirmedHoldIsNeverSwept() {
    UUID event = openEvent();
    UUID holdId = UUID.randomUUID();
    holds.hold(holdId, event, "alice", List.of("A:1:1"));
    holds.confirm(holdId);
    jdbc.update("update hold set expires_at = now() - interval '1 second' where hold_id = ?::uuid", holdId);

    assertThat(sweeper.sweepOnce()).isZero();

    assertThat(seatStatus(event, "A:1:1")).isEqualTo("SOLD");
  }

  @Test
  void theReleaseFactCarriesTheNewVersionAndTheSnapshotVersionMovesOnlyOnceTheSweeperRuns() {
    UUID event = openEvent();
    UUID holdId = UUID.randomUUID();
    holds.hold(holdId, event, "alice", List.of("A:1:1"));
    expireHold(holdId);
    long beforeSweep = snapshots.snapshot(event).version();
    assertThat(snapshots.snapshot(event).version()).isEqualTo(beforeSweep);

    sweeper.sweepOnce();

    long afterSweep = snapshots.snapshot(event).version();
    assertThat(afterSweep).isGreaterThan(beforeSweep);
    String fact = releaseFacts(event).get(0);
    assertThat(fact).contains("\"version\": " + afterSweep);
  }

  @Test
  void twoSweepersRunningAtOnceReleaseOneExpiredHoldWithExactlyOneFact() throws Exception {
    for (int i = 0; i < 30; i++) {
      UUID event = openEvent();
      UUID holdId = UUID.randomUUID();
      holds.hold(holdId, event, "alice", List.of("A:1:1"));
      expireHold(holdId);
      CyclicBarrier start = new CyclicBarrier(2);
      CompletableFuture<Integer> a = CompletableFuture.supplyAsync(() -> sweepAfter(start));
      CompletableFuture<Integer> b = CompletableFuture.supplyAsync(() -> sweepAfter(start));
      assertThat(a.get() + b.get()).as("hold handled by exactly one sweeper, round " + i).isEqualTo(1);
      assertThat(releaseFacts(event)).as("round " + i).hasSize(1);
      assertThat(holdStatus(holdId)).isEqualTo("RELEASED");
    }
  }

  private int sweepAfter(CyclicBarrier start) {
    try {
      start.await();
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
    return sweeper.sweepOnce();
  }
}
