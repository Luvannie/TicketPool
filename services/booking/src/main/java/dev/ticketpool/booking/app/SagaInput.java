package dev.ticketpool.booking.app;

import java.time.Instant;

public sealed interface SagaInput {

  record SeatsHeld(Instant holdExpiresAt) implements SagaInput {}

  record SeatsHoldFailed(String code) implements SagaInput {}

  record SeatsConfirmed() implements SagaInput {}

  record SeatsConfirmFailed(String code) implements SagaInput {}

  record SeatsReleased() implements SagaInput {}

  record SeatsReleaseFailed(String code) implements SagaInput {}

  record PaymentSucceeded() implements SagaInput {}

  record PaymentFailed(String code) implements SagaInput {}

  record PaymentRefunded() implements SagaInput {}

  record RefundFailed(String code) implements SagaInput {}

  record Cancel() implements SagaInput {}

  record Deadline() implements SagaInput {}
}
