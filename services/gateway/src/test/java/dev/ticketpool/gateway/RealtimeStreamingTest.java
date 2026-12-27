package dev.ticketpool.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import reactor.core.publisher.Mono;

/**
 * The route must hand every frame to the browser as soon as the upstream writes it. A real port on both sides: a mock server hides the
 * chunked framing and the write path the stream really takes. A mock JWT cannot cross a socket, so the decoder is a stub that accepts any
 * bearer text; the upstream is a JDK HttpServer that writes "ready" at once and a frame every 200 ms for three seconds.
 */
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:1/jwks")
@Timeout(30)
class RealtimeStreamingTest {

  private static final String STREAM = "/api/realtime/events/e0000000-0000-4000-8000-000000000001/stream";
  private static final String ACCEPT = "text/event-stream, application/problem+json;q=0.9";
  private static final String BEARER = "Bearer stub-token-for-the-route-test";
  private static final int FRAMES = 15;
  private static final Duration EVERY = Duration.ofMillis(200);

  private static final List<String> authorizations = new CopyOnWriteArrayList<>();
  private static final List<String> accepts = new CopyOnWriteArrayList<>();
  private static volatile CountDownLatch upstreamLostItsClient = new CountDownLatch(1);
  private static final HttpServer UPSTREAM = startUpstream();

  @TestConfiguration
  static class AnyBearerIsAJwt {
    @Bean
    ReactiveJwtDecoder jwtDecoder() {
      return token -> Mono.just(Jwt.withTokenValue(token).header("alg", "none").subject("alice")
          .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(300)).build());
    }
  }

  @DynamicPropertySource
  static void upstream(DynamicPropertyRegistry registry) {
    registry.add("REALTIME_URI", () -> "http://127.0.0.1:" + UPSTREAM.getAddress().getPort());
  }

  @Value("${local.server.port}") int port;

  private final HttpClient http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();

  @BeforeEach
  void reset() {
    authorizations.clear();
    accepts.clear();
    upstreamLostItsClient = new CountDownLatch(1);
  }

  @AfterAll
  static void stopUpstream() {
    UPSTREAM.stop(0);
  }

  @Test
  void theFirstEventArrivesWhileTheUpstreamIsStillOpen() throws Exception {
    // one untimed request first: the first request through a cold JVM took 378 ms in the realtime service (ADR 0013, Task 5)
    try (InputStream warmUp = open().body()) {
      assertThat(readFrame(new BufferedReader(new InputStreamReader(warmUp, StandardCharsets.UTF_8)))).startsWith("event: ready");
    }
    authorizations.clear();
    accepts.clear();

    long requested = System.nanoTime();
    HttpResponse<InputStream> response = open();
    try (BufferedReader in = new BufferedReader(new InputStreamReader(response.body(), StandardCharsets.UTF_8))) {
      List<String> frames = new ArrayList<>();
      List<Long> arrivedMillis = new ArrayList<>();
      String frame;
      while ((frame = readFrame(in)) != null) {
        frames.add(frame);
        arrivedMillis.add(TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - requested));
      }

      assertThat(response.statusCode()).isEqualTo(200);
      assertThat(response.headers().firstValue("content-type").orElse("")).startsWith("text/event-stream");
      assertThat(response.headers().firstValue("transfer-encoding")).as("chunked, so nothing was held back to count its length")
          .hasValue("chunked");
      assertThat(response.headers().firstValue("content-length")).isEmpty();
      assertThat(frames).hasSize(FRAMES + 1);
      assertThat(frames.get(0)).isEqualTo("event: ready\ndata: {\"heartbeatSeconds\":15}");
      assertThat(frames.get(FRAMES)).isEqualTo("event: seats\ndata: {\"n\":" + FRAMES + "}");

      long first = arrivedMillis.get(0);
      long upstreamTotal = EVERY.toMillis() * FRAMES;
      assertThat(first).as("the first frame, in ms after the request; the upstream stays open for %d ms", upstreamTotal)
          .isLessThan(500);
      assertThat(arrivedMillis.get(FRAMES) - first).as("the last frame arrives about %d ms after the first, not together with it", upstreamTotal)
          .isGreaterThan(upstreamTotal - 600);
      assertThat(arrivedMillis.get(8) - arrivedMillis.get(2)).as("frames in the middle keep the upstream pace of 200 ms")
          .isBetween(1000L, 2000L);
    }

    assertThat(authorizations).as("the token reaches the upstream, which verifies it again").containsExactly(BEARER);
    assertThat(accepts).containsExactly(ACCEPT);
  }

  @Test
  void aClientThatLeavesClosesTheUpstreamStreamToo() throws Exception {
    try (InputStream body = open().body()) {
      assertThat(readFrame(new BufferedReader(new InputStreamReader(body, StandardCharsets.UTF_8)))).startsWith("event: ready");
    }

    assertThat(upstreamLostItsClient.await(5, TimeUnit.SECONDS))
        .as("the upstream saw its connection closed within 5 s of the client leaving (it writes every 200 ms)").isTrue();
  }

  private HttpResponse<InputStream> open() throws Exception {
    HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + STREAM))
        .header("Authorization", BEARER).header("Accept", ACCEPT).GET().build();
    HttpResponse<InputStream> response = http.send(request, HttpResponse.BodyHandlers.ofInputStream());
    assertThat(response.statusCode()).as("the route answers the stream request").isEqualTo(200);
    return response;
  }

  /** One frame without its closing blank line, or null at the end of the stream. */
  private static String readFrame(BufferedReader in) throws IOException {
    StringBuilder frame = new StringBuilder();
    String line;
    while ((line = in.readLine()) != null) {
      if (line.isEmpty()) {
        return frame.toString();
      }
      if (!frame.isEmpty()) {
        frame.append('\n');
      }
      frame.append(line);
    }
    return null;
  }

  private static HttpServer startUpstream() {
    try {
      HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
      server.setExecutor(Executors.newCachedThreadPool());
      server.createContext("/api/realtime/", RealtimeStreamingTest::stream);
      server.start();
      return server;
    } catch (IOException e) {
      throw new IllegalStateException(e);
    }
  }

  private static void stream(HttpExchange exchange) throws IOException {
    authorizations.add(String.valueOf(exchange.getRequestHeaders().getFirst("Authorization")));
    accepts.add(String.valueOf(exchange.getRequestHeaders().getFirst("Accept")));
    exchange.getResponseHeaders().add("Content-Type", "text/event-stream;charset=UTF-8");
    exchange.getResponseHeaders().add("Cache-Control", "no-store");
    exchange.sendResponseHeaders(200, 0);
    try (OutputStream out = exchange.getResponseBody()) {
      write(out, "event: ready\ndata: {\"heartbeatSeconds\":15}\n\n");
      for (int i = 1; i <= FRAMES; i++) {
        Thread.sleep(EVERY.toMillis());
        write(out, "event: seats\ndata: {\"n\":" + i + "}\n\n");
      }
    } catch (IOException e) {
      upstreamLostItsClient.countDown();
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    } finally {
      exchange.close();
    }
  }

  private static void write(OutputStream out, String frame) throws IOException {
    out.write(frame.getBytes(StandardCharsets.UTF_8));
    out.flush();
  }
}
