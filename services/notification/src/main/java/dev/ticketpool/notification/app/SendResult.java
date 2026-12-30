package dev.ticketpool.notification.app;

public sealed interface SendResult {

  record Delivered() implements SendResult {}

  record Refused(FailureCode code) implements SendResult {}
}
