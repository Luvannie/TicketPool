package dev.ticketpool.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/**
 * E9 và yêu cầu của người điều phối: mọi đầu vào sai là 400 INVALID_BOOKING_REQUEST cùng một dạng problem+json, KHÔNG BAO GIỜ phản chiếu
 * giá trị client (mọi giá trị độc hại mang dấu hiệu MARK), không dòng booking, không dòng outbox. Ký tự điều khiển đi vào thân bằng dạng
 * thoát JSON (ký tự thật không qua được bộ phân tích và sẽ không bao giờ tới RequestLimits); trong tiêu đề thì đi bằng ký tự thật.
 */
class InputLimitsTest extends BookingRestTest {

  private static final String KEY = "key-1";
  private static final String EV = "\"eventId\":\"" + EVENT + "\"";

  private record Case(String name, String key, String body) {
    @Override
    public String toString() {
      return name;
    }
  }

  /** Dạng thoát JSON (sáu ký tự) của một đơn vị mã UTF-16. */
  private static String esc(int codeUnit) {
    return "\\" + "u" + String.format("%04x", codeUnit);
  }

  private static String arr(String... seats) {
    return JSON.writeValueAsString(List.of(seats));
  }

  private static String quoted(String markedValue) {
    return "\"" + markedValue + "\"";
  }

  private static Case seats(String name, String seatsJson) {
    return new Case(name, KEY, "{" + EV + ",\"seats\":" + seatsJson + "}");
  }

  private static Case token(String name, String tokenJson) {
    return new Case(name, KEY, "{" + EV + ",\"seats\":[\"A:1:1\"],\"paymentToken\":" + tokenJson + "}");
  }

  private static Case event(String name, String eventJson) {
    return new Case(name, KEY, "{\"eventId\":" + eventJson + ",\"seats\":[\"A:1:1\"]}");
  }

  private static Case key(String name, String key) {
    return new Case(name, key, body("A:1:1"));
  }

  private static Case raw(String name, String body) {
    return new Case(name, KEY, body);
  }

  static Stream<Case> rejected() {
    List<Case> c = new ArrayList<>();
    c.add(seats("nine seats", arr(MARK + 1, MARK + 2, MARK + 3, MARK + 4, MARK + 5, MARK + 6, MARK + 7, MARK + 8, MARK + 9)));
    c.add(seats("no seats", "[]"));
    c.add(seats("a duplicate seat", arr(MARK, "A:1:1", MARK)));
    c.add(seats("a seat of 101 characters", arr(MARK + "x".repeat(91))));
    c.add(seats("a seat of 10000 characters", arr(MARK + "x".repeat(9990))));
    c.add(seats("an empty seat", arr("")));
    c.add(seats("a blank seat", arr("   ")));
    c.add(seats("a seat with NUL", "[" + quoted(MARK + esc(0)) + "]"));
    c.add(seats("a seat with BEL", "[" + quoted(MARK + esc(7)) + "]"));
    c.add(seats("a seat with a newline", "[" + quoted(MARK + "\\n") + "]"));
    c.add(seats("a seat with a tab", "[" + quoted(MARK + "\\t") + "]"));
    c.add(seats("a seat with DEL", "[" + quoted(MARK + esc(0x7f)) + "]"));
    c.add(seats("a seat with NEL", "[" + quoted(MARK + esc(0x85)) + "]"));
    c.add(seats("a seat with a line separator", "[" + quoted(MARK + esc(0x2028)) + "]"));
    c.add(seats("a seat with a lone high surrogate", "[" + quoted(MARK + esc(0xd800)) + "]"));
    c.add(seats("a seat with a lone low surrogate", "[" + quoted(MARK + esc(0xdc00)) + "]"));
    c.add(seats("seats is a string", quoted(MARK)));
    c.add(seats("seats are numbers", "[1,2]"));
    c.add(seats("seats are booleans", "[true]"));
    c.add(seats("a seat is null", "[null]"));
    c.add(seats("a seat is an array", "[[" + quoted(MARK) + "]]"));
    c.add(seats("a seat is an object", "[{\"a\":" + quoted(MARK) + "}]"));
    c.add(seats("seats is an object", "{\"a\":" + quoted(MARK) + "}"));
    c.add(seats("seats is null", "null"));
    c.add(raw("seats is absent", "{" + EV + "}"));

    c.add(token("a token of 51 characters", quoted(MARK + "x".repeat(41))));
    c.add(token("a token with NUL", quoted(MARK + esc(0))));
    c.add(token("a token with ESC", quoted(MARK + esc(0x1b))));
    c.add(token("a token with a newline", quoted(MARK + "\\r\\n")));
    c.add(token("a token with a lone surrogate", quoted(MARK + esc(0xd800))));
    c.add(token("a token that is a number", "5"));
    c.add(token("a token that is a boolean", "true"));
    c.add(token("a token that is an array", "[" + quoted(MARK) + "]"));
    c.add(token("a token that is an object", "{\"a\":" + quoted(MARK) + "}"));

    c.add(event("an eventId that is not a UUID", quoted(MARK)));
    c.add(event("an empty eventId", "\"\""));
    c.add(event("an eventId that is a number", "5"));
    c.add(event("an eventId that is a boolean", "true"));
    c.add(event("an eventId that is null", "null"));
    c.add(event("an eventId that is an array", "[" + quoted(MARK) + "]"));
    c.add(event("an eventId of 24 base64 characters", quoted(MARK + "Z".repeat(14))));
    c.add(event("a UUID without dashes", quoted(EVENT.toString().replace("-", ""))));
    c.add(event("a UUID in braces", quoted("{" + EVENT + "}")));
    c.add(event("a UUID with dashes in the wrong places", quoted("0f0e0d0c-0b0a4-908-8706-050403020100")));
    c.add(raw("an eventId that is absent", "{\"seats\":[\"A:1:1\"]}"));

    c.add(key("a key of 101 characters", MARK + "x".repeat(91)));
    c.add(key("an empty key", ""));
    c.add(key("a blank key", "   "));
    c.add(key("an absent key", null));
    c.add(key("a key with SOH", MARK + (char) 1));
    c.add(key("a key with NUL", MARK + (char) 0));
    c.add(key("a key with a newline", MARK + "\nX-Injected: 1"));
    c.add(key("a key with a line separator", MARK + (char) 0x2028));

    c.add(raw("malformed JSON", "{" + EV + ",\"seats\":[\"" + MARK));
    c.add(raw("not JSON at all", "this is not json " + MARK));
    c.add(raw("an empty body", ""));
    c.add(raw("a JSON array body", "[" + quoted(MARK) + "]"));
    c.add(raw("a JSON string body", quoted(MARK)));
    c.add(raw("a JSON number body", "5"));
    c.add(raw("a JSON null body", "null"));
    c.add(raw("a JSON string with a bad escape", "{\"eventId\":\"" + MARK + "\\x\"}"));
    return c.stream();
  }

  /** Thân và mọi giá trị của mọi tiêu đề trả lời trong một chuỗi. */
  private static String everything(MvcResult result) throws Exception {
    MockHttpServletResponse response = result.getResponse();
    StringBuilder all = new StringBuilder(text(result));
    for (String name : response.getHeaderNames()) {
      all.append('\n').append(name).append(": ").append(String.join(",", response.getHeaders(name)));
    }
    return all.toString();
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("rejected")
  void aBadRequestIsA400WithAFixedTextAndNothingIsWritten(Case c) throws Exception {
    MvcResult result = create("alice", c.key(), c.body()).andReturn();

    MockHttpServletResponse response = result.getResponse();
    assertThat(response.getStatus()).as(text(result)).isEqualTo(400);
    assertThat(response.getContentType()).startsWith("application/problem+json");
    JsonNode problem = json(result);
    assertThat(problem.get("code").asString()).isEqualTo("INVALID_BOOKING_REQUEST");
    assertThat(problem.get("status").asInt()).isEqualTo(400);
    assertThat(problem.get("detail").asString()).isNotBlank().hasSizeLessThanOrEqualTo(200);
    assertThat(everything(result)).as("nothing the client sent comes back").doesNotContain(MARK);
    assertThat(bookings()).as("no booking row").isZero();
    assertThat(outboxRows()).as("no outbox row").isZero();
  }

  /** Cặp ranh giới của các ca trên: đúng giới hạn thì được nhận (E9). */
  @Test
  void theLimitsThemselvesAreAccepted() throws Exception {
    List<String> eight = new ArrayList<>();
    for (int i = 1; i <= 8; i++) {
      eight.add(String.valueOf(i).repeat(100));
    }

    create("alice", "k".repeat(100), body(eight, "t".repeat(50))).andExpect(status().isAccepted());

    assertThat(jdbc.queryForObject("select cardinality(seats) from booking", Integer.class)).isEqualTo(8);
    assertThat(jdbc.queryForObject("select length(payment_token) from booking", Integer.class)).isEqualTo(50);
    assertThat(jdbc.queryForObject("select length(idempotency_key) from booking", Integer.class)).isEqualTo(100);
  }

  /** Khóa là ASCII: một tiêu đề HTTP thật được giải mã theo ISO-8859-1 nên một byte UTF-8 của 'đ' thành ký tự điều khiển C1 (xem ADR 0010, Chưa kiểm). */
  @Test
  void aNonAsciiSeatIsAcceptedAndStoredAsSent() throws Exception {
    create("alice", "key-1", body("Ghế:1:1")).andExpect(status().isAccepted());

    assertThat(jdbc.queryForObject("select seats[1] from booking", String.class)).isEqualTo("Ghế:1:1");
  }

  private MvcResult withBearer(String token) throws Exception {
    return mvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(body("A:1:1")).header("Authorization", "Bearer " + token))
        .andReturn();
  }

  /** Ký tự điều khiển trong Authorization: StrictHttpFirewall từ chối trước khi bộ đọc token Bearer chạy (400, không có WWW-Authenticate; measured). */
  @Test
  void aBearerTokenWithControlCharactersIsRejectedByTheFirewallAndNotEchoed() throws Exception {
    MvcResult result = withBearer(MARK + (char) 1 + (char) 0);

    assertThat(result.getResponse().getStatus()).as(everything(result)).isEqualTo(400);
    assertThat(result.getResponse().getHeader("WWW-Authenticate")).isNull();
    assertThat(everything(result)).doesNotContain(MARK);
    assertThat(bookings()).isZero();
  }

  /** Token in được nhưng sai dạng hoặc không biết: 401 invalid_token với thông báo cố định của Spring Security; không giá trị nào lọt ra. */
  @Test
  void aMalformedOrUnknownBearerTokenIs401AndNotEchoed() throws Exception {
    for (String token : List.of(MARK + "%%", MARK, MARK.repeat(1000))) {
      MvcResult result = withBearer(token);

      assertThat(result.getResponse().getStatus()).as(everything(result)).isEqualTo(401);
      assertThat(result.getResponse().getHeader("WWW-Authenticate")).contains("error=\"invalid_token\"");
      assertThat(everything(result)).doesNotContain(MARK);
    }
    assertThat(bookings()).isZero();
  }

  @Test
  void aWrongContentTypeIs415WithAFixedBody() throws Exception {
    MvcResult result = mvc.perform(post("/api/bookings").header("Authorization", "Bearer alice").header("Idempotency-Key", KEY)
        .contentType("text/" + MARK).content(body("A:1:1"))).andReturn();

    assertThat(result.getResponse().getStatus()).as(text(result)).isEqualTo(415);
    assertThat(json(result).get("code").asString()).isEqualTo("UNSUPPORTED_MEDIA_TYPE");
    assertThat(everything(result)).doesNotContain(MARK);
    assertThat(bookings()).isZero();
  }

  @Test
  void aWrongMethodAndAnUnknownRouteAreFixedBodiesToo() throws Exception {
    MvcResult wrongMethod = mvc.perform(put("/api/bookings/" + MARK).header("Authorization", "Bearer alice")).andReturn();
    MvcResult unknownRoute = mvc.perform(get("/api/nothing/" + MARK).header("Authorization", "Bearer alice")).andReturn();

    assertThat(wrongMethod.getResponse().getStatus()).as(text(wrongMethod)).isEqualTo(405);
    assertThat(json(wrongMethod).get("code").asString()).isEqualTo("METHOD_NOT_ALLOWED");
    assertThat(everything(wrongMethod)).doesNotContain(MARK);
    assertThat(unknownRoute.getResponse().getStatus()).as(text(unknownRoute)).isEqualTo(404);
    assertThat(json(unknownRoute).get("code").asString()).isEqualTo("NOT_FOUND");
    assertThat(everything(unknownRoute)).doesNotContain(MARK);
  }
}
