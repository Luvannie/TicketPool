package dev.ticketpool.notification.app;

import java.util.Optional;

public record ConfirmedBooking(Ticket ticket, String owner, Optional<EmailAddress> recipient) {}
