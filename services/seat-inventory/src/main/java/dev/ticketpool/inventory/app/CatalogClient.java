package dev.ticketpool.inventory.app;

import java.util.UUID;

/** Cổng ra tới event-catalog; cài đặt HTTP nằm ở package client. */
public interface CatalogClient {
  CatalogLayout layout(UUID eventId, String bearerToken);
}
