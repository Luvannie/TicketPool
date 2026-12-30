package dev.ticketpool.notification.app;

/** All that is stored or logged about a failed mail. Never the text of an exception: it can hold the address. */
public enum FailureCode { INJECTED, SMTP_UNREACHABLE, SMTP_TIMEOUT, SMTP_REJECTED, INTERNAL, ATTEMPTS_EXHAUSTED }
