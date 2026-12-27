package dev.ticketpool.realtime.app;

import dev.ticketpool.realtime.app.StreamEvent.CloseReason;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Consumer;

public final class StreamHub {

  private final StreamLimits limits;
  private final InstantSource clock;
  private final Consumer<StreamClosed> onClosed;

  private final ReentrantLock lock = new ReentrantLock();
  private final Map<Subscription, String> userOf = new HashMap<>();
  private final Map<String, Integer> openPerUser = new HashMap<>();
  private final ConcurrentHashMap<UUID, CopyOnWriteArraySet<Subscription>> byEvent = new ConcurrentHashMap<>();
  private boolean ready;
  private long sequence;

  public StreamHub(StreamLimits limits, InstantSource clock, Consumer<StreamClosed> onClosed) {
    this.limits = limits;
    this.clock = clock;
    this.onClosed = onClosed;
  }

  public Subscription subscribe(UUID eventId, String userKey, Instant expiresAt) {
    Objects.requireNonNull(eventId, "eventId");
    Objects.requireNonNull(userKey, "userKey");
    Objects.requireNonNull(expiresAt, "expiresAt");
    lock.lock();
    try {
      if (!ready) {
        throw new NotReadyException();
      }
      if (userOf.size() >= limits.maxStreams()) {
        throw new CapacityExceededException("too many open streams");
      }
      if (openPerUser.getOrDefault(userKey, 0) >= limits.maxPerUser()) {
        throw new CapacityExceededException("too many open streams for one user");
      }
      Subscription subscription = new Subscription(eventId, String.format("%08x", ++sequence), limits.queueCapacity(), expiresAt, clock, this::removed);
      userOf.put(subscription, userKey);
      openPerUser.merge(userKey, 1, Integer::sum);
      byEvent.computeIfAbsent(eventId, id -> new CopyOnWriteArraySet<>()).add(subscription);
      return subscription;
    } finally {
      lock.unlock();
    }
  }

  public void publish(SeatChange change) {
    Set<Subscription> subscribers = byEvent.get(change.eventId());
    if (subscribers == null) {
      return;
    }
    StreamEvent event = new StreamEvent.Seats(change);
    for (Subscription subscription : subscribers) {
      subscription.offer(event);
    }
  }

  public void closeAll(CloseReason reason) {
    registered().forEach(subscription -> subscription.close(reason));
  }

  public void setReady(boolean ready) {
    List<Subscription> toClose = List.of();
    lock.lock();
    try {
      this.ready = ready;
      if (!ready) {
        toClose = List.copyOf(userOf.keySet());
      }
    } finally {
      lock.unlock();
    }
    toClose.forEach(subscription -> subscription.close(CloseReason.RESTART));
  }

  public int openCount() {
    lock.lock();
    try {
      return userOf.size();
    } finally {
      lock.unlock();
    }
  }

  int watchers(UUID eventId) {
    Set<Subscription> subscribers = byEvent.get(eventId);
    return subscribers == null ? 0 : subscribers.size();
  }

  private List<Subscription> registered() {
    lock.lock();
    try {
      return List.copyOf(userOf.keySet());
    } finally {
      lock.unlock();
    }
  }

  private void removed(Subscription subscription) {
    int open;
    lock.lock();
    try {
      String userKey = userOf.remove(subscription);
      openPerUser.computeIfPresent(userKey, (key, count) -> count == 1 ? null : count - 1);
      byEvent.computeIfPresent(subscription.eventId(), (id, subscribers) -> {
        subscribers.remove(subscription);
        return subscribers.isEmpty() ? null : subscribers;
      });
      open = userOf.size();
    } finally {
      lock.unlock();
    }
    onClosed.accept(new StreamClosed(subscription.id(), subscription.eventId(), subscription.closedBy().orElseThrow(),
        Duration.between(subscription.openedAt(), clock.instant()).toSeconds(), subscription.sent(), open));
  }
}
