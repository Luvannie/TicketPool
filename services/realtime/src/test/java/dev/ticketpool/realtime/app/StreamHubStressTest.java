package dev.ticketpool.realtime.app;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ticketpool.realtime.app.StreamEvent.CloseReason;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.IntFunction;
import java.util.stream.Collectors;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Timeout;

class StreamHubStressTest {

  private static final int EVENTS = 3;
  private static final UUID[] EVENT_IDS = {
      UUID.fromString("e0000000-0000-4000-8000-0000000000a1"),
      UUID.fromString("e0000000-0000-4000-8000-0000000000a2"),
      UUID.fromString("e0000000-0000-4000-8000-0000000000a3")};
  private static final UUID QUIET_EVENT = UUID.fromString("e0000000-0000-4000-8000-0000000000a4");
  private static final int MAX_STREAMS = 40;
  private static final int MAX_PER_USER = 6;
  private static final int CAPACITY = 16;
  private static final int WORKERS = 8;
  private static final int CYCLES = 40;
  private static final long TIMEOUT_SECONDS = 60;
  private static final long PACE_NANOS = 30_000;

  private final ConcurrentLinkedQueue<String> failures = new ConcurrentLinkedQueue<>();
  private final ConcurrentLinkedQueue<Subscription> everySubscription = new ConcurrentLinkedQueue<>();
  private final CopyOnWriteArrayList<StreamClosed> reports = new CopyOnWriteArrayList<>();
  private final AtomicLong[] started = {new AtomicLong(), new AtomicLong(), new AtomicLong()};
  private final AtomicBoolean stop = new AtomicBoolean();
  private final AtomicBoolean notReady = new AtomicBoolean();
  private final Instant expires = Instant.now().plus(Duration.ofHours(1));

  private final ConcurrentHashMap<Subscription, String> users = new ConcurrentHashMap<>();

  private StreamHub hub;

  private static SeatChange change(int event, long version) {
    return new SeatChange(EVENT_IDS[event], SeatStatus.HELD, List.of("A:1:" + version), version, null);
  }

  private static <T> T get(Future<T> future) throws Exception {
    return future.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
  }

  @RepeatedTest(20)
  @Timeout(90)
  void everyInvariantHoldsUnderConcurrentPublishSubscribeCloseOverflowAndRestart() throws Exception {
    hub = new StreamHub(new StreamLimits(MAX_STREAMS, MAX_PER_USER, CAPACITY, Duration.ofSeconds(15)), InstantSource.system(), reports::add);
    hub.setReady(true);
    ExecutorService pool = Executors.newFixedThreadPool(32);
    try {
      capsHoldExactlyUnderContention();
      chaos(pool);
      endState();
    } finally {
      stop.set(true);
      pool.shutdownNow();
    }
    assertThat(failures).isEmpty();
  }

  private void capsHoldExactlyUnderContention() throws Exception {
    List<Subscription> opened = new CopyOnWriteArrayList<>();
    AtomicInteger rejected = new AtomicInteger();

    race(30, i -> "one-user", opened, rejected);
    assertThat(opened).as("30 racing subscribes of one user against a per-user cap").hasSize(MAX_PER_USER);
    assertThat(rejected.get()).isEqualTo(30 - MAX_PER_USER);
    assertThat(hub.openCount()).isEqualTo(MAX_PER_USER);
    opened.forEach(s -> s.close(CloseReason.CLIENT));
    assertThat(hub.openCount()).isZero();

    opened.clear();
    rejected.set(0);
    race(120, i -> "user-" + (i % 12), opened, rejected);
    assertThat(opened).as("120 racing subscribes of 12 users against a total cap").hasSize(MAX_STREAMS);
    assertThat(rejected.get()).isEqualTo(120 - MAX_STREAMS);
    assertThat(hub.openCount()).isEqualTo(MAX_STREAMS);
    opened.forEach(s -> s.close(CloseReason.CLIENT));
    assertThat(hub.openCount()).isZero();
  }

  private void race(int attempts, IntFunction<String> userOf, List<Subscription> opened, AtomicInteger rejected) throws Exception {
    CountDownLatch ready = new CountDownLatch(attempts);
    CountDownLatch go = new CountDownLatch(1);
    ExecutorService racers = Executors.newFixedThreadPool(attempts);
    try {
      List<Future<?>> futures = new ArrayList<>();
      for (int i = 0; i < attempts; i++) {
        String user = userOf.apply(i);
        futures.add(racers.submit((Callable<Void>) () -> {
          ready.countDown();
          go.await();
          try {
            Subscription subscription = hub.subscribe(QUIET_EVENT, user, expires);
            users.put(subscription, user);
            everySubscription.add(subscription);
            opened.add(subscription);
          } catch (CapacityExceededException e) {
            rejected.incrementAndGet();
          }
          return null;
        }));
      }
      assertThat(ready.await(TIMEOUT_SECONDS, TimeUnit.SECONDS)).isTrue();
      go.countDown();
      for (Future<?> future : futures) {
        get(future);
      }
    } finally {
      racers.shutdownNow();
    }
    Map<String, Long> byUser = opened.stream().collect(Collectors.groupingBy(users::get, Collectors.counting()));
    assertThat(byUser.values()).allSatisfy(n -> assertThat(n).isLessThanOrEqualTo((long) MAX_PER_USER));
  }

  private void chaos(ExecutorService pool) throws Exception {
    Subscription witness = hub.subscribe(EVENT_IDS[0], "witness", expires);
    everySubscription.add(witness);
    CountDownLatch publishersGo = new CountDownLatch(1);
    CountDownLatch chaosGo = new CountDownLatch(1);
    List<Future<?>> background = new ArrayList<>();
    for (int event = 0; event < EVENTS; event++) {
      int index = event;
      background.add(pool.submit((Callable<Void>) () -> {
        publishersGo.await();
        long version = 0;
        long due = System.nanoTime();
        while (!stop.get()) {
          version++;
          started[index].set(version);
          hub.publish(change(index, version));
          due += PACE_NANOS;
          while (System.nanoTime() < due && !stop.get()) {
            Thread.onSpinWait();
          }
        }
        return null;
      }));
    }
    publishersGo.countDown();
    long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
    while (started[0].get() < 3L * CAPACITY && System.nanoTime() < deadline) {
      Thread.onSpinWait();
    }
    assertThat(started[0].get()).as("the publisher of event 0 is running").isGreaterThanOrEqualTo(3L * CAPACITY);

    background.add(pool.submit((Callable<Void>) () -> {
      chaosGo.await();
      for (int i = 0; i < 15 && !stop.get(); i++) {
        Thread.sleep(3);
        List<Subscription> before = List.copyOf(everySubscription);
        hub.setReady(false);
        for (Subscription subscription : before) {
          if (subscription.closedBy().isEmpty()) {
            failures.add("still open after setReady(false) returned: " + subscription.id());
          }
        }
        notReady.set(true);
        try {
          hub.subscribe(EVENT_IDS[0], "toggler", expires);
          failures.add("subscribe succeeded after setReady(false) returned");
        } catch (NotReadyException expected) {
          // refused, as it must be
        }
        Thread.sleep(2);
        notReady.set(false);
        hub.setReady(true);
      }
      return null;
    }));
    background.add(pool.submit((Callable<Void>) () -> {
      chaosGo.await();
      for (int i = 0; i < 10 && !stop.get(); i++) {
        Thread.sleep(5);
        hub.closeAll(CloseReason.SHUTDOWN);
      }
      return null;
    }));
    background.add(pool.submit((Callable<Void>) () -> {
      chaosGo.await();
      while (!stop.get()) {
        int open = hub.openCount();
        if (open < 0 || open > MAX_STREAMS) {
          failures.add("openCount out of range: " + open);
        }
        Thread.onSpinWait();
      }
      return null;
    }));

    List<Future<?>> workers = new ArrayList<>();
    for (int worker = 0; worker < WORKERS; worker++) {
      int id = worker;
      workers.add(pool.submit((Callable<Void>) () -> {
        chaosGo.await();
        for (int cycle = 0; cycle < CYCLES; cycle++) {
          int event = (id + cycle) % EVENTS;
          Subscription subscription;
          try {
            subscription = hub.subscribe(EVENT_IDS[event], "worker-" + id, expires);
          } catch (CapacityExceededException | NotReadyException e) {
            Thread.yield();
            continue;
          }
          everySubscription.add(subscription);
          if (notReady.get() && subscription.closedBy().isEmpty()) {
            failures.add(subscription.id() + ": open although setReady(false) had returned and the hub was not ready again");
          }
          observe(subscription, event, started[event].get(), cycle);
        }
        return null;
      }));
    }
    chaosGo.countDown();
    for (Future<?> worker : workers) {
      get(worker);
    }
    stop.set(true);
    for (Future<?> future : background) {
      get(future);
    }

    List<StreamEvent> seen = drain(witness);
    assertThat(witness.closedBy()).as("a subscriber that never reads while publishing goes on").contains(CloseReason.OVERFLOW);
    assertThat(seen).hasSize(CAPACITY + 1);
    for (int i = 0; i < CAPACITY; i++) {
      assertThat(((StreamEvent.Seats) seen.get(i)).change().version()).isEqualTo(i + 1L);
    }
    assertThat(seen.getLast()).isEqualTo(new StreamEvent.Resync(CloseReason.OVERFLOW));
  }

  private static List<StreamEvent> drain(Subscription subscription) throws InterruptedException {
    List<StreamEvent> events = new ArrayList<>();
    for (Optional<StreamEvent> event = subscription.next(Duration.ZERO); event.isPresent(); event = subscription.next(Duration.ZERO)) {
      events.add(event.get());
    }
    return events;
  }

  private void observe(Subscription subscription, int event, long startedAtSubscribe, int cycle) throws InterruptedException {
    int maxReads = 5 + (cycle % 5) * 6;
    boolean slow = cycle % 4 == 3;
    List<Long> versions = new ArrayList<>();
    CloseReason terminal = null;
    int reads = 0;
    while (terminal == null && reads < 100_000) {
      if (reads == maxReads) {
        subscription.close(CloseReason.CLIENT);
      }
      Optional<StreamEvent> next = subscription.next(Duration.ofMillis(2));
      reads++;
      if (next.isEmpty()) {
        continue;
      }
      switch (next.get()) {
        case StreamEvent.Seats seats -> versions.add(seats.change().version());
        case StreamEvent.Resync resync -> terminal = resync.reason();
        default -> failures.add(subscription.id() + ": unexpected " + next.get());
      }
      if (slow) {
        Thread.sleep(1);
      }
    }
    if (terminal == null) {
      failures.add(subscription.id() + ": no Resync after " + reads + " reads");
      return;
    }
    long begin = System.nanoTime();
    Optional<StreamEvent> after = subscription.next(Duration.ofSeconds(5));
    if (after.isPresent() || System.nanoTime() - begin > TimeUnit.SECONDS.toNanos(2)) {
      failures.add(subscription.id() + ": next after the Resync gave " + after + " or waited");
    }
    for (int i = 1; i < versions.size(); i++) {
      if (versions.get(i) != versions.get(i - 1) + 1) {
        failures.add(subscription.id() + " event " + event + ": gap " + versions.get(i - 1) + " to " + versions.get(i));
        break;
      }
    }
    if (!versions.isEmpty() && versions.getFirst() > startedAtSubscribe + 1) {
      failures.add(subscription.id() + " event " + event + ": first version " + versions.getFirst() + " after subscribe saw " + startedAtSubscribe);
    }
    if (terminal == CloseReason.OVERFLOW && versions.size() < CAPACITY) {
      failures.add(subscription.id() + ": OVERFLOW with only " + versions.size() + " deltas, capacity " + CAPACITY);
    }
    if (!subscription.closedBy().equals(Optional.of(terminal))) {
      failures.add(subscription.id() + ": Resync " + terminal + " but closedBy " + subscription.closedBy());
    }
  }

  private void endState() throws Exception {
    hub.closeAll(CloseReason.SHUTDOWN);
    assertThat(hub.openCount()).isZero();
    for (UUID event : EVENT_IDS) {
      assertThat(hub.watchers(event)).as("subscriptions the event index still holds for " + event).isZero();
    }
    assertThat(hub.watchers(QUIET_EVENT)).isZero();

    Map<String, Long> perId = reports.stream().collect(Collectors.groupingBy(StreamClosed::id, Collectors.counting()));
    assertThat(perId.values()).as("close callbacks per subscription").allMatch(n -> n == 1L);
    assertThat(perId.keySet()).containsExactlyInAnyOrderElementsOf(everySubscription.stream().map(Subscription::id).toList());
    for (StreamClosed report : reports) {
      if (report.open() < 0 || report.open() >= MAX_STREAMS) {
        failures.add("report of " + report.id() + " has open=" + report.open());
      }
    }
    Map<String, Subscription> byId = everySubscription.stream().collect(Collectors.toMap(Subscription::id, s -> s));
    for (StreamClosed report : reports) {
      if (!byId.get(report.id()).closedBy().equals(Optional.of(report.reason()))) {
        failures.add("report of " + report.id() + " says " + report.reason() + " but closedBy is " + byId.get(report.id()).closedBy());
      }
    }

    for (String user : List.of("one-user", "user-3", "worker-0", "worker-7", "never-used")) {
      List<Subscription> again = new ArrayList<>();
      for (int i = 0; i < MAX_PER_USER; i++) {
        again.add(hub.subscribe(QUIET_EVENT, user, expires));
      }
      try {
        hub.subscribe(QUIET_EVENT, user, expires);
        failures.add("the per-user cap was not enforced for " + user + " after the churn");
      } catch (CapacityExceededException expected) {
        // slots were returned exactly: MAX_PER_USER fit, one more does not
      }
      again.forEach(s -> s.close(CloseReason.CLIENT));
    }
    assertThat(hub.openCount()).isZero();
  }
}
