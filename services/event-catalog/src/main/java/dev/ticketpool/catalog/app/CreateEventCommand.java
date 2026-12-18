package dev.ticketpool.catalog.app;

import java.time.Instant;
import java.util.UUID;

public record CreateEventCommand(String title, Instant startsAt, UUID venueId) {}
