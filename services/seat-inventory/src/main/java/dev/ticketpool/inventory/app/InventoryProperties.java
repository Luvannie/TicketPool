package dev.ticketpool.inventory.app;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("inventory")
public record InventoryProperties(String catalogUrl, Duration holdTtl, int maxSeatsPerHold, Duration catalogTimeout) {}
