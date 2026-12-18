package dev.ticketpool.catalog.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

class RealmRoleConverterTest {

  private static Jwt jwtWith(Map<String, Object> claims) {
    return Jwt.withTokenValue("t").header("alg", "none").subject("alice").claims(c -> c.putAll(claims)).build();
  }

  @Test
  void mapsKeycloakRealmRolesToSpringAuthorities() {
    var jwt = jwtWith(Map.of("realm_access", Map.of("roles", List.of("customer", "organizer"))));

    var auth = SecurityConfig.realmRoleConverter().convert(jwt);

    assertThat(auth.getAuthorities()).extracting("authority")
        .filteredOn(a -> a.toString().startsWith("ROLE_"))
        .containsExactlyInAnyOrder("ROLE_customer", "ROLE_organizer");
  }

  @Test
  void tokenWithoutRealmAccessHasNoRoles() {
    var auth = SecurityConfig.realmRoleConverter().convert(jwtWith(Map.of("sub", "alice")));

    assertThat(auth.getAuthorities()).extracting("authority")
        .filteredOn(a -> a.toString().startsWith("ROLE_"))
        .isEmpty();
  }
}
