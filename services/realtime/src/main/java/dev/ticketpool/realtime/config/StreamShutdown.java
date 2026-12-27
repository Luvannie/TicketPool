package dev.ticketpool.realtime.config;

import dev.ticketpool.realtime.app.StreamEvent.CloseReason;
import dev.ticketpool.realtime.app.StreamHub;
import org.springframework.context.SmartLifecycle;

/**
 * Tells every open stream SHUTDOWN and refuses new ones, before the web server's graceful phase: that phase waits for in-flight requests and a stream
 * never ends on its own. Lifecycles stop from the highest phase down; the graceful phase is SmartLifecycle.DEFAULT_PHASE - 1024 and the fact consumer
 * (phase 0) stops after the web server, so this runs first of the three.
 */
final class StreamShutdown implements SmartLifecycle {

  static final int PHASE = SmartLifecycle.DEFAULT_PHASE - 512;

  private final StreamHub hub;
  private volatile boolean running;

  StreamShutdown(StreamHub hub) {
    this.hub = hub;
  }

  @Override
  public void start() {
    running = true;
  }

  @Override
  public void stop() {
    running = false;
    hub.closeAll(CloseReason.SHUTDOWN);
    hub.setReady(false);
  }

  @Override
  public boolean isRunning() {
    return running;
  }

  @Override
  public int getPhase() {
    return PHASE;
  }
}
