package dev.ticketpool.notification;

import dev.ticketpool.notification.app.NotificationProperties;
import dev.ticketpool.notification.app.NotificationProperties.FailMode;
import java.time.Duration;
import java.util.List;

public final class TestProperties {

  private TestProperties() {}

  public static NotificationProperties delivery(Duration lease, Duration connect, Duration read) {
    return new NotificationProperties(
        new NotificationProperties.Delivery(false, Duration.ofMillis(500), lease, List.of(Duration.ofSeconds(1), Duration.ofSeconds(5),
            Duration.ofSeconds(30), Duration.ofMinutes(2), Duration.ofMinutes(10))),
        new NotificationProperties.Mail("no-reply@ticketpool.example.test", FailMode.NONE, 3, "", 1025, connect, read, connect));
  }

  public static NotificationProperties timeouts(Duration connect, Duration read, Duration write) {
    NotificationProperties base = defaults();
    return new NotificationProperties(base.delivery(), new NotificationProperties.Mail(base.mail().from(), FailMode.NONE, 3, "", 1025, connect, read, write));
  }

  public static NotificationProperties defaults() {
    return delivery(Duration.ofMinutes(6), Duration.ofSeconds(5), Duration.ofSeconds(30));
  }

  /** Short timeouts, so a silent server is noticed in a test. */
  public static NotificationProperties smtp(String host, int port) {
    NotificationProperties base = defaults();
    return new NotificationProperties(base.delivery(), new NotificationProperties.Mail(base.mail().from(), FailMode.NONE, 3, host, port,
        Duration.ofMillis(500), Duration.ofMillis(500), Duration.ofMillis(500)));
  }
}
