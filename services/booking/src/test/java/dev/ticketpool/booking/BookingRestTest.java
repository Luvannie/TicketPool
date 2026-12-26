package dev.ticketpool.booking;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Chỗ chung của test REST. Token đi qua bộ chuyển đổi vai THẬT của SecurityConfig (jwt() của spring-security-test bỏ qua nó): bốn token
 * của test là alice (customer, có email), bob (customer, KHÔNG có claim email), olivia (organizer) và admin (chỉ vai admin: realm Keycloak
 * không có user admin nên đây là test đơn vị của quy tắc, E12). Chỉ một context thêm cho cả năm lớp con.
 */
@AutoConfigureMockMvc
@Import(BookingRestTest.Tokens.class)
abstract class BookingRestTest extends BookingIntegrationTest {

  protected static final UUID EVENT = UUID.fromString("0f0e0d0c-0b0a-4908-8706-050403020100");
  /** Dấu hiệu nằm trong mọi giá trị độc hại: nó không bao giờ được xuất hiện trong thân hay tiêu đề trả lời. */
  protected static final String MARK = "ZZMARKERZZ";
  protected static final String LATER = "now() + interval '10 minutes'";
  protected static final String SOON = "now() + interval '1 minute'";
  protected static final JsonMapper JSON = JsonMapper.builder().build();

  @TestConfiguration(proxyBeanMethods = false)
  static class Tokens {
    @Bean
    @Primary
    JwtDecoder jwtDecoder() {
      return token -> switch (token) {
        case "alice" -> jwt(token, "alice", "alice@example.test", "customer");
        case "bob" -> jwt(token, "bob", null, "customer");
        case "olivia" -> jwt(token, "olivia", "olivia@example.test", "organizer");
        case "admin" -> jwt(token, "root", null, "admin");
        default -> identity(token);
      };
    }

    /**
     * Danh tính ngoài giới hạn của cột (CallerIdentityTest): token đúng chữ ký nhưng sub hoặc email không dùng được. Giá trị dài hoặc có ký
     * tự điều khiển mang MARK để test thấy nó có bị phản chiếu hay không.
     */
    private static Jwt identity(String token) {
      return switch (token) {
        case "no-subject" -> jwt(token, null, "carol@example.test", "customer");
        case "empty-subject" -> jwt(token, "", "carol@example.test", "customer");
        case "blank-subject" -> jwt(token, "   ", "carol@example.test", "customer");
        case "long-subject" -> jwt(token, MARK + "s".repeat(101 - MARK.length()), "carol@example.test", "customer");
        case "limit-subject" -> jwt(token, "s".repeat(100), "carol@example.test", "customer");
        case "control-subject" -> jwt(token, MARK + "\u0001", "carol@example.test", "customer");
        case "nul-subject" -> jwt(token, MARK + "\u0000", "carol@example.test", "customer");
        case "newline-subject" -> jwt(token, MARK + "\n", "carol@example.test", "customer");
        case "line-separator-subject" -> jwt(token, MARK + "\u2028", "carol@example.test", "customer");
        case "lone-surrogate-subject" -> jwt(token, MARK + "\ud800", "carol@example.test", "customer");
        case "long-email" -> jwt(token, "dave", MARK + "e".repeat(255 - MARK.length()), "customer");
        case "limit-email" -> jwt(token, "dave", MARK + "e".repeat(254 - MARK.length()), "customer");
        case "control-email" -> jwt(token, "dave", MARK + "\u0001@example.test", "customer");
        case "nul-email" -> jwt(token, "dave", MARK + "\u0000@example.test", "customer");
        case "newline-email" -> jwt(token, "dave", MARK + "\n@example.test", "customer");
        case "blank-email" -> jwt(token, "dave", "   ", "customer");
        default -> throw new BadJwtException("unknown test token");
      };
    }

    /** subject null thì token không có claim sub. */
    private static Jwt jwt(String token, String subject, String email, String role) {
      Jwt.Builder builder = Jwt.withTokenValue(token).header("alg", "none")
          .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(300))
          .claim("realm_access", Map.of("roles", List.of(role)));
      if (subject != null) {
        builder.subject(subject);
      }
      if (email != null) {
        builder.claim("email", email);
      }
      return builder.build();
    }
  }

  @Autowired protected MockMvc mvc;

  protected static String body(String... seats) {
    return body(List.of(seats), null);
  }

  /** Thân hợp lệ về dạng; token null thì không có trường paymentToken. */
  protected static String body(List<String> seats, String paymentToken) {
    return bodyFor(EVENT, seats, paymentToken);
  }

  protected static String bodyFor(UUID eventId, List<String> seats, String paymentToken) {
    Map<String, Object> fields = new LinkedHashMap<>();
    fields.put("eventId", eventId.toString());
    fields.put("seats", seats);
    if (paymentToken != null) {
      fields.put("paymentToken", paymentToken);
    }
    return JSON.writeValueAsString(fields);
  }

  /** key null thì không gửi tiêu đề Idempotency-Key; token null thì không có Authorization. */
  protected ResultActions create(String token, String key, String body) throws Exception {
    MockHttpServletRequestBuilder request = post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(body);
    if (token != null) {
      request.header("Authorization", "Bearer " + token);
    }
    if (key != null) {
      request.header("Idempotency-Key", key);
    }
    return mvc.perform(request);
  }

  protected ResultActions read(String token, String id) throws Exception {
    MockHttpServletRequestBuilder request = get("/api/bookings/" + id);
    if (token != null) {
      request.header("Authorization", "Bearer " + token);
    }
    return mvc.perform(request);
  }

  protected ResultActions cancel(String token, String id) throws Exception {
    MockHttpServletRequestBuilder request = post("/api/bookings/" + id + "/cancel");
    if (token != null) {
      request.header("Authorization", "Bearer " + token);
    }
    return mvc.perform(request);
  }

  protected static String text(MvcResult result) throws Exception {
    return result.getResponse().getContentAsString(StandardCharsets.UTF_8);
  }

  protected static JsonNode json(MvcResult result) throws Exception {
    return JSON.readTree(text(result));
  }

  protected static List<String> strings(JsonNode array) {
    List<String> out = new ArrayList<>();
    for (JsonNode element : array) {
      out.add(element.asString());
    }
    return out;
  }

  protected int bookings() {
    return jdbc.queryForObject("select count(*) from booking", Integer.class);
  }

  protected int outboxRows() {
    return jdbc.queryForObject("select count(*) from outbox", Integer.class);
  }

  protected int outboxRows(String type) {
    return jdbc.queryForObject("select count(*) from outbox where type = ?", Integer.class, type);
  }

  /** Cả dòng booking thành một văn bản, để so "không đổi" bằng một phép so (kể cả updated_at). */
  protected String rowOf(String id) {
    return jdbc.queryForObject("select booking::text from booking where id = ?::uuid", String.class, id);
  }
}
