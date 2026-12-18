package dev.ticketpool.gateway;

import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.mockJwt;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(properties = "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:1/jwks")
class SecurityTest {

  @Autowired ApplicationContext context;

  private WebTestClient client() {
    return WebTestClient.bindToApplicationContext(context)
        .apply(SecurityMockServerConfigurers.springSecurity())
        .configureClient().build();
  }

  @Test
  void healthIsPublic() {
    client().get().uri("/actuator/health").exchange().expectStatus().isOk();
  }

  @Test
  void apiWithoutTokenIsUnauthorized() {
    client().get().uri("/api/unrouted").exchange().expectStatus().isUnauthorized();
  }

  @Test
  void apiWithValidJwtPassesSecurity() {
    client().mutateWith(mockJwt()).get().uri("/api/unrouted").exchange().expectStatus().isNotFound();
  }
}
