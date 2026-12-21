package dev.ticketpool.messaging;

import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;

/** Vòng lặp nền gọi OutboxRelay; ngủ khi không có việc. start/stop được, để test mô phỏng chết và khởi động lại. */
public class OutboxRelayLoop implements SmartLifecycle {

  private static final Logger log = LoggerFactory.getLogger(OutboxRelayLoop.class);

  private final OutboxRelay relay;
  private final Duration idleDelay;
  private volatile Thread thread;

  public OutboxRelayLoop(OutboxRelay relay, Duration idleDelay) {
    this.relay = relay;
    this.idleDelay = idleDelay;
  }

  @Override
  public synchronized void start() {
    if (thread != null) {
      return;
    }
    thread = Thread.ofPlatform().name("outbox-relay").daemon().start(this::run);
  }

  @Override
  public synchronized void stop() {
    Thread t = thread;
    if (t == null) {
      return;
    }
    thread = null;
    t.interrupt();
    try {
      t.join(10_000);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }

  @Override
  public boolean isRunning() {
    return thread != null;
  }

  private void run() {
    while (!Thread.currentThread().isInterrupted()) {
      try {
        if (relay.relayOnce() == 0) {
          Thread.sleep(idleDelay.toMillis());
        }
      } catch (InterruptedException e) {
        return;
      } catch (RuntimeException e) {
        log.warn("Outbox relay tick failed: {}", e.toString());
        try {
          Thread.sleep(idleDelay.toMillis());
        } catch (InterruptedException ie) {
          return;
        }
      }
    }
  }
}
