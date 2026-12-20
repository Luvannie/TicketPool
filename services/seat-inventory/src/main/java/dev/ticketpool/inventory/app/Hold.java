package dev.ticketpool.inventory.app;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record Hold(UUID holdId, UUID eventId, String owner, List<String> seatKeys, HoldStatus status, Instant expiresAt) {}
