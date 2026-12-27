package dev.ticketpool.realtime.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import dev.ticketpool.realtime.app.StreamEvent.CloseReason;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

@Timeout(30)
class StreamHubTest {

  private static final UUID EVENT_A = UUID.fromString("e0000000-0000-4000-8000-00000000000a");
  private static final UUID EVENT_B = UUID.fromString("e0000000-0000-4000-8000-00000000000b");
  private static final Instant T0 = Instant.parse("2026-12-27T10:00:00Z");
  private static final Instant FAR = T0.plus(Duration.ofDays(1));

  private final MutableClock clock = new MutableClock(T0);
  private final List<StreamClosed> closed = new CopyOnWriteArrayList<>();

  private StreamHub hub(int maxStreams, int maxPerUser, int capacity) {
    StreamHub hub = new StreamHub(new StreamLimits(maxStreams, maxPerUser, capacity, Duration.ofSeconds(15)), clock, closed::add);
    hub.setReady(true);
    return hub;
  }

  private static SeatChange change(UUID event, long version) {
    return new SeatChange(event, SeatStatus.HELD, List.of("A:1:" + version), version, null);
  }

  private static Optional<StreamEvent> next(Subscription subscription, Duration timeout) {
    try {
      return subscription.next(timeout);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException(e);
    }
  }

  private static List<StreamEvent> drain(Subscription subscription) {
    List<StreamEvent> events = new ArrayList<>();
    for (Optional<StreamEvent> event = next(subscription, Duration.ZERO); event.isPresent(); event = next(subscription, Duration.ZERO)) {
      events.add(event.get());
    }
    return events;
  }

  private static List<Long> versions(List<StreamEvent> events) {
    return events.stream().filter(StreamEvent.Seats.class::isInstance).map(e -> ((StreamEvent.Seats) e).change().version()).toList();
  }

  @Test
  void deltasArriveInOrderAndOnlyForTheirEvent() {
    StreamHub hub = hub(10, 10, 16);
    Subscription a1 = hub.subscribe(EVENT_A, "u1", FAR);
    Subscription a2 = hub.subscribe(EVENT_A, "u2", FAR);
    Subscription b1 = hub.subscribe(EVENT_B, "u3", FAR);
    Subscription b2 = hub.subscribe(EVENT_B, "u4", FAR);

    hub.publish(change(EVENT_A, 1));
    hub.publish(change(EVENT_B, 10));
    hub.publish(change(EVENT_A, 2));
    hub.publish(change(EVENT_B, 11));
    hub.publish(change(EVENT_A, 3));

    assertThat(versions(drain(a1))).containsExactly(1L, 2L, 3L);
    assertThat(versions(drain(a2))).containsExactly(1L, 2L, 3L);
    assertThat(versions(drain(b1))).containsExactly(10L, 11L);
    assertThat(versions(drain(b2))).containsExactly(10L, 11L);
  }

  @Test
  void aSubscriberSeesOnlyWhatWasPublishedAfterItsRegistration() {
    StreamHub hub = hub(10, 10, 16);
    hub.publish(change(EVENT_A, 1));

    Subscription late = hub.subscribe(EVENT_A, "u1", FAR);
    hub.publish(change(EVENT_A, 2));

    assertThat(versions(drain(late))).containsExactly(2L);
  }

  @Test
  void publishingForAnEventNobodyWatchesChangesNothing() {
    StreamHub hub = hub(10, 10, 16);
    Subscription watcher = hub.subscribe(EVENT_A, "u1", FAR);

    hub.publish(change(EVENT_B, 1));

    assertThat(drain(watcher)).isEmpty();
    assertThat(hub.openCount()).isEqualTo(1);
  }

  @Test
  void aSlowSubscriberDoesNotBlockOrDelayTheOthers() {
    StreamHub hub = hub(10, 10, 64);
    Subscription slow = hub.subscribe(EVENT_A, "slow", FAR);
    Subscription fast = hub.subscribe(EVENT_A, "fast", FAR);
    List<Long> seenByFast = new ArrayList<>();

    assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
      for (long version = 1; version <= 1000; version++) {
        hub.publish(change(EVENT_A, version));
        next(fast, Duration.ZERO).ifPresent(event -> seenByFast.add(((StreamEvent.Seats) event).change().version()));
      }
    });

    assertThat(seenByFast).hasSize(1000).isSorted().first().isEqualTo(1L);
    assertThat(slow.closedBy()).contains(CloseReason.OVERFLOW);
    List<StreamEvent> slowEvents = drain(slow);
    assertThat(versions(slowEvents)).hasSize(64).first().isEqualTo(1L);
    assertThat(slowEvents.getLast()).isEqualTo(new StreamEvent.Resync(CloseReason.OVERFLOW));
    assertThat(fast.closedBy()).isEmpty();
    assertThat(hub.openCount()).isEqualTo(1);
  }

  @Test
  void capsReturnCapacityExceededForTotalAndPerUser() {
    StreamHub hub = hub(3, 2, 4);
    hub.subscribe(EVENT_A, "u1", FAR);
    hub.subscribe(EVENT_B, "u1", FAR);

    assertThatThrownBy(() -> hub.subscribe(EVENT_A, "u1", FAR)).isInstanceOf(CapacityExceededException.class);

    hub.subscribe(EVENT_A, "u2", FAR);
    assertThatThrownBy(() -> hub.subscribe(EVENT_A, "u3", FAR)).isInstanceOf(CapacityExceededException.class);
    assertThat(hub.openCount()).isEqualTo(3);
  }

  @Test
  void theDefaultLimitsAreTheOnesOfTheDesign() {
    StreamLimits defaults = StreamLimits.defaults();

    assertThat(defaults).isEqualTo(new StreamLimits(1000, 10, 64, Duration.ofSeconds(15)));
  }

  @Test
  void closingFreesTheSlot() {
    StreamHub hub = hub(2, 1, 4);
    Subscription first = hub.subscribe(EVENT_A, "u1", FAR);
    hub.subscribe(EVENT_A, "u2", FAR);
    assertThatThrownBy(() -> hub.subscribe(EVENT_A, "u1", FAR)).isInstanceOf(CapacityExceededException.class);
    assertThatThrownBy(() -> hub.subscribe(EVENT_A, "u3", FAR)).isInstanceOf(CapacityExceededException.class);

    first.close(CloseReason.CLIENT);

    assertThat(hub.subscribe(EVENT_A, "u1", FAR).eventId()).isEqualTo(EVENT_A);
    assertThat(hub.openCount()).isEqualTo(2);
  }

  @Test
  void anOverflowFreesTheSlotToo() {
    StreamHub hub = hub(1, 1, 2);
    Subscription slow = hub.subscribe(EVENT_A, "u1", FAR);

    hub.publish(change(EVENT_A, 1));
    hub.publish(change(EVENT_A, 2));
    hub.publish(change(EVENT_A, 3));

    assertThat(slow.closedBy()).contains(CloseReason.OVERFLOW);
    assertThat(hub.openCount()).isZero();
    assertThat(hub.subscribe(EVENT_A, "u1", FAR)).isNotSameAs(slow);
  }

  @Test
  void closedSubscriptionsAreForgottenByTheEventIndex() {
    StreamHub hub = hub(10, 10, 4);
    Subscription a1 = hub.subscribe(EVENT_A, "u1", FAR);
    Subscription a2 = hub.subscribe(EVENT_A, "u2", FAR);
    hub.subscribe(EVENT_B, "u3", FAR);
    assertThat(hub.watchers(EVENT_A)).isEqualTo(2);
    assertThat(hub.watchers(EVENT_B)).isEqualTo(1);

    a1.close(CloseReason.CLIENT);
    assertThat(hub.watchers(EVENT_A)).isEqualTo(1);

    a2.close(CloseReason.CLIENT);
    hub.closeAll(CloseReason.SHUTDOWN);
    assertThat(hub.watchers(EVENT_A)).isZero();
    assertThat(hub.watchers(EVENT_B)).isZero();
  }

  @Test
  void openCountMatches() {
    StreamHub hub = hub(10, 10, 4);
    assertThat(hub.openCount()).isZero();

    Subscription one = hub.subscribe(EVENT_A, "u1", FAR);
    Subscription two = hub.subscribe(EVENT_B, "u2", FAR);
    assertThat(hub.openCount()).isEqualTo(2);

    one.close(CloseReason.CLIENT);
    assertThat(hub.openCount()).isEqualTo(1);
    two.close(CloseReason.CLIENT);
    assertThat(hub.openCount()).isZero();
  }

  @Test
  void notReadyRefusesSubscribe() {
    StreamHub hub = new StreamHub(StreamLimits.defaults(), clock, closed::add);

    assertThatThrownBy(() -> hub.subscribe(EVENT_A, "u1", FAR)).isInstanceOf(NotReadyException.class);
    hub.setReady(true);
    assertThat(hub.subscribe(EVENT_A, "u1", FAR)).isNotNull();
  }

  @Test
  void notReadyRefusesSubscribeBeforeItLooksAtTheCaps() {
    StreamHub hub = hub(1, 1, 4);
    hub.subscribe(EVENT_A, "u1", FAR);
    hub.setReady(false);

    assertThatThrownBy(() -> hub.subscribe(EVENT_A, "u1", FAR)).isInstanceOf(NotReadyException.class);
  }

  @Test
  void setReadyFalseClosesAllWithRestartAndRefusesNewOnes() {
    StreamHub hub = hub(10, 10, 4);
    Subscription one = hub.subscribe(EVENT_A, "u1", FAR);
    Subscription two = hub.subscribe(EVENT_B, "u2", FAR);
    hub.publish(change(EVENT_A, 1));

    hub.setReady(false);

    assertThat(one.closedBy()).contains(CloseReason.RESTART);
    assertThat(two.closedBy()).contains(CloseReason.RESTART);
    assertThat(drain(one)).containsExactly(new StreamEvent.Seats(change(EVENT_A, 1)), new StreamEvent.Resync(CloseReason.RESTART));
    assertThat(hub.openCount()).isZero();
    assertThat(closed).extracting(StreamClosed::reason).containsExactly(CloseReason.RESTART, CloseReason.RESTART);
    assertThatThrownBy(() -> hub.subscribe(EVENT_A, "u1", FAR)).isInstanceOf(NotReadyException.class);

    hub.setReady(true);
    assertThat(hub.subscribe(EVENT_A, "u1", FAR)).isNotNull();
  }

  @Test
  void anExpiredSubscriptionFreesItsSlotAndReportsTokenExpired() {
    StreamHub hub = hub(1, 1, 4);
    Subscription subscription = hub.subscribe(EVENT_A, "u1", T0.plusSeconds(30));

    clock.advance(Duration.ofSeconds(31));

    assertThat(next(subscription, Duration.ZERO)).contains(new StreamEvent.Resync(CloseReason.TOKEN_EXPIRED));
    assertThat(hub.openCount()).isZero();
    assertThat(closed).extracting(StreamClosed::reason).containsExactly(CloseReason.TOKEN_EXPIRED);
  }

  @Test
  void closeAllIsIdempotentAndTheCloseCallbackFiresOncePerSubscription() {
    StreamHub hub = hub(10, 10, 4);
    List<Subscription> subscriptions = List.of(hub.subscribe(EVENT_A, "u1", FAR), hub.subscribe(EVENT_A, "u2", FAR), hub.subscribe(EVENT_B, "u3", FAR));

    hub.closeAll(CloseReason.SHUTDOWN);
    hub.closeAll(CloseReason.SHUTDOWN);
    hub.closeAll(CloseReason.RESTART);
    subscriptions.getFirst().close(CloseReason.CLIENT);

    assertThat(closed).hasSize(3);
    assertThat(closed).extracting(StreamClosed::reason).containsOnly(CloseReason.SHUTDOWN);
    assertThat(closed).extracting(StreamClosed::id).containsExactlyInAnyOrderElementsOf(subscriptions.stream().map(Subscription::id).toList());
    assertThat(hub.openCount()).isZero();
    assertThat(subscriptions).allSatisfy(s -> assertThat(s.closedBy()).contains(CloseReason.SHUTDOWN));
  }

  @Test
  void theCloseReportCarriesIdEventReasonSecondsSentAndOpenCountWithoutTheUser() {
    StreamHub hub = hub(10, 10, 8);
    Subscription watched = hub.subscribe(EVENT_A, "alice-sub", FAR);
    hub.subscribe(EVENT_B, "bob-sub", FAR);
    hub.publish(change(EVENT_A, 1));
    hub.publish(change(EVENT_A, 2));
    next(watched, Duration.ZERO);
    clock.advance(Duration.ofSeconds(42));

    watched.close(CloseReason.CLIENT);

    assertThat(closed).hasSize(1);
    StreamClosed report = closed.getFirst();
    assertThat(report.id()).isEqualTo(watched.id()).matches("[0-9a-f]{8}");
    assertThat(report.eventId()).isEqualTo(EVENT_A);
    assertThat(report.reason()).isEqualTo(CloseReason.CLIENT);
    assertThat(report.seconds()).isEqualTo(42);
    assertThat(report.sent()).isEqualTo(1);
    assertThat(report.open()).isEqualTo(1);
    assertThat(report.toString()).doesNotContain("alice-sub").doesNotContain("bob-sub");
  }

  @Test
  void streamIdsAreEightHexCharactersAndDistinct() {
    StreamHub hub = hub(100, 100, 4);
    Set<String> ids = new HashSet<>();

    for (int i = 0; i < 100; i++) {
      ids.add(hub.subscribe(EVENT_A, "u" + i, FAR).id());
    }

    assertThat(ids).hasSize(100).allMatch(id -> id.matches("[0-9a-f]{8}"));
  }

  @Test
  void theCloseCallbackRunsOutsideTheHubLock() throws Exception {
    AtomicReference<StreamHub> self = new AtomicReference<>();
    AtomicReference<Boolean> otherThreadGotThrough = new AtomicReference<>(false);
    StreamHub hub = new StreamHub(new StreamLimits(10, 10, 4, Duration.ofSeconds(15)), clock, report -> {
      try {
        CompletableFuture.runAsync(() -> {
          self.get().openCount();
          otherThreadGotThrough.set(true);
        }).get(3, TimeUnit.SECONDS);
      } catch (Exception e) {
        // the assertion below reports it
      }
    });
    self.set(hub);
    hub.setReady(true);
    Subscription subscription = hub.subscribe(EVENT_A, "u1", FAR);

    subscription.close(CloseReason.CLIENT);

    assertThat(otherThreadGotThrough.get()).as("another thread could use the hub while the close callback ran").isTrue();
  }

  @Test
  void limitsRefuseValuesThatCannotWork() {
    Duration heartbeat = Duration.ofSeconds(15);

    assertThatThrownBy(() -> new StreamLimits(0, 1, 1, heartbeat)).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> new StreamLimits(1, 0, 1, heartbeat)).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> new StreamLimits(1, 1, 0, heartbeat)).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> new StreamLimits(1, 1, 1, Duration.ZERO)).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> new StreamLimits(1, 1, 1, null)).isInstanceOf(NullPointerException.class);
  }
}
