package dev.ticketpool.notification.app;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ticketpool.notification.TestProperties;
import java.time.Duration;
import java.util.function.BiFunction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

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

  /** The mail library takes 0 for "wait for ever": a read that never ends is counted as nothing by longestSend, and the lease and the shutdown phase are sized from it. */
  @ParameterizedTest
  @ValueSource(strings = {"connect", "read", "write"})
  void aTimeoutBelowOneMillisecondIsRefused(String which) {
    Duration five = Duration.ofSeconds(5);
    BiFunction<String, Duration, Object> with = (name, value) -> TestProperties.timeouts(
        name.equals("connect") ? value : five, name.equals("read") ? value : five, name.equals("write") ? value : five);

    assertThatCode(() -> with.apply(which, Duration.ofMillis(1))).as("one millisecond is a timeout").doesNotThrowAnyException();
    for (Duration below : new Duration[] {Duration.ZERO, Duration.ofNanos(500_000), Duration.ofSeconds(-1)}) {
      assertThatThrownBy(() -> with.apply(which, below)).as(which + " timeout of " + below).isInstanceOf(IllegalArgumentException.class)
          .hasMessageContaining("notification.mail." + which + "-timeout");
    }
  }
}
