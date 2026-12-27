package dev.ticketpool.realtime.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import dev.ticketpool.realtime.web.RawHttp.Reply;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/**
 * Zero trust (spec 6): the service verifies the token itself with the REAL decoder (issuer and signature against a JWKS that this test serves); the
 * bearer-string stub of the other tests proves nothing about verification. Each negative case is paired with a positive control that uses the same key
 * set, so a refusal cannot come from an unreachable JWKS.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "spring.kafka.bootstrap-servers=localhost:1")
@Timeout(60)
class StreamAuthTest extends StreamIT {

  private static final String ISSUER = "http://localhost:8180/realms/ticketpool";
  private static final String STREAM = "/api/realtime/events/" + EVENT + "/stream";
  private static final RSAKey KEY = generate("k1");
  private static final RSAKey OTHER_KEY_SAME_ID = generate("k1");
  private static final AtomicInteger JWKS_REQUESTS = new AtomicInteger();
  private static final HttpServer JWKS = serveJwks();

  private static RSAKey generate(String id) {
    try {
      return new RSAKeyGenerator(2048).keyID(id).generate();
    } catch (JOSEException e) {
      throw new IllegalStateException(e);
    }
  }

  private static HttpServer serveJwks() {
    try {
      HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
      byte[] body = new JWKSet(KEY.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
      server.createContext("/jwks", exchange -> {
        JWKS_REQUESTS.incrementAndGet();
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(200, body.length);
        exchange.getResponseBody().write(body);
        exchange.close();
      });
      server.start();
      return server;
    } catch (IOException e) {
      throw new IllegalStateException(e);
    }
  }

  @DynamicPropertySource
  static void jwks(DynamicPropertyRegistry registry) {
    registry.add("spring.security.oauth2.resourceserver.jwt.jwk-set-uri", () -> "http://127.0.0.1:" + JWKS.getAddress().getPort() + "/jwks");
  }

  private static String token(RSAKey signWith, String issuer, String subject, Instant issuedAt, Instant expiresAt, String role) throws JOSEException {
    JWTClaimsSet claims = new JWTClaimsSet.Builder()
        .issuer(issuer)
        .subject(subject)
        .issueTime(Date.from(issuedAt))
        .expirationTime(Date.from(expiresAt))
        .claim("realm_access", Map.of("roles", List.of(role)))
        .build();
    SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("k1").build(), claims);
    jwt.sign(new RSASSASigner(signWith));
    return jwt.serialize();
  }

  private static String good(String subject, String role) throws JOSEException {
    return token(KEY, ISSUER, subject, Instant.now().minusSeconds(5), Instant.now().plusSeconds(300), role);
  }

  private int statusOf(String token) {
    return RawHttp.head(port, "GET", STREAM, "Authorization: Bearer " + token, "Accept: text/event-stream, application/problem+json;q=0.9").status();
  }

  @Test
  void noTokenIs401WithEmptyBody() throws Exception {
    Reply none = RawHttp.send(port, "GET", STREAM, "Accept: text/event-stream");
    Reply notBearer = RawHttp.send(port, "GET", STREAM, "Authorization: Basic YWxpY2U6c2VjcmV0");

    assertThat(none.status()).isEqualTo(401);
    assertThat(none.body()).isEmpty();
    assertThat(notBearer.status()).isEqualTo(401);
    assertThat(notBearer.body()).isEmpty();
    assertThat(statusOf(good("alice", "customer"))).as("positive control").isEqualTo(200);
  }

  @Test
  void aTokenSignedByAnotherKeyIs401() throws Exception {
    String forged = token(OTHER_KEY_SAME_ID, ISSUER, "alice", Instant.now().minusSeconds(5), Instant.now().plusSeconds(300), "customer");

    assertThat(statusOf(good("alice", "customer"))).as("positive control").isEqualTo(200);
    assertThat(statusOf(forged)).isEqualTo(401);
    assertThat(RawHttp.send(port, "GET", STREAM, "Authorization: Bearer " + forged).body()).isEmpty();
    assertThat(JWKS_REQUESTS.get()).as("the decoder asked this test's JWKS").isPositive();
  }

  @Test
  void anExpiredTokenIs401() throws Exception {
    String expired = token(KEY, ISSUER, "alice", Instant.now().minusSeconds(1200), Instant.now().minusSeconds(600), "customer");

    assertThat(statusOf(good("alice", "customer"))).as("positive control").isEqualTo(200);
    assertThat(statusOf(expired)).isEqualTo(401);
  }

  @Test
  void aTokenOfAnotherIssuerIs401() throws Exception {
    String foreign = token(KEY, "http://issuer.example.test/realm", "alice", Instant.now().minusSeconds(5), Instant.now().plusSeconds(300), "customer");

    assertThat(statusOf(good("alice", "customer"))).as("positive control").isEqualTo(200);
    assertThat(statusOf(foreign)).isEqualTo(401);
  }

  @ParameterizedTest(name = "{0}")
  @ValueSource(strings = {"garbage", "a.b.c", "eyJhbGciOiJub25lIn0.e30.", ""})
  void aTokenThatIsNotAJwtIs401(String junk) {
    assertThat(statusOf(junk)).isEqualTo(401);
  }

  @Test
  void organizerAndCustomerAreBothAllowed() throws Exception {
    assertThat(statusOf(good("alice", "customer"))).isEqualTo(200);
    assertThat(statusOf(good("olivia", "organizer"))).isEqualTo(200);
    assertThat(statusOf(good("root", "admin"))).isEqualTo(200);
  }

  @Test
  void healthLivenessAndReadinessAreOpenAndNothingElseOfActuatorIs() throws Exception {
    for (String path : List.of("/actuator/health", "/actuator/health/liveness", "/actuator/health/readiness")) {
      Reply reply = RawHttp.send(port, "GET", path);
      assertThat(reply.status()).as(path + ": " + reply.head()).isEqualTo(200);
      assertThat(reply.body()).contains("UP");
    }
    assertThat(RawHttp.send(port, "GET", "/actuator").status()).isEqualTo(401);
    assertThat(RawHttp.send(port, "GET", "/actuator/env").status()).isEqualTo(401);
    assertThat(RawHttp.send(port, "GET", "/actuator/metrics").status()).isEqualTo(401);
    assertThat(RawHttp.send(port, "GET", "/actuator/info").status()).isEqualTo(401);
    assertThat(RawHttp.send(port, "GET", "/actuator/env", "Authorization: Bearer " + good("alice", "customer")).status()).as("not exposed even with a token").isEqualTo(404);
  }

  @Test
  void aTokenThatExpiredWithinTheDecoderClockSkewIsAcceptedAndTheStreamEndsAtOnceWithResyncTokenExpired() throws Exception {
    String justExpired = token(KEY, ISSUER, "alice", Instant.now().minusSeconds(300), Instant.now().minusSeconds(30), "customer");

    SseClient client = open(justExpired);

    assertThat(client.status()).as("the default decoder tolerates a clock skew of 60 s").isEqualTo(200);
    assertThat(client.require(Duration.ofSeconds(5)).event()).isEqualTo("ready");
    assertThat(client.require(Duration.ofSeconds(5)).text()).isEqualTo("event: resync\ndata: {\"reason\":\"TOKEN_EXPIRED\"}\n\n");
    assertThat(client.awaitEnd(Duration.ofSeconds(5))).isTrue();
  }

  @Test
  void aStreamOpenedWithARealTokenEndsAtItsRealExpiry() throws Exception {
    String shortLived = token(KEY, ISSUER, "alice", Instant.now().minusSeconds(5), Instant.now().plusSeconds(2), "customer");

    SseClient client = open(shortLived);
    assertThat(client.status()).isEqualTo(200);
    SseClient.Frame ready = client.require(Duration.ofSeconds(5));
    long opened = ready.arrivedNanos();
    SseClient.Frame frame;
    do {
      frame = client.require(Duration.ofSeconds(20));
    } while (!frame.event().equals("resync"));

    assertThat(frame.text()).isEqualTo("event: resync\ndata: {\"reason\":\"TOKEN_EXPIRED\"}\n\n");
    assertThat((frame.arrivedNanos() - opened) / 1_000_000).as("ms from ready to resync, token expires after 2 s").isBetween(500L, 4000L);
  }
}
