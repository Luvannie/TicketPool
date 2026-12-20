package dev.ticketpool.inventory.app;

import java.util.UUID;

public record OpenSaleResult(UUID eventId, int seatsCreated, int seatsTotal) {}
