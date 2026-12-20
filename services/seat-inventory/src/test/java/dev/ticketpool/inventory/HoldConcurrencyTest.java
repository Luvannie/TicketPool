package dev.ticketpool.inventory;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ticketpool.inventory.app.Hold;
import dev.ticketpool.inventory.app.HoldService;
import dev.ticketpool.inventory.app.SeatAlreadyHeldException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class HoldConcurrencyTest extends InventoryIntegrationTest {

  @Autowired HoldService service;

  record Attempt(UUID holdId, List<String> keys, Hold hold, Throwable error) {
    boolean won() { return hold != null; }
    boolean lostCleanly() { return error instanceof SeatAlreadyHeldException; }
  }

  private <T> List<T> runTogether(List<Callable<T>> tasks) throws Exception {
    ExecutorService pool = Executors.newFixedThreadPool(tasks.size());
    CountDownLatch ready = new CountDownLatch(tasks.size());
    CountDownLatch go = new CountDownLatch(1);
    List<Future<T>> futures = new ArrayList<>();
    for (Callable<T> task : tasks) {
      futures.add(pool.submit(() -> {
        ready.countDown();
        go.await();
        return task.call();
      }));
    }
    ready.await();
    go.countDown();
    List<T> results = new ArrayList<>();
    for (Future<T> f : futures) {
      results.add(f.get(60, TimeUnit.SECONDS));
    }
    pool.shutdown();
    return results;
  }

  private Callable<Attempt> attempt(UUID event, List<String> keys) {
    return () -> {
      UUID id = UUID.randomUUID();
      try {
        return new Attempt(id, keys, service.hold(id, event, "user", keys), null);
      } catch (Throwable t) {
        return new Attempt(id, keys, null, t);
      }
    };
  }

  private void assertNoUnexpectedErrors(List<Attempt> attempts) {
    assertThat(attempts).filteredOn(a -> a.error() != null && !a.lostCleanly())
        .as("mọi thất bại phải là SEAT_ALREADY_HELD, không có lỗi 5xx hay deadlock").isEmpty();
  }

  private Set<String> nonAvailableSeats(UUID event) {
    Set<String> out = new HashSet<>();
    jdbc.query("select section_code, row_label, seat_number from seat where event_id = ?::uuid and status <> 'AVAILABLE'",
        rs -> { out.add(rs.getString(1) + ":" + rs.getString(2) + ":" + rs.getInt(3)); }, event);
    return out;
  }

  @Test
  void exactlyOneOfManyConcurrentRequestsWinsTheSameSeat() throws Exception {
    UUID event = openEvent();
    List<Callable<Attempt>> tasks = new ArrayList<>();
    for (int i = 0; i < 32; i++) {
      tasks.add(attempt(event, List.of("A:1:1")));
    }

    List<Attempt> attempts = runTogether(tasks);

    assertNoUnexpectedErrors(attempts);
    List<Attempt> winners = attempts.stream().filter(Attempt::won).toList();
    assertThat(winners).hasSize(1);
    assertThat(seatHoldId(event, "A:1:1")).isEqualTo(winners.get(0).holdId());
  }

  @Test
  void loserOfAnOverlapDoesNotKeepItsNonOverlappingSeats() throws Exception {
    UUID event = openEvent();
    List<Callable<Attempt>> tasks = List.of(
        attempt(event, List.of("A:1:1", "A:1:2", "A:1:3")),
        attempt(event, List.of("A:1:3", "A:1:4", "A:1:5")));

    List<Attempt> attempts = runTogether(tasks);

    assertNoUnexpectedErrors(attempts);
    assertThat(attempts.stream().filter(Attempt::won)).hasSize(1);
    Attempt loser = attempts.stream().filter(a -> !a.won()).findFirst().orElseThrow();
    for (String key : loser.keys()) {
      if (!key.equals("A:1:3")) {
        assertThat(seatStatus(event, key)).as("ghế riêng của người thua (%s) phải còn trống", key).isEqualTo("AVAILABLE");
      }
    }
  }

  @Test
  void overlappingGroupsRequestedInOppositeOrderNeverDeadlock() throws Exception {
    for (int round = 0; round < 15; round++) {
      UUID event = openEvent();
      List<Callable<Attempt>> tasks = new ArrayList<>();
      for (int i = 0; i < 12; i++) {
        List<String> keys = new ArrayList<>(List.of("A:1:1", "A:1:2", "A:1:3", "A:1:4"));
        if (i % 2 == 1) {
          Collections.reverse(keys);
        }
        tasks.add(attempt(event, keys.subList(i % 3, 4)));
      }

      List<Attempt> attempts = runTogether(tasks);

      assertNoUnexpectedErrors(attempts);
      Set<String> held = new HashSet<>();
      int expected = 0;
      for (Attempt a : attempts) {
        if (a.won()) {
          expected += a.keys().size();
          held.addAll(a.keys());
        }
      }
      assertThat(held).as("hai hold thắng không được chia sẻ ghế").hasSize(expected);
      assertThat(nonAvailableSeats(event)).isEqualTo(held);
    }
  }

  @Test
  void redeliveredHoldCommandsConvergeOnOneHold() throws Exception {
    UUID event = openEvent();
    UUID holdId = UUID.randomUUID();
    List<Callable<Hold>> tasks = new ArrayList<>();
    for (int i = 0; i < 8; i++) {
      tasks.add(() -> service.hold(holdId, event, "alice", List.of("A:1:1", "A:1:2", "A:1:3")));
    }

    List<Hold> results = runTogether(tasks);

    assertThat(results).allSatisfy(h -> assertThat(h).isEqualTo(results.get(0)));
    assertThat(nonAvailableSeats(event)).hasSize(3);
    assertThat(holdRows()).isEqualTo(1);
  }

  @Test
  void randomMixOfHoldConfirmReleaseNeverSellsASeatTwice() throws Exception {
    UUID event = openEvent();
    Map<UUID, List<String>> confirmed = new ConcurrentHashMap<>();
    Map<UUID, List<String>> stillHeld = new ConcurrentHashMap<>();
    List<String> all = new ArrayList<>();
    for (int n = 1; n <= 10; n++) { all.add("A:1:" + n); all.add("A:2:" + n); }
    for (int n = 1; n <= 8; n++) { all.add("B:1:" + n); }

    List<Callable<Void>> workers = new ArrayList<>();
    for (int w = 0; w < 40; w++) {
      long seed = 1000 + w;
      workers.add(() -> {
        Random random = new Random(seed);
        for (int i = 0; i < 30; i++) {
          List<String> pool = new ArrayList<>(all);
          Collections.shuffle(pool, random);
          List<String> keys = new ArrayList<>(pool.subList(0, 1 + random.nextInt(4)));
          UUID id = UUID.randomUUID();
          try {
            service.hold(id, event, "u" + seed, keys);
          } catch (SeatAlreadyHeldException lost) {
            continue;
          }
          int roll = random.nextInt(4);
          if (roll <= 1) {
            service.confirm(id);
            confirmed.put(id, keys);
          } else if (roll == 2) {
            service.release(id);
          } else {
            stillHeld.put(id, keys);
          }
        }
        return null;
      });
    }

    runTogether(workers);

    List<String> sold = confirmed.values().stream().flatMap(List::stream).toList();
    List<String> held = stillHeld.values().stream().flatMap(List::stream).toList();
    assertThat(new HashSet<>(sold)).as("không ghế nào được bán cho hai hold").hasSameSizeAs(sold);
    assertThat(new HashSet<>(held)).hasSameSizeAs(held);
    Set<String> union = new HashSet<>(sold);
    union.addAll(held);
    assertThat(union).as("ghế bán và ghế giữ không giao nhau").hasSize(sold.size() + held.size());
    assertThat(nonAvailableSeats(event)).isEqualTo(union);
    for (String key : sold) {
      assertThat(seatStatus(event, key)).isEqualTo("SOLD");
    }
    for (String key : held) {
      assertThat(seatStatus(event, key)).isEqualTo("HELD");
    }
  }
}
