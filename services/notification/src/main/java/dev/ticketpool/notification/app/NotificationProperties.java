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
      Duration connectTimeout, Duration readTimeout, Duration writeTimeout) {}

  public NotificationProperties {
    Duration longestSend = mail.connectTimeout().plus(mail.writeTimeout()).plus(mail.readTimeout().multipliedBy(READS_PER_MAIL));
    if (delivery.lease().compareTo(longestSend) <= 0) {
      throw new IllegalArgumentException("notification.delivery.lease must be longer than one SMTP conversation: " + longestSend);
    }
    if (mail.failEveryNth() < 1) {
      throw new IllegalArgumentException("notification.mail.fail-every-nth must be at least 1");
    }
  }
}
