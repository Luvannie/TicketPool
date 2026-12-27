package dev.ticketpool.realtime.app;

import dev.ticketpool.realtime.app.StreamEvent.CloseReason;
import java.util.UUID;

public record StreamClosed(String id, UUID eventId, CloseReason reason, long seconds, long sent, int open) {}
