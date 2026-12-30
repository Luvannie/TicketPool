package dev.ticketpool.notification.config;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ticketpool.notification.TestProperties;
import dev.ticketpool.notification.app.NotificationProperties;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.context.LifecycleAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

/** The longest send of the shipped timeouts is 310 s. Spring waits for the job in one shutdown phase, and the phase must also hold the 10 s that the job needs to record the result. */
class ShutdownBudgetTest {

  private static final String PHASE = "spring.lifecycle.timeout-per-shutdown-phase=";

  private final ApplicationContextRunner runner = new ApplicationContextRunner()
      .withConfiguration(AutoConfigurations.of(LifecycleAutoConfiguration.class))
      .withUserConfiguration(ShutdownBudget.class);

  private ApplicationContextRunner shipped() {
    return runner.withBean(NotificationProperties.class, TestProperties::defaults);
  }

  @Test
  void aPhaseOfExactlyTheLongestSendPlusTenSecondsIsEnough() {
    assertThat(TestProperties.defaults().mail().longestSend()).isEqualTo(Duration.ofSeconds(310));
    shipped().withPropertyValues(PHASE + "320s").run(context -> assertThat(context).hasNotFailed());
    shipped().withPropertyValues(PHASE + "PT5M20S").run(context -> assertThat(context).hasNotFailed());
    shipped().withPropertyValues(PHASE + "10m").run(context -> assertThat(context).hasNotFailed());
  }

  @Test
  void aShorterPhaseRefusesToStartAndSaysWhichNumberToChange() {
    shipped().withPropertyValues(PHASE + "319999ms").run(context -> {
      assertThat(context).hasFailed();
      assertThat(rootMessage(context.getStartupFailure())).contains("spring.lifecycle.timeout-per-shutdown-phase", "PT5M19.999S", "PT5M20S");
    });
    shipped().withPropertyValues(PHASE + "60s").run(context -> assertThat(context).hasFailed());
  }

  /** Spring's own default of 30 s applies without the property, and is too short for a send of 310 s. */
  @Test
  void noPropertyIsSpringsDefaultOfThirtySeconds() {
    shipped().run(context -> assertThat(context).hasFailed());
    runner.withBean(NotificationProperties.class, () -> TestProperties.timeouts(Duration.ofSeconds(1), Duration.ofSeconds(1), Duration.ofSeconds(1)))
        .run(context -> assertThat(context).as("longest send 12 s plus 10 s fits in 30 s").hasNotFailed());
  }

  private static String rootMessage(Throwable failure) {
    Throwable root = failure;
    while (root.getCause() != null) {
      root = root.getCause();
    }
    return root.getMessage();
  }
}
