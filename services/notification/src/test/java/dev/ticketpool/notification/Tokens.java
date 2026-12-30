package dev.ticketpool.notification;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

/** Fixed words instead of signed tokens. "root" is the only admin: the realm has the role but no user with it. */
@TestConfiguration(proxyBeanMethods = false)
public class Tokens {

  @Bean
  @Primary
  JwtDecoder jwtDecoder() {
    return token -> switch (token) {
      case "alice", "bob" -> jwt(token, token, "customer");
      case "olivia" -> jwt(token, token, "organizer");
      case "admin" -> jwt(token, "root", "admin");
      case "no-subject" -> jwt(token, null, "customer");
      default -> throw new BadJwtException("unknown test token");
    };
  }

  private static Jwt jwt(String token, String subject, String role) {
    Jwt.Builder builder = Jwt.withTokenValue(token).header("alg", "none").issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(300))
        .claim("realm_access", Map.of("roles", List.of(role)));
    return subject == null ? builder.build() : builder.subject(subject).build();
  }
}
