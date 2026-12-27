package dev.ticketpool.realtime.web;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

/**
 * Bearer strings that map to Jwt objects. It proves nothing about verification (StreamAuthTest uses the real decoder); it lets the other
 * tests choose the subject, the roles and the expiry. "user-NAME" is a token whose subject is NAME.
 */
@TestConfiguration(proxyBeanMethods = false)
class StubTokens {

  @Bean
  @Primary
  JwtDecoder jwtDecoder() {
    return StubTokens::decode;
  }

  static Jwt decode(String token) {
    Instant now = Instant.now();
    return switch (token) {
      case "alice", "bob", "carol", "dave", "erin", "frank" -> jwt(token, token, now.plusSeconds(300), "customer");
      case "olivia" -> jwt(token, token, now.plusSeconds(300), "organizer");
      case "short" -> jwt(token, "alice", now.plusSeconds(1), "customer");
      case "no-subject" -> jwt(token, null, now.plusSeconds(300), "customer");
      case "no-expiry" -> jwt(token, "alice", null, "customer");
      default -> {
        if (token.startsWith("user-")) {
          yield jwt(token, token.substring(5), now.plusSeconds(300), "customer");
        }
        throw new BadJwtException("unknown test token");
      }
    };
  }

  private static Jwt jwt(String token, String subject, Instant expiresAt, String role) {
    Jwt.Builder builder = Jwt.withTokenValue(token)
        .header("alg", "none")
        .issuedAt(Instant.now().minusSeconds(1))
        .claim("iss", "http://issuer.example.test")
        .claim("realm_access", Map.of("roles", List.of(role)));
    if (subject != null) {
      builder.subject(subject);
    }
    if (expiresAt != null) {
      builder.expiresAt(expiresAt);
    }
    return builder.build();
  }
}
