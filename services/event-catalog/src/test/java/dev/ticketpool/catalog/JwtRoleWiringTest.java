package dev.ticketpool.catalog;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

/** Sends real Bearer headers so the realm_access.roles claim goes through the production JWT converter. */
@AutoConfigureMockMvc
class JwtRoleWiringTest extends IntegrationTest {

  @TestConfiguration
  static class FakeKeycloak {
    @Bean
    @Primary
    JwtDecoder jwtDecoder() {
      return token -> switch (token) {
        case "organizer" -> jwt(token, Map.of("realm_access", Map.of("roles", List.of("organizer"))));
        case "customer" -> jwt(token, Map.of("realm_access", Map.of("roles", List.of("customer"))));
        case "no-realm-access" -> jwt(token, Map.of("sub", "someone"));
        default -> throw new BadJwtException("unknown token");
      };
    }

    private static Jwt jwt(String token, Map<String, Object> claims) {
      var all = new HashMap<String, Object>(claims);
      all.putIfAbsent("sub", "user");
      return new Jwt(token, Instant.now(), Instant.now().plusSeconds(300), Map.of("alg", "none"), all);
    }
  }

  @Autowired MockMvc mvc;

  private static String bearer(String token) {
    return "Bearer " + token;
  }

  private String body() {
    var venue = saveVenueWithLayout("Nhà hát Lớn");
    return "{\"title\":\"Kịch\",\"startsAt\":\"2027-06-01T19:00:00Z\",\"venueId\":\"" + venue.getId() + "\"}";
  }

  @Test
  void organizerRoleFromRealmAccessCanCreate() throws Exception {
    mvc.perform(post("/api/events").header("Authorization", bearer("organizer"))
            .contentType(MediaType.APPLICATION_JSON).content(body()))
        .andExpect(status().isCreated());
  }

  @Test
  void customerRoleCannotCreate() throws Exception {
    mvc.perform(post("/api/events").header("Authorization", bearer("customer"))
            .contentType(MediaType.APPLICATION_JSON).content(body()))
        .andExpect(status().isForbidden());
  }

  @Test
  void tokenWithoutRealmAccessCannotCreateButCanRead() throws Exception {
    mvc.perform(post("/api/events").header("Authorization", bearer("no-realm-access"))
            .contentType(MediaType.APPLICATION_JSON).content(body()))
        .andExpect(status().isForbidden());
    mvc.perform(get("/api/events").header("Authorization", bearer("no-realm-access")))
        .andExpect(status().isOk());
  }

  @Test
  void unknownTokenIsUnauthorized() throws Exception {
    mvc.perform(get("/api/events/" + UUID.randomUUID()).header("Authorization", bearer("bogus")))
        .andExpect(status().isUnauthorized());
  }
}
