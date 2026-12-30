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
    "NOTIFICATION_URI=http://localhost:1",
    "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:1/jwks"})
class NotificationRouteSecurityTest {

  private static final String TICKET = "/api/notifications/b0000000-0000-4000-8000-000000000001/ticket";

  @Autowired ApplicationContext context;

  private WebTestClient client() {
    return WebTestClient.bindToApplicationContext(context)
        .apply(SecurityMockServerConfigurers.springSecurity())
        .configureClient().responseTimeout(Duration.ofSeconds(30)).build();
  }

  @Test
  void aTicketWithoutTokenIsUnauthorized() {
    client().get().uri(TICKET).exchange().expectStatus().isUnauthorized();
  }

  /** 5xx: the token passed and the gateway tried the upstream, where nothing listens. A missing route would be 404. */
  @Test
  void aTicketWithAValidJwtIsForwardedToTheUpstream() {
    client().mutateWith(mockJwt()).get().uri(TICKET).exchange().expectStatus().is5xxServerError();
  }
}
