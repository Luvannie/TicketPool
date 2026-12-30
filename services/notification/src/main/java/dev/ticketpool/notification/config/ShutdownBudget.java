package dev.ticketpool.notification.config;

import dev.ticketpool.notification.app.NotificationProperties;
import java.time.Duration;
import org.springframework.boot.autoconfigure.context.LifecycleProperties;
import org.springframework.context.annotation.Configuration;

/** The job finishes the mail in flight when the context closes and Spring waits for it for one shutdown phase: the phase has to hold the longest send and the time to record it. */
@Configuration(proxyBeanMethods = false)
class ShutdownBudget {

  private static final Duration RECORD_MARGIN = Duration.ofSeconds(10);

  ShutdownBudget(NotificationProperties properties, LifecycleProperties lifecycle) {
    Duration needed = properties.mail().longestSend().plus(RECORD_MARGIN);
    Duration phase = lifecycle.getTimeoutPerShutdownPhase();
    if (needed.compareTo(phase) > 0) {
      throw new IllegalStateException("spring.lifecycle.timeout-per-shutdown-phase is " + phase + ", shorter than the longest SMTP conversation plus " + RECORD_MARGIN + ": " + needed);
    }
  }
}
