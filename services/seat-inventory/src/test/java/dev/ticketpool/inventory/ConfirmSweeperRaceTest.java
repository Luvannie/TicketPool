package dev.ticketpool.inventory;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ticketpool.inventory.app.ExpirySweeper;
import dev.ticketpool.inventory.app.HoldExpiredException;
import dev.ticketpool.inventory.app.HoldService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CyclicBarrier;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Không dùng @Transactional: hai luồng thật, hai transaction thật. */
class ConfirmSweeperRaceTest extends InventoryIntegrationTest {

  @Autowired ExpirySweeper sweeper;
  @Autowired HoldService holds;

  @Test
  void confirmAndSweeperNeverBothWin() throws Exception {
    List<String> violations = new ArrayList<>();
    int confirmed = 0;
    int released = 0;
    for (int i = 0; i < 60; i++) {
      UUID event = openEvent();
      UUID holdId = UUID.randomUUID();
      holds.hold(holdId, event, "alice", List.of("A:1:1"));
      long ttlMillis = i % 12;
      jdbc.update("update seat set hold_expires_at = now() + (? * interval '1 millisecond') where hold_id = ?::uuid", ttlMillis, holdId);
      jdbc.update("update hold set expires_at = now() + (? * interval '1 millisecond') where hold_id = ?::uuid", ttlMillis, holdId);

      CyclicBarrier start = new CyclicBarrier(2);
      CompletableFuture<Boolean> confirm = CompletableFuture.supplyAsync(() -> {
        await(start);
        try {
          holds.confirm(holdId);
          return true;
        } catch (HoldExpiredException e) {
          return false;
        }
      });
      CompletableFuture<Void> sweep = CompletableFuture.runAsync(() -> {
        await(start);
        long end = System.nanoTime() + 120_000_000L;
        while (System.nanoTime() < end) {
          sweeper.sweepOnce();
        }
      });
      boolean confirmWon = confirm.get();
      sweep.get();

      String holdStatus = jdbc.queryForObject("select status from hold where hold_id = ?::uuid", String.class, holdId);
      String seat = seatStatus(event, "A:1:1");
      int releaseFacts = jdbc.queryForObject(
          "select count(*) from outbox where topic = 'seat-inventory.facts' and type = 'SeatsReleased' and message_key = ?", Integer.class, event.toString());
      int soldFacts = jdbc.queryForObject(
          "select count(*) from outbox where topic = 'seat-inventory.facts' and type = 'SeatsSold' and message_key = ?", Integer.class, event.toString());
      if (confirmWon) {
        confirmed++;
        if (!holdStatus.equals("CONFIRMED") || !seat.equals("SOLD") || releaseFacts != 0 || soldFacts != 1) {
          violations.add("i=" + i + " confirm won but hold=" + holdStatus + " seat=" + seat + " releaseFacts=" + releaseFacts + " soldFacts=" + soldFacts);
        }
      } else {
        released++;
        if (seat.equals("SOLD") || soldFacts != 0 || holdStatus.equals("CONFIRMED")) {
          violations.add("i=" + i + " confirm lost but hold=" + holdStatus + " seat=" + seat + " soldFacts=" + soldFacts);
        }
        if (holdStatus.equals("RELEASED") && releaseFacts != 1) {
          violations.add("i=" + i + " hold RELEASED but releaseFacts=" + releaseFacts);
        }
      }
    }
    System.out.println("RACE confirmed=" + confirmed + " lost=" + released);
    assertThat(violations).isEmpty();
  }

  private static void await(CyclicBarrier barrier) {
    try {
      barrier.await();
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }
}
