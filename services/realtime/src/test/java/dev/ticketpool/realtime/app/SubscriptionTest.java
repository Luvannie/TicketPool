package dev.ticketpool.realtime.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import dev.ticketpool.realtime.app.StreamEvent.CloseReason;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicReference;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

@Timeout(30)
class SubscriptionTest {

  private static final UUID EVENT = UUID.fromString("e0000000-0000-4000-8000-000000000001");
  private static final Instant T0 = Instant.parse("2026-12-27T10:00:00Z");
  private static final Instant FAR = T0.plus(Duration.ofDays(1));
  private static final Duration SHORT = Duration.ofMillis(20);

  private final MutableClock clock = new MutableClock(T0);
  private final List<Subscription> closed = new CopyOnWriteArrayList<>();

  private Subscription subscription(int capacity, Instant expiresAt) {
    return new Subscription(EVENT, "0000000a", capacity, expiresAt, clock, closed::add);
  }

  private static StreamEvent delta(long version) {
    return new StreamEvent.Seats(new SeatChange(EVENT, SeatStatus.HELD, List.of("A:1:" + version), version, null));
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

  @Test
  void itsEventAndIdAreTheOnesItWasCreatedWith() {
    Subscription subscription = subscription(3, FAR);

    assertThat(subscription.eventId()).isEqualTo(EVENT);
    assertThat(subscription.id()).isEqualTo("0000000a");
    assertThat(subscription.closedBy()).isEmpty();
  }

  @Test
  void deltasComeOutInTheOrderTheyWentIn() {
    Subscription subscription = subscription(3, FAR);

    assertThat(subscription.offer(delta(1))).isTrue();
    assertThat(subscription.offer(delta(2))).isTrue();
    assertThat(subscription.offer(delta(3))).isTrue();

    assertThat(drain(subscription)).containsExactly(delta(1), delta(2), delta(3));
    assertThat(subscription.closedBy()).isEmpty();
  }

  @Test
  void nextGivesUpAfterTheTimeoutWhileTheSubscriptionIsOpen() {
    Subscription subscription = subscription(3, FAR);

    assertThat(next(subscription, SHORT)).isEmpty();
    assertThat(subscription.closedBy()).isEmpty();
  }

  @Test
  void aFullQueueClosesTheConnectionWithOverflowAndNeverDropsASingleDelta() {
    Subscription subscription = subscription(3, FAR);

    assertThat(subscription.offer(delta(1))).isTrue();
    assertThat(subscription.offer(delta(2))).isTrue();
    assertThat(subscription.offer(delta(3))).isTrue();
    assertThat(subscription.offer(delta(4))).isFalse();

    assertThat(subscription.closedBy()).contains(CloseReason.OVERFLOW);
    assertThat(drain(subscription)).containsExactly(delta(1), delta(2), delta(3), new StreamEvent.Resync(CloseReason.OVERFLOW));
    assertThat(closed).containsExactly(subscription);
  }

  @Test
  void queuedDeltasAreReadBeforeTheResyncAndTheResyncComesOnlyOnce() {
    Subscription subscription = subscription(5, FAR);
    subscription.offer(delta(1));
    subscription.offer(delta(2));

    subscription.close(CloseReason.RESTART);

    assertThat(next(subscription, SHORT)).contains(delta(1));
    assertThat(next(subscription, SHORT)).contains(delta(2));
    assertThat(next(subscription, SHORT)).contains(new StreamEvent.Resync(CloseReason.RESTART));
    assertThat(next(subscription, SHORT)).isEmpty();
    assertThat(next(subscription, Duration.ofSeconds(30))).isEmpty();
    assertThat(subscription.closedBy()).contains(CloseReason.RESTART);
  }

  @Test
  void anEmptyNextIsOnlyATimeoutSoACloseRightAfterItStillDeliversTheResync() {
    Subscription subscription = subscription(3, FAR);
    assertThat(next(subscription, SHORT)).isEmpty();

    subscription.offer(delta(1));
    subscription.close(CloseReason.RESTART);

    assertThat(subscription.closedBy()).contains(CloseReason.RESTART);
    assertThat(next(subscription, Duration.ZERO)).contains(delta(1));
    assertThat(next(subscription, Duration.ZERO)).contains(new StreamEvent.Resync(CloseReason.RESTART));
    assertThat(next(subscription, Duration.ZERO)).isEmpty();
  }

  @Test
  void offerAfterCloseReturnsFalseAndTheFirstReasonStays() {
    Subscription subscription = subscription(3, FAR);

    subscription.close(CloseReason.SHUTDOWN);

    assertThat(subscription.offer(delta(1))).isFalse();
    subscription.close(CloseReason.CLIENT);
    assertThat(subscription.closedBy()).contains(CloseReason.SHUTDOWN);
    assertThat(drain(subscription)).containsExactly(new StreamEvent.Resync(CloseReason.SHUTDOWN));
  }

  @Test
  void closingTwiceCallsTheCallbackOnce() {
    Subscription subscription = subscription(2, FAR);

    subscription.close(CloseReason.CLIENT);
    subscription.close(CloseReason.CLIENT);
    subscription.offer(delta(1));

    assertThat(closed).containsExactly(subscription);
  }

  @Test
  void closeWakesANextThatIsBlockedForLong() throws Exception {
    Subscription subscription = subscription(3, FAR);
    AtomicReference<Optional<StreamEvent>> result = new AtomicReference<>();
    Thread reader = Thread.ofPlatform().start(() -> result.set(next(subscription, Duration.ofSeconds(60))));
    Awaitility.await().atMost(Duration.ofSeconds(5)).until(() -> reader.getState() == Thread.State.TIMED_WAITING);

    subscription.close(CloseReason.CLIENT);

    reader.join(Duration.ofSeconds(5));
    assertThat(reader.isAlive()).isFalse();
    assertThat(result.get()).contains(new StreamEvent.Resync(CloseReason.CLIENT));
  }

  @Test
  void anOfferWakesANextThatIsBlockedForLong() throws Exception {
    Subscription subscription = subscription(3, FAR);
    AtomicReference<Optional<StreamEvent>> result = new AtomicReference<>();
    Thread reader = Thread.ofPlatform().start(() -> result.set(next(subscription, Duration.ofSeconds(60))));
    Awaitility.await().atMost(Duration.ofSeconds(5)).until(() -> reader.getState() == Thread.State.TIMED_WAITING);

    subscription.offer(delta(7));

    reader.join(Duration.ofSeconds(5));
    assertThat(reader.isAlive()).isFalse();
    assertThat(result.get()).contains(delta(7));
  }

  @Test
  void expiresAtYieldsResyncTokenExpiredOncePassed() {
    Subscription subscription = subscription(3, T0.plusSeconds(10));
    subscription.offer(delta(1));

    clock.advance(Duration.ofSeconds(9));
    assertThat(next(subscription, SHORT)).contains(delta(1));
    assertThat(next(subscription, SHORT)).isEmpty();
    assertThat(subscription.closedBy()).isEmpty();

    clock.advance(Duration.ofSeconds(1));
    assertThat(next(subscription, SHORT)).contains(new StreamEvent.Resync(CloseReason.TOKEN_EXPIRED));
    assertThat(subscription.closedBy()).contains(CloseReason.TOKEN_EXPIRED);
    assertThat(closed).containsExactly(subscription);
  }

  @Test
  void aBusyStreamExpiresTooAndItsQueuedDeltasStillComeFirst() {
    Subscription subscription = subscription(5, T0.plusSeconds(10));
    subscription.offer(delta(1));
    subscription.offer(delta(2));

    clock.advance(Duration.ofSeconds(11));

    assertThat(drain(subscription)).containsExactly(delta(1), delta(2), new StreamEvent.Resync(CloseReason.TOKEN_EXPIRED));
    assertThat(subscription.offer(delta(3))).isFalse();
  }

  @Test
  void theWaitIsCappedByExpiresAtSoABlockedNextEndsWhenTheTokenDoes() {
    Subscription subscription = new Subscription(EVENT, "0000000b", 3, Instant.now().plusMillis(300), InstantSource.system(), closed::add);

    Optional<StreamEvent> result = assertTimeoutPreemptively(Duration.ofSeconds(10), () -> subscription.next(Duration.ofSeconds(60)));

    assertThat(result).contains(new StreamEvent.Resync(CloseReason.TOKEN_EXPIRED));
    assertThat(subscription.closedBy()).contains(CloseReason.TOKEN_EXPIRED);
  }

  @Test
  void anExpiryAtTheEndOfTimeIsNeitherAnOverflowNorAnImmediateExpiry() {
    Subscription subscription = subscription(3, Instant.MAX);

    assertThat(next(subscription, SHORT)).isEmpty();
    assertThat(subscription.closedBy()).isEmpty();
  }

  @Test
  void aNegativeTimeoutIsAPoll() {
    Subscription subscription = subscription(3, FAR);
    subscription.offer(delta(1));

    assertThat(next(subscription, Duration.ofSeconds(-5))).contains(delta(1));
    assertThat(next(subscription, Duration.ofSeconds(-5))).isEmpty();
  }

  @Test
  void theCloseCallbackRunsOutsideTheSubscriptionLock() {
    AtomicReference<Subscription> self = new AtomicReference<>();
    AtomicReference<Boolean> offerCompleted = new AtomicReference<>(false);
    Subscription subscription = new Subscription(EVENT, "0000000c", 3, FAR, clock, closedOne -> {
      Thread other = Thread.ofPlatform().start(() -> {
        self.get().offer(delta(1));
        offerCompleted.set(true);
      });
      try {
        other.join(Duration.ofSeconds(3));
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
      }
    });
    self.set(subscription);

    subscription.close(CloseReason.CLIENT);

    assertThat(offerCompleted.get()).as("another thread could take the subscription lock while the callback ran").isTrue();
  }

  @Test
  void sentCountsTheEventsHandedOut() {
    Subscription subscription = subscription(5, FAR);
    subscription.offer(delta(1));
    subscription.offer(delta(2));
    next(subscription, SHORT);

    assertThat(subscription.sent()).isEqualTo(1);
    subscription.close(CloseReason.CLIENT);
    drain(subscription);
    assertThat(subscription.sent()).isEqualTo(3);
  }
}
