package dev.ticketpool.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

/**
 * jwt() của spring-security-test bỏ qua realmRoleConverter, nên SecurityTest không chứng minh được rằng claim
 * realm_access.roles của Keycloak thành ROLE_*. Ở đây token đi qua bộ chuyển đổi thật (E12): chỉ POST tạo cần vai customer.
 */
@AutoConfigureMockMvc
@Import(JwtRoleWiringTest.KeycloakLikeTokens.class)
class JwtRoleWiringTest extends BookingIntegrationTest {

  @TestConfiguration(proxyBeanMethods = false)
  static class KeycloakLikeTokens {
    @Bean
    @Primary
    JwtDecoder jwtDecoder() {
      return token -> {
        var builder = Jwt.withTokenValue(token).header("alg", "none").subject("user")
            .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(300));
        if (token.equals("organizer")) {
          builder.claim("realm_access", Map.of("roles", List.of("organizer")));
        } else if (token.equals("customer")) {
          builder.claim("realm_access", Map.of("roles", List.of("customer")));
        } else {
          builder.claim("scope", "none");
        }
        return builder.build();
      };
    }
  }

  @Autowired MockMvc mvc;

  private int postBookings(String token) throws Exception {
    return mvc.perform(post("/api/bookings").header("Authorization", "Bearer " + token)).andReturn().getResponse().getStatus();
  }

  @Test
  void keycloakCustomerTokenPassesTheCreateRule() throws Exception {
    assertThat(postBookings("customer")).isNotIn(401, 403);
  }

  @Test
  void keycloakOrganizerTokenCannotCreateABooking() throws Exception {
    assertThat(postBookings("organizer")).isEqualTo(403);
  }

  @Test
  void tokenWithoutRealmRolesCannotCreateABooking() throws Exception {
    assertThat(postBookings("plain")).isEqualTo(403);
  }

  @Test
  void anyAuthenticatedRoleReachesTheReadRule() throws Exception {
    mvc.perform(get("/api/bookings/" + UUID.randomUUID()).header("Authorization", "Bearer organizer")).andExpect(status().isNotFound());
  }
}
