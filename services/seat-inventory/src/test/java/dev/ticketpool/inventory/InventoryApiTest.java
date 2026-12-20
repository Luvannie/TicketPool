package dev.ticketpool.inventory;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.ticketpool.inventory.app.CatalogLayout;
import dev.ticketpool.inventory.app.CatalogUnavailableException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@AutoConfigureMockMvc
class InventoryApiTest extends InventoryIntegrationTest {

  @Autowired MockMvc mvc;
  @Autowired FakeCatalogConfig.FakeCatalogClient catalog;

  @AfterEach
  void resetCatalog() {
    catalog.failure = null;
    catalog.layouts.clear();
  }

  private static RequestPostProcessor customer() {
    return jwt().authorities(new SimpleGrantedAuthority("ROLE_customer"));
  }

  private static RequestPostProcessor organizer() {
    return jwt().authorities(new SimpleGrantedAuthority("ROLE_organizer"));
  }

  @Test
  void anonymousRequestsAreUnauthorized() throws Exception {
    mvc.perform(get("/api/inventory/events/" + UUID.randomUUID() + "/seats")).andExpect(status().isUnauthorized());
    mvc.perform(post("/api/inventory/events/" + UUID.randomUUID() + "/open")).andExpect(status().isUnauthorized());
  }

  @Test
  void customerReadsTheSeatSnapshot() throws Exception {
    UUID event = openEvent();

    mvc.perform(get("/api/inventory/events/" + event + "/seats").with(customer()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.eventId").value(event.toString()))
        .andExpect(jsonPath("$.sections[0].code").value("A"))
        .andExpect(jsonPath("$.sections[0].rows[0].seats").value("AAAAAAAAAA"))
        .andExpect(jsonPath("$.version").isNumber());
  }

  @Test
  void snapshotOfAnUnopenedEventReportsABusinessCode() throws Exception {
    mvc.perform(get("/api/inventory/events/" + UUID.randomUUID() + "/seats").with(customer()))
        .andExpect(status().isNotFound())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.code").value("EVENT_NOT_OPEN"));
  }

  @Test
  void malformedEventIdIsABadRequest() throws Exception {
    mvc.perform(get("/api/inventory/events/not-a-uuid/seats").with(customer())).andExpect(status().isBadRequest());
  }

  @Test
  void customerCannotOpenSales() throws Exception {
    mvc.perform(post("/api/inventory/events/" + UUID.randomUUID() + "/open").with(customer()))
        .andExpect(status().isForbidden());
  }

  @Test
  void organizerOpensSalesAndTheTokenIsForwardedToTheCatalog() throws Exception {
    UUID event = UUID.randomUUID();
    catalog.layouts.put(event, new CatalogLayout(List.of(
        new CatalogLayout.Section("A", List.of(new CatalogLayout.Row("1", 4))))));

    mvc.perform(post("/api/inventory/events/" + event + "/open").with(organizer()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.seatsCreated").value(4))
        .andExpect(jsonPath("$.seatsTotal").value(4));
    org.assertj.core.api.Assertions.assertThat(catalog.lastToken).isNotBlank();
  }

  @Test
  void openingAnEventTheCatalogDoesNotKnowIsNotFound() throws Exception {
    mvc.perform(post("/api/inventory/events/" + UUID.randomUUID() + "/open").with(organizer()))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("EVENT_NOT_FOUND"));
  }

  @Test
  void catalogOutageDetailDoesNotLeakInternalAddresses() throws Exception {
    catalog.failure = new CatalogUnavailableException(
        "Catalog request failed: I/O error on GET request for \"http://catalog.internal:8081/api/events/x/layout\": Connection refused");

    mvc.perform(post("/api/inventory/events/" + UUID.randomUUID() + "/open").with(organizer()))
        .andExpect(status().isBadGateway())
        .andExpect(jsonPath("$.detail").value("Catalog is unavailable"))
        .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("catalog.internal"))));
  }

  @Test
  void catalogOutageIsABadGatewayNotAnInternalError() throws Exception {
    catalog.failure = new CatalogUnavailableException("down");

    mvc.perform(post("/api/inventory/events/" + UUID.randomUUID() + "/open").with(organizer()))
        .andExpect(status().isBadGateway())
        .andExpect(jsonPath("$.code").value("CATALOG_UNAVAILABLE"));
  }
}
