package dev.ticketpool.realtime.web;

/** A token that passed verification but cannot bound a stream (no subject to count, no expiry to close at). */
final class UnusableTokenException extends RuntimeException {

  UnusableTokenException() {
    super("the token has no subject or no expiry", null, false, false);
  }
}
