package dev.ticketpool.catalog.app;

import java.time.Instant;
import java.util.UUID;

public record EventDetail(UUID id, String title, Instant startsAt, VenueRef venue) {}
