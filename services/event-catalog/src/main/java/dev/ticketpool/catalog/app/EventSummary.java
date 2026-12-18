package dev.ticketpool.catalog.app;

import java.time.Instant;
import java.util.UUID;

public record EventSummary(UUID id, String title, Instant startsAt, String venueName) {}
