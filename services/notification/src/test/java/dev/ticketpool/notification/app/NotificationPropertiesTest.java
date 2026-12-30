package dev.ticketpool.notification.app;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ticketpool.notification.TestProperties;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class NotificationPropertiesTest {

  /** A lease shorter than one send would let a second instance send the same mail while the first is still busy. */
  @Test
  void theLeaseMustOutliveOneSmtpConversation() {
    Duration five = Duration.ofSeconds(5);
    assertThatCode(() -> TestProperties.delivery(Duration.ofSeconds(61), five, five)).doesNotThrowAnyException();
    assertThatThrownBy(() -> TestProperties.delivery(Duration.ofSeconds(60), five, five)).isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> TestProperties.delivery(Duration.ofMinutes(2), five, Duration.ofSeconds(30))).as("a longer read timeout needs a longer lease")
        .isInstanceOf(IllegalArgumentException.class);
  }
}
