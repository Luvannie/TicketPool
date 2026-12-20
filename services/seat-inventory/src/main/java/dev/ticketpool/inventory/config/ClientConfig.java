package dev.ticketpool.inventory.config;

import dev.ticketpool.inventory.app.CatalogClient;
import dev.ticketpool.inventory.app.InventoryProperties;
import dev.ticketpool.inventory.client.ClientConfigAccess;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ClientConfig {

  @Bean
  CatalogClient catalogClient(InventoryProperties properties) {
    return ClientConfigAccess.create(properties.catalogUrl(), properties);
  }
}
