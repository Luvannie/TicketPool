package dev.ticketpool.inventory.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import au.com.dius.pact.consumer.MockServer;
import au.com.dius.pact.consumer.dsl.PactDslJsonBody;
import au.com.dius.pact.consumer.dsl.PactDslWithProvider;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.core.model.PactSpecVersion;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;
import dev.ticketpool.inventory.app.CatalogClient;
import dev.ticketpool.inventory.app.CatalogEventNotFoundException;
import dev.ticketpool.inventory.app.InventoryProperties;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "event-catalog", pactVersion = PactSpecVersion.V4)
class CatalogClientPactTest {

  private static final String EVENT_ID = "e0000000-0000-4000-8000-000000000001";
  private static final String MISSING_ID = "00000000-0000-4000-8000-000000000000";
  private static final String UUID_RE = "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";

  private static CatalogClient client(MockServer server) {
    return ClientConfigAccess.create(server.getUrl(),
        new InventoryProperties(server.getUrl(), Duration.ofMinutes(10), 8, Duration.ofSeconds(2)));
  }

  @Pact(consumer = "seat-inventory", provider = "event-catalog")
  V4Pact layoutOfPublishedEvent(PactDslWithProvider builder) {
    return builder
        .given("event " + EVENT_ID + " exists")
        .uponReceiving("seat-inventory asks for the layout of a published event")
        .path("/api/events/" + EVENT_ID + "/layout")
        .method("GET")
        .headers("Authorization", "Bearer token")
        .willRespondWith()
        .status(200)
        .body(new PactDslJsonBody()
            .stringMatcher("eventId", UUID_RE, EVENT_ID)
            .minArrayLike("sections", 1)
              .stringType("code", "A")
              .stringType("name", "Khu A")
              .minArrayLike("rows", 1)
                .stringType("label", "1")
                .integerType("seatCount", 12)
              .closeObject().closeArray()
            .closeObject().closeArray())
        .toPact(V4Pact.class);
  }

  @Pact(consumer = "seat-inventory", provider = "event-catalog")
  V4Pact layoutOfMissingEvent(PactDslWithProvider builder) {
    return builder
        .given("event " + MISSING_ID + " does not exist")
        .uponReceiving("seat-inventory asks for the layout of an event that does not exist")
        .path("/api/events/" + MISSING_ID + "/layout")
        .method("GET")
        .headers("Authorization", "Bearer token")
        .willRespondWith()
        .status(404)
        .headers(Map.of("Content-Type", "application/problem+json"))
        .body(new PactDslJsonBody().stringType("code", "EVENT_NOT_FOUND"))
        .toPact(V4Pact.class);
  }

  @Test
  @PactTestFor(pactMethod = "layoutOfPublishedEvent")
  void readsTheLayoutOfAPublishedEvent(MockServer server) {
    var layout = client(server).layout(UUID.fromString(EVENT_ID), "token");

    assertThat(layout.sections()).isNotEmpty();
    assertThat(layout.sections().get(0).rows().get(0).seatCount()).isPositive();
  }

  @Test
  @PactTestFor(pactMethod = "layoutOfMissingEvent")
  void mapsAMissingEventToNotFound(MockServer server) {
    assertThatThrownBy(() -> client(server).layout(UUID.fromString(MISSING_ID), "token"))
        .isInstanceOf(CatalogEventNotFoundException.class);
  }
}
