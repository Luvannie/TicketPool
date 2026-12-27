package dev.ticketpool.realtime.app;

import dev.ticketpool.realtime.app.StreamEvent.CloseReason;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.ArrayDeque;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Consumer;

public final class Subscription {

  private static final Duration LONGEST_WAIT = Duration.ofNanos(Long.MAX_VALUE);

  private final UUID eventId;
  private final String id;
  private final int capacity;
  private final Instant expiresAt;
  private final InstantSource clock;
  private final Instant openedAt;
  private final Consumer<Subscription> onClosed;

  private final ReentrantLock lock = new ReentrantLock();
  private final Condition changed = lock.newCondition();
  private final ArrayDeque<StreamEvent> queue = new ArrayDeque<>();
  private CloseReason closedBy;
  private boolean resyncDelivered;
  private long sent;

  Subscription(UUID eventId, String id, int capacity, Instant expiresAt, InstantSource clock, Consumer<Subscription> onClosed) {
    this.eventId = eventId;
    this.id = id;
    this.capacity = capacity;
    this.expiresAt = expiresAt;
    this.clock = clock;
    this.openedAt = clock.instant();
    this.onClosed = onClosed;
  }

  public UUID eventId() {
    return eventId;
  }

  public String id() {
    return id;
  }

  Instant openedAt() {
    return openedAt;
  }

  long sent() {
    lock.lock();
    try {
      return sent;
    } finally {
      lock.unlock();
    }
  }

  public Optional<CloseReason> closedBy() {
    lock.lock();
    try {
      return Optional.ofNullable(closedBy);
    } finally {
      lock.unlock();
    }
  }

  public boolean offer(StreamEvent event) {
    lock.lock();
    try {
      if (closedBy != null) {
        return false;
      }
      if (queue.size() < capacity) {
        queue.addLast(event);
        changed.signalAll();
        return true;
      }
      markClosed(CloseReason.OVERFLOW);
    } finally {
      lock.unlock();
    }
    onClosed.accept(this);
    return false;
  }

  public void close(CloseReason reason) {
    lock.lock();
    try {
      if (!markClosed(reason)) {
        return;
      }
    } finally {
      lock.unlock();
    }
    onClosed.accept(this);
  }

  public Optional<StreamEvent> next(Duration timeout) throws InterruptedException {
    long remaining = nanos(timeout);
    while (true) {
      closeIfExpired();
      lock.lockInterruptibly();
      try {
        StreamEvent head = queue.pollFirst();
        if (head != null) {
          sent++;
          return Optional.of(head);
        }
        if (closedBy != null) {
          if (resyncDelivered) {
            return Optional.empty();
          }
          resyncDelivered = true;
          sent++;
          return Optional.of(new StreamEvent.Resync(closedBy));
        }
        if (remaining <= 0) {
          return Optional.empty();
        }
        long wait = Math.min(remaining, nanosUntilExpiry());
        long left = changed.awaitNanos(wait);
        remaining -= wait - left;
      } finally {
        lock.unlock();
      }
    }
  }

  private boolean markClosed(CloseReason reason) {
    if (closedBy != null) {
      return false;
    }
    closedBy = reason;
    changed.signalAll();
    return true;
  }

  private void closeIfExpired() {
    if (!clock.instant().isBefore(expiresAt)) {
      close(CloseReason.TOKEN_EXPIRED);
    }
  }

  private long nanosUntilExpiry() {
    return nanos(Duration.between(clock.instant(), expiresAt));
  }

  private static long nanos(Duration duration) {
    if (duration.isNegative()) {
      return 0;
    }
    return duration.compareTo(LONGEST_WAIT) >= 0 ? Long.MAX_VALUE : duration.toNanos();
  }
}
