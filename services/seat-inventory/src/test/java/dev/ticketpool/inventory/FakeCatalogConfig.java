package dev.ticketpool.inventory;

import dev.ticketpool.inventory.app.CatalogClient;
import dev.ticketpool.inventory.app.CatalogEventNotFoundException;
import dev.ticketpool.inventory.app.CatalogLayout;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@TestConfiguration(proxyBeanMethods = false)
class FakeCatalogConfig {

  static class FakeCatalogClient implements CatalogClient {
    final Map<UUID, CatalogLayout> layouts = new ConcurrentHashMap<>();
    volatile String lastToken;
    volatile RuntimeException failure;

    @Override
    public CatalogLayout layout(UUID eventId, String bearerToken) {
      lastToken = bearerToken;
      if (failure != null) {
        throw failure;
      }
      CatalogLayout layout = layouts.get(eventId);
      if (layout == null) {
        throw new CatalogEventNotFoundException();
      }
      return layout;
    }
  }

  @Bean
  @Primary
  FakeCatalogClient fakeCatalogClient() {
    return new FakeCatalogClient();
  }
}
