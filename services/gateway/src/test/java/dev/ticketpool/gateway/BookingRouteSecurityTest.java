package dev.ticketpool.gateway;

import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.mockJwt;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(properties = {
    "BOOKING_URI=http://localhost:1",
    "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:1/jwks"})
class BookingRouteSecurityTest {

  private static final String BOOKING = "/api/bookings/6f1c1c5e-0000-4000-8000-000000000001";

  @Autowired ApplicationContext context;

  private WebTestClient client() {
    return WebTestClient.bindToApplicationContext(context)
        .apply(SecurityMockServerConfigurers.springSecurity())
        .configureClient().responseTimeout(Duration.ofSeconds(30)).build();
  }

  @Test
  void bookingsWithoutTokenIsUnauthorized() {
    client().get().uri(BOOKING).exchange().expectStatus().isUnauthorized();
  }

  @Test
  void bookingsWithValidJwtPassesSecurityAndIsForwardedToTheUpstream() {
    client().mutateWith(mockJwt()).get().uri(BOOKING).exchange()
        .expectStatus().is5xxServerError();
  }
}
