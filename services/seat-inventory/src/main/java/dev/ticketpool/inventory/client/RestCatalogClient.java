package dev.ticketpool.inventory.client;

import dev.ticketpool.inventory.app.CatalogClient;
import dev.ticketpool.inventory.app.CatalogEventNotFoundException;
import dev.ticketpool.inventory.app.CatalogLayout;
import dev.ticketpool.inventory.app.CatalogUnavailableException;
import java.util.UUID;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

public class RestCatalogClient implements CatalogClient {

  private final RestClient http;

  public RestCatalogClient(RestClient http) {
    this.http = http;
  }

  @Override
  public CatalogLayout layout(UUID eventId, String bearerToken) {
    try {
      return http.get()
          .uri("/api/events/{id}/layout", eventId)
          .header("Authorization", "Bearer " + bearerToken)
          .retrieve()
          .onStatus(status -> status.value() == 404, (req, res) -> { throw new CatalogEventNotFoundException(); })
          .onStatus(HttpStatusCode::isError, (req, res) -> {
            throw new CatalogUnavailableException("Catalog answered " + res.getStatusCode().value());
          })
          .body(CatalogLayout.class);
    } catch (CatalogEventNotFoundException | CatalogUnavailableException e) {
      throw e;
    } catch (RestClientException e) {
      throw new CatalogUnavailableException("Catalog request failed: " + e.getMessage());
    }
  }
}
