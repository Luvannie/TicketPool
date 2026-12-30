package dev.ticketpool.notification.app;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

/** The state machine of one mail. Pure: it returns durations, the database clock turns them into times. N delays give N + 1 attempts. */
public record DeliveryPolicy(List<Duration> backoff) {

  public sealed interface ClaimDecision permits Attempt, GiveUp {}

  public sealed interface ResultDecision permits Sent, RetryAfter, GiveUp {}

  public record Attempt(int number) implements ClaimDecision {}

  public record Sent() implements ResultDecision {}

  public record RetryAfter(Duration delay, FailureCode code) implements ResultDecision {}

  public record GiveUp(FailureCode code) implements ClaimDecision, ResultDecision {}

  public DeliveryPolicy {
    backoff = List.copyOf(backoff);
    if (backoff.stream().anyMatch(delay -> !delay.isPositive())) {
      throw new IllegalArgumentException("Every backoff delay must be positive");
    }
  }

  public static DeliveryState initial(Optional<EmailAddress> recipient) {
    return recipient.isPresent() ? DeliveryState.PENDING : DeliveryState.NO_RECIPIENT;
  }

  public int maxAttempts() {
    return backoff.size() + 1;
  }

  public ClaimDecision onClaim(int attemptsMade) {
    return attemptsMade < maxAttempts() ? new Attempt(attemptsMade + 1) : new GiveUp(FailureCode.ATTEMPTS_EXHAUSTED);
  }

  public ResultDecision onResult(int attempt, SendResult result) {
    return switch (result) {
      case SendResult.Delivered _ -> new Sent();
      case SendResult.Refused(FailureCode code) ->
          attempt < maxAttempts() ? new RetryAfter(backoff.get(attempt - 1), code) : new GiveUp(code);
    };
  }
}
