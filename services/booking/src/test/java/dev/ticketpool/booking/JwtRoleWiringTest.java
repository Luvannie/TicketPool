package dev.ticketpool.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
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

  /** Các hình dạng sai của claim realm_access mà một token đúng chữ ký vẫn có thể mang; mỗi chuỗi là tên token của test. */
  private static final Set<String> MALFORMED_SHAPES = new LinkedHashSet<>(List.of("realm-is-a-string", "roles-is-a-string", "roles-is-null",
      "roles-has-non-strings", "roles-is-a-map", "realm-is-a-list", "roles-is-a-nested-list"));
  private static final String MIXED_SHAPE = "roles-mix-with-customer";
  private static final Set<String> REALM_ACCESS_SHAPES = Stream.concat(MALFORMED_SHAPES.stream(), Stream.of(MIXED_SHAPE)).collect(Collectors.toSet());

  private static Map<String, Object> rolesOf(Object roles) {
    Map<String, Object> realmAccess = new HashMap<>();
    realmAccess.put("roles", roles);
    return realmAccess;
  }

  private static Object realmAccessShaped(String shape) {
    return switch (shape) {
      case "realm-is-a-string" -> "customer";
      case "roles-is-a-string" -> rolesOf("customer");
      case "roles-is-null" -> rolesOf(null);
      case "roles-has-non-strings" -> rolesOf(Arrays.asList(1, null, Map.of("customer", true)));
      case "roles-is-a-map" -> rolesOf(Map.of("customer", true));
      case "realm-is-a-list" -> List.of("customer");
      case "roles-is-a-nested-list" -> rolesOf(List.of(List.of("customer")));
      case MIXED_SHAPE -> rolesOf(Arrays.asList("customer", 1, null));
      default -> throw new IllegalArgumentException(shape);
    };
  }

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
        } else if (REALM_ACCESS_SHAPES.contains(token)) {
          builder.claim("realm_access", realmAccessShaped(token));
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

  /** Claim sai hình dạng nghĩa là KHÔNG có vai: token vẫn đã xác thực (đọc được, 404) nhưng không tạo được (403); không ném ngoại lệ ra khỏi chuỗi lọc. */
  @ParameterizedTest(name = "{0}")
  @MethodSource("malformedShapes")
  void aMalformedRealmAccessClaimMeansNoRolesAndNeverEscapesTheFilterChain(String token) throws Exception {
    assertThat(postBookings(token)).isEqualTo(403);
    mvc.perform(get("/api/bookings/" + UUID.randomUUID()).header("Authorization", "Bearer " + token)).andExpect(status().isNotFound());
  }

  static Stream<String> malformedShapes() {
    return MALFORMED_SHAPES.stream();
  }

  @Test
  void aRolesListWithNonStringsKeepsTheStringsItHas() throws Exception {
    assertThat(postBookings(MIXED_SHAPE)).isNotIn(401, 403);
  }

  @Test
  void anyAuthenticatedRoleReachesTheReadRule() throws Exception {
    mvc.perform(get("/api/bookings/" + UUID.randomUUID()).header("Authorization", "Bearer organizer")).andExpect(status().isNotFound());
  }
}
