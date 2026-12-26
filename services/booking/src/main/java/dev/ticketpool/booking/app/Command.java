package dev.ticketpool.booking.app;

public sealed interface Command {

  record HoldSeats() implements Command {}

  record ChargePayment() implements Command {}

  record ConfirmSeats() implements Command {}

  record ReleaseSeats() implements Command {}

  record RefundPayment(String reason) implements Command {}
}
