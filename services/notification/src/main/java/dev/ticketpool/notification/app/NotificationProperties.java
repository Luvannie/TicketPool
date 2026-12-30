package dev.ticketpool.notification.app;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("notification")
public record NotificationProperties(Delivery delivery, Mail mail) {

  /** Greeting, EHLO, MAIL, RCPT, DATA, end of data, QUIT, with room to spare: each may use the whole read timeout. */
  private static final int READS_PER_MAIL = 10;

  public enum FailMode { NONE, ALWAYS, EVERY_NTH }

  public record Delivery(boolean enabled, Duration interval, Duration lease, List<Duration> backoff) {}

  public record Mail(String from, FailMode failMode, int failEveryNth, String smtpHost, int smtpPort,
      Duration connectTimeout, Duration readTimeout, Duration writeTimeout) {

    /** For a server that goes silent; one that drips bytes is not bounded. */
    public Duration longestSend() {
      return connectTimeout.plus(writeTimeout).plus(readTimeout.multipliedBy(READS_PER_MAIL));
    }
  }

  public NotificationProperties {
    if (delivery.lease().compareTo(mail.longestSend()) <= 0) {
      throw new IllegalArgumentException("notification.delivery.lease must be longer than one SMTP conversation: " + mail.longestSend());
    }
    if (mail.failEveryNth() < 1) {
      throw new IllegalArgumentException("notification.mail.fail-every-nth must be at least 1");
    }
  }
}
