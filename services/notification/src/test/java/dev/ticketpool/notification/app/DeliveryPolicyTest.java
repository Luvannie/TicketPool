package dev.ticketpool.notification.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ticketpool.notification.app.DeliveryPolicy.Attempt;
import dev.ticketpool.notification.app.DeliveryPolicy.GiveUp;
import dev.ticketpool.notification.app.DeliveryPolicy.RetryAfter;
import dev.ticketpool.notification.app.DeliveryPolicy.Sent;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class DeliveryPolicyTest {

  private static final DeliveryPolicy POLICY = new DeliveryPolicy(List.of(
      Duration.ofSeconds(1), Duration.ofSeconds(5), Duration.ofSeconds(30), Duration.ofMinutes(2), Duration.ofMinutes(10)));
  private static final SendResult TIMEOUT = new SendResult.Refused(FailureCode.SMTP_TIMEOUT);

  @Test
  void aBookingWithAnAddressStartsPendingAndOneWithoutEndsAtOnceAsNoRecipient() {
    assertThat(DeliveryPolicy.initial(Optional.of(new EmailAddress("alice@example.test")))).isEqualTo(DeliveryState.PENDING);
    assertThat(DeliveryPolicy.initial(Optional.empty())).isEqualTo(DeliveryState.NO_RECIPIENT);
  }

  @ParameterizedTest(name = "failure of attempt {0} waits {1} s")
  @CsvSource({"1,1", "2,5", "3,30", "4,120", "5,600"})
  void theFirstFiveFailuresWaitTheirOwnDelay(int attempt, long seconds) {
    assertThat(POLICY.onResult(attempt, TIMEOUT)).isEqualTo(new RetryAfter(Duration.ofSeconds(seconds), FailureCode.SMTP_TIMEOUT));
  }

  @Test
  void theSixthFailureIsTheLast() {
    assertThat(POLICY.maxAttempts()).isEqualTo(6);
    assertThat(POLICY.onResult(6, TIMEOUT)).isEqualTo(new GiveUp(FailureCode.SMTP_TIMEOUT));
  }

  @ParameterizedTest
  @ValueSource(ints = {1, 6})
  void aDeliveredMailIsSentOnAnyAttempt(int attempt) {
    assertThat(POLICY.onResult(attempt, new SendResult.Delivered())).isEqualTo(new Sent());
  }

  @Test
  void aClaimNumbersTheAttemptAndNeverAllowsASeventh() {
    assertThat(POLICY.onClaim(0)).isEqualTo(new Attempt(1));
    assertThat(POLICY.onClaim(5)).isEqualTo(new Attempt(6));
    assertThat(POLICY.onClaim(6)).isEqualTo(new GiveUp(FailureCode.ATTEMPTS_EXHAUSTED));
  }

  @Test
  void aDelayMustBePositive() {
    assertThatThrownBy(() -> new DeliveryPolicy(List.of(Duration.ZERO))).isInstanceOf(IllegalArgumentException.class);
  }
}
