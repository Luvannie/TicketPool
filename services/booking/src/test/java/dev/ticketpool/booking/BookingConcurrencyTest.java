package dev.ticketpool.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import dev.ticketpool.booking.app.LockedBooking;
import dev.ticketpool.booking.app.Saga;
import dev.ticketpool.booking.app.SagaInput;
import dev.ticketpool.booking.app.SagaTimeouts;
import dev.ticketpool.booking.persistence.BookingRepository;
import dev.ticketpool.booking.persistence.BookingRepository.InsertResult;
import dev.ticketpool.booking.persistence.BookingRepository.NewBooking;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Postgres thật, luồng thật, không @Transactional của test; không sleep: chốt chặn là CountDownLatch và pg_locks. */
class BookingConcurrencyTest extends BookingIntegrationTest {

  private static final SagaTimeouts TIMEOUTS = new SagaTimeouts(5);

  @Autowired BookingRepository repo;

  /** Một bước thật của saga (CONFIRMING x Deadline) tăng attempts thêm 1, tính từ ảnh chụp đọc sau khi khóa. */
  private void bump(LockedBooking locked) {
    repo.apply(locked, Saga.step(locked.booking(), new SagaInput.Deadline(), TIMEOUTS));
  }

  private boolean someTransactionWaitsForARowLock() {
    return jdbc.queryForObject("""
        select count(*) from pg_locks l join pg_stat_activity a on a.pid = l.pid
        where l.locktype = 'transactionid' and not l.granted and a.datname = current_database()
        """, Integer.class) > 0;
  }

  @Test
  void twoTransactionsLockingOneBookingSerialize() throws Exception {
    UUID id = seed(new Seed().state("CONFIRMING").hold("now() + interval '10 minutes'").deadline("now() - interval '1 second'"));
    ExecutorService pool = Executors.newFixedThreadPool(2);
    try {
      CountDownLatch firstHoldsTheLock = new CountDownLatch(1);
      CountDownLatch secondGotItsSnapshot = new CountDownLatch(1);
      Future<?> first = pool.submit(() -> tx.executeWithoutResult(status -> {
        LockedBooking locked = repo.lock(id).orElseThrow();
        firstHoldsTheLock.countDown();
        // Chỉ đi tiếp khi luồng 2 đã bị chặn ở khóa dòng, hoặc đã nhận được ảnh chụp của nó (khi không có FOR UPDATE).
        await().atMost(Duration.ofSeconds(30)).until(() -> secondGotItsSnapshot.getCount() == 0 || someTransactionWaitsForARowLock());
        bump(locked);
      }));
      assertThat(firstHoldsTheLock.await(30, TimeUnit.SECONDS)).isTrue();
      Future<?> second = pool.submit(() -> tx.executeWithoutResult(status -> {
        LockedBooking locked = repo.lock(id).orElseThrow();
        secondGotItsSnapshot.countDown();
        bump(locked);
      }));

      first.get(60, TimeUnit.SECONDS);
      second.get(60, TimeUnit.SECONDS);

      assertThat(jdbc.queryForObject("select attempts from booking where id = ?", Integer.class, id))
          .as("the second transaction saw the first one's attempts: no lost update").isEqualTo(2);
    } finally {
      pool.shutdownNow();
    }
  }

  @Test
  void eightSimultaneousInsertsWithOneKeyMakeOneRow() throws Exception {
    int threads = 8;
    ExecutorService pool = Executors.newFixedThreadPool(threads);
    try {
      CyclicBarrier start = new CyclicBarrier(threads);
      List<Future<InsertResult>> results = new ArrayList<>();
      for (int i = 0; i < threads; i++) {
        NewBooking n = new NewBooking(UUID.randomUUID(), "alice", "one-key", "c".repeat(64), UUID.randomUUID(), List.of("A:1:1"), "test_ok", 2500,
            "USD", null, "trace-" + i);
        results.add(pool.submit(() -> {
          start.await();
          return tx.execute(status -> repo.insert(n));
        }));
      }

      List<InsertResult> all = new ArrayList<>();
      for (Future<InsertResult> f : results) {
        all.add(f.get(60, TimeUnit.SECONDS));
      }

      List<InsertResult.Created> created = all.stream().filter(InsertResult.Created.class::isInstance).map(InsertResult.Created.class::cast).toList();
      List<InsertResult.Existing> existing = all.stream().filter(InsertResult.Existing.class::isInstance).map(InsertResult.Existing.class::cast).toList();
      assertThat(created).hasSize(1);
      assertThat(existing).hasSize(7);
      assertThat(existing).allSatisfy(e -> {
        assertThat(e.booking().id()).isEqualTo(created.get(0).locked().id());
        assertThat(e.requestHash()).isEqualTo("c".repeat(64));
      });
      assertThat(jdbc.queryForObject("select count(*) from booking", Integer.class)).isEqualTo(1);
    } finally {
      pool.shutdownNow();
    }
  }
}
