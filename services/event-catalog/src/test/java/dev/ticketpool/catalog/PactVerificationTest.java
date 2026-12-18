package dev.ticketpool.catalog;

import au.com.dius.pact.provider.junit5.HttpTestTarget;
import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junit5.PactVerificationInvocationContextProvider;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.State;
import au.com.dius.pact.provider.junitsupport.loader.PactFolder;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

@Provider("event-catalog")
@PactFolder("../../pacts")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import({TestcontainersConfig.class, PactVerificationTest.AcceptAnyToken.class})
class PactVerificationTest {

  private static final String EVENT_ID = "e0000000-0000-4000-8000-000000000001";
  private static final String VENUE_ID = "11111111-1111-4111-8111-111111111111";

  @TestConfiguration(proxyBeanMethods = false)
  static class AcceptAnyToken {
    @Bean
    @Primary
    JwtDecoder jwtDecoder() {
      return token -> Jwt.withTokenValue(token).header("alg", "none").subject("pact")
          .claim("realm_access", Map.of("roles", List.of("customer")))
          .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(300)).build();
    }
  }

  @LocalServerPort int port;
  @Autowired JdbcTemplate jdbc;

  @BeforeEach
  void target(PactVerificationContext context) {
    context.setTarget(new HttpTestTarget("localhost", port));
  }

  @TestTemplate
  @ExtendWith(PactVerificationInvocationContextProvider.class)
  void verify(PactVerificationContext context) {
    context.verifyInteraction();
  }

  private void reset() {
    jdbc.update("delete from event");
    jdbc.update("delete from seat_row");
    jdbc.update("delete from section");
    jdbc.update("delete from venue");
  }

  private void seedEvent() {
    reset();
    jdbc.update("insert into venue (id, name) values (?::uuid, 'Nhà hát Lớn')", VENUE_ID);
    jdbc.update("insert into section (id, venue_id, code, name, sort_order) values (gen_random_uuid(), ?::uuid, 'A', 'Khu A', 1)", VENUE_ID);
    jdbc.update("insert into seat_row (id, section_id, label, seat_count, sort_order) select gen_random_uuid(), id, '1', 12, 1 from section");
    jdbc.update("insert into event (id, venue_id, title, starts_at, status) values (?::uuid, ?::uuid, 'Hòa nhạc Mùa Xuân', '2027-03-15T19:30:00Z', 'PUBLISHED')", EVENT_ID, VENUE_ID);
  }

  @State("published events exist")
  void publishedEventsExist() {
    seedEvent();
  }

  @State("event " + EVENT_ID + " exists")
  void eventExists() {
    seedEvent();
  }

  @State("event 00000000-0000-4000-8000-000000000000 does not exist")
  void eventDoesNotExist() {
    reset();
  }
}
