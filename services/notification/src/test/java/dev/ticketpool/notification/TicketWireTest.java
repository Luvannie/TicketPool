package dev.ticketpool.notification;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ticketpool.messaging.EnvelopeCodec;
import dev.ticketpool.notification.RawHttp.Reply;
import dev.ticketpool.notification.messaging.BookingEventHandler;
import dev.ticketpool.notification.persistence.NotificationRepository;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

/**
 * What MockMvc cannot show: the request goes through the real Tomcat and the real filter chain, on a raw socket, so the exact bytes come back.
 * The 404 of "someone else's", "no such booking", "a booking that never got a row" and "not an id" is compared over status line, every header but
 * Date, and body.
 */
@ExtendWith(OutputCaptureExtension.class)
@Timeout(120)
class TicketWireTest extends HttpTest {

  private static final String ADDRESS = "zz-wire@example.test";
  private static final Pattern ERROR_LINE = Pattern.compile("^\\S+ \\[[^\\]]*\\] ERROR ", Pattern.MULTILINE);
  private static final int LINE_LIMIT = 1000;

  @Autowired NotificationRepository repo;
  @Autowired BookingEventHandler handler;
  @Autowired EnvelopeCodec codec;

  private UUID id;

  @BeforeEach
  void aliceHasATicket() {
    id = UUID.randomUUID();
    repo.insert(booking(id, ADDRESS));
  }

  private Reply call(String method, String token, Object bookingId, String... headers) {
    return raw(method, token, "/api/notifications/" + bookingId + "/ticket", headers);
  }

  private Reply raw(String method, String token, String path, String... headers) {
    List<String> all = new ArrayList<>();
    if (token != null) {
      all.add("Authorization: Bearer " + token);
    }
    all.addAll(List.of(headers));
    return RawHttp.send(port, method, path, all, null);
  }

  private static byte[] utf8(String text) {
    return text.getBytes(StandardCharsets.UTF_8);
  }

  private static void assertQuiet(CapturedOutput output) {
    assertThat(ERROR_LINE.matcher(output.getAll()).find()).as("an ERROR line in the log").isFalse();
    assertThat(output.getAll().lines().mapToInt(String::length).max().orElse(0)).as("longest log line").isLessThan(LINE_LIMIT);
  }

  private static void assertNoStackTrace(Reply reply) {
    assertThat(reply.status()).as(reply.head()).isLessThan(500);
    assertThat(reply.body()).doesNotContain("at org.").doesNotContain("Exception");
  }

  /** A booking the service heard about (any other event type) but never stored: no row, and the same answer as for everything else. */
  private UUID bookingWithoutARow() throws Exception {
    UUID bookingId = UUID.randomUUID();
    handler.handle(codec.read(EventJson.envelope(UUID.randomUUID(), "BookingFailed", bookingId, "\"bookingId\":\"" + bookingId + "\"")));
    assertThat(jdbc.queryForObject("select count(*) from notification where booking_id = ?", Integer.class, bookingId)).isZero();
    return bookingId;
  }

  @ParameterizedTest
  @ValueSource(strings = {"GET", "HEAD"})
  void noTicketForAnyReasonIsTheSameAnswerByteForByte(String method) throws Exception {
    UUID noRow = bookingWithoutARow();
    Reply missing = call(method, "alice", UUID.randomUUID());

    Map<String, Reply> others = new LinkedHashMap<>();
    others.put("bob, someone else's ticket", call(method, "bob", id));
    others.put("olivia, someone else's ticket", call(method, "olivia", id));
    others.put("a token without sub", call(method, "no-subject", id));
    others.put("alice, a booking with no row", call(method, "alice", noRow));
    others.put("admin, a booking with no row", call(method, "admin", noRow));
    others.put("alice, not an id", call(method, "alice", "abc"));
    others.put("alice, an id of 4000 characters", call(method, "alice", "x".repeat(4000)));
    others.put("alice, an e-mail address as id", call(method, "alice", ADDRESS));

    assertThat(missing.status()).as(missing.head()).isEqualTo(404);
    assertThat(missing.header("Content-Type")).startsWith("application/problem+json");
    others.forEach((why, reply) -> assertThat(reply.withoutDate()).as(why).isEqualTo(missing.withoutDate()));
    if (method.equals("GET")) {
      assertThat(missing.body()).contains("\"code\":\"TICKET_NOT_FOUND\"").doesNotContain(id.toString()).doesNotContain(noRow.toString()).doesNotContain("zz-");
    } else {
      assertThat(missing.body()).isEmpty();
    }
  }

  @Test
  void theOwnerAndAnAdminGetTheTicketOnGetAndHeadWithoutABodyOnHead() throws Exception {
    Reply get = call("GET", "alice", id);
    Reply head = call("HEAD", "alice", id);
    Reply admin = call("GET", "admin", id);

    assertThat(get.status()).as(get.head()).isEqualTo(200);
    assertThat(get.header("Content-Type")).startsWith("application/json");
    assertThat(admin.body()).isEqualTo(get.body());
    assertThat(head.status()).as(head.head()).isEqualTo(200);
    assertThat(head.body()).isEmpty();
    assertThat(head.header("Content-Length")).isEqualTo(String.valueOf(get.body().getBytes(StandardCharsets.UTF_8).length));
  }

  /** The 406 comes from the mapping, before the controller reads the row, so it cannot say whether the booking exists or whose it is. */
  @ParameterizedTest
  @ValueSource(strings = {"text/html", "application/xml", "text/plain", "image/png", "text/html, application/xhtml+xml"})
  void anAcceptThatCannotBeServedIsTheSame406ForEveryIdAndNeverCarriesATicket(String accept) throws Exception {
    Reply own = call("GET", "alice", id, "Accept: " + accept);

    assertThat(own.status()).as(own.head()).isEqualTo(406);
    assertThat(own.head() + own.body()).doesNotContain("A:1:1").doesNotContain(id.toString());
    for (Reply other : List.of(call("GET", "bob", id, "Accept: " + accept), call("GET", "alice", UUID.randomUUID(), "Accept: " + accept),
        call("GET", "alice", "abc", "Accept: " + accept), call("GET", "admin", id, "Accept: " + accept), call("HEAD", "alice", id, "Accept: " + accept))) {
      assertThat(other.status()).as(other.head()).isEqualTo(406);
    }
    assertThat(call("GET", "bob", id, "Accept: " + accept).withoutDate()).isEqualTo(own.withoutDate());
    assertThat(call("GET", "alice", UUID.randomUUID(), "Accept: " + accept).withoutDate()).isEqualTo(own.withoutDate());
    assertThat(call("GET", "alice", "abc", "Accept: " + accept).withoutDate()).isEqualTo(own.withoutDate());
  }

  @Test
  void optionsIsTheSameForEveryIdAndNeedsAToken() throws Exception {
    Reply own = call("OPTIONS", "alice", id);

    assertThat(own.status()).as(own.head()).isEqualTo(200);
    assertThat(own.header("Allow")).isEqualTo("GET,HEAD,OPTIONS");
    for (Reply other : List.of(call("OPTIONS", "bob", id), call("OPTIONS", "alice", UUID.randomUUID()), call("OPTIONS", "alice", "abc"),
        call("OPTIONS", "admin", id))) {
      assertThat(other.withoutDate()).isEqualTo(own.withoutDate());
    }
    assertThat(call("OPTIONS", null, id).status()).isEqualTo(401);
  }

  /** The 401 does not depend on the id either. */
  @Test
  void withoutAValidTokenEveryIdIsTheSame401() throws Exception {
    Reply none = call("GET", null, id);

    assertThat(none.status()).as(none.head()).isEqualTo(401);
    assertThat(call("GET", null, UUID.randomUUID()).withoutDate()).isEqualTo(none.withoutDate());
    assertThat(call("GET", null, "abc").withoutDate()).isEqualTo(none.withoutDate());
    assertThat(call("GET", "nobody", id).status()).isEqualTo(401);
    assertThat(call("GET", "nobody", UUID.randomUUID()).withoutDate()).isEqualTo(call("GET", "nobody", id).withoutDate());
  }

  /** The mapping and the converter answer before the controller runs, so a database outage changes none of these. */
  @Test
  void whatTheControllerNeverSeesIsAnsweredWhileTheDatabaseIsDown() throws Exception {
    jdbc.execute("alter table notification rename to notification_away");
    Reply notAcceptable;
    Reply notAnId;
    Reply wrongMethod;
    Reply realId;
    try {
      notAcceptable = call("GET", "alice", id, "Accept: text/html");
      notAnId = call("GET", "alice", "abc");
      wrongMethod = call("POST", "alice", id);
      realId = call("GET", "alice", id);
    } finally {
      jdbc.execute("alter table notification_away rename to notification");
    }

    assertThat(notAcceptable.status()).as(notAcceptable.head()).isEqualTo(406);
    assertThat(notAnId.status()).as(notAnId.head()).isEqualTo(404);
    assertThat(wrongMethod.status()).as(wrongMethod.head()).isEqualTo(405);
    assertThat(realId.status()).as(realId.head()).isEqualTo(500);
  }

  /**
   * Boot mounts the multipart resolver unless spring.servlet.multipart.enabled is false, and the DispatcherServlet resolves it BEFORE it picks a
   * handler: a multipart Content-Type without a valid boundary is a MultipartException, which was a 500 with a stack trace on any path.
   */
  @ParameterizedTest(name = "{0} -> health {1}")
  @CsvSource(delimiter = '|', value = {"multipart/form-data|200", "multipart/mixed|200", "multipart/form-data; boundary=|415"})
  void aMultipartContentTypeIsNeverParsedAndEveryRouteAnswersWithoutAnError(String contentType, int healthStatus, CapturedOutput output) throws Exception {
    String type = "Content-Type: " + contentType;
    UUID missing = UUID.randomUUID();

    Reply health = raw("GET", null, "/actuator/health", type);
    Reply own = call("GET", "alice", id, type);
    Reply notFound = call("GET", "alice", missing, type);
    Reply notAnId = call("GET", "alice", "abc", type);
    Reply post = RawHttp.send(port, "POST", "/api/notifications/" + id + "/ticket", List.of("Authorization: Bearer alice", type), utf8("x"));
    Reply unknown = raw("GET", "alice", "/api/notifications/nothing", type);
    Reply anonymous = call("GET", null, id, type);

    assertThat(health.status()).as(health.head()).isEqualTo(healthStatus);
    assertThat(own.status()).as(own.head()).isEqualTo(200);
    assertThat(notFound.status()).as(notFound.head()).isEqualTo(404);
    assertThat(notAnId.status()).as(notAnId.head()).isEqualTo(404);
    assertThat(post.status()).as(post.head()).isEqualTo(405);
    assertThat(unknown.status()).as(unknown.head()).isEqualTo(404);
    assertThat(anonymous.status()).as(anonymous.head()).isEqualTo(401);
    for (Reply reply : List.of(health, notFound, notAnId, post, unknown, anonymous)) {
      assertNoStackTrace(reply);
    }
    assertQuiet(output);
  }

  /**
   * Spring reads a form body through Tomcat's parameter parser BEFORE it checks the content type: a bad %-escape is an InvalidParameterException whose
   * message carries the parameter value into the log. No route here reads a body, so a form POST must be answered 405 without reading it.
   */
  @ParameterizedTest(name = "form with a bad escape, {0} bytes of value")
  @ValueSource(ints = {0, 100_000, 1_500_000})
  void aFormBodyWithABadEscapeIsRefusedAndNeverEchoedIntoTheLog(int size, CapturedOutput output) throws Exception {
    String form = "zz-form=%zz" + "x".repeat(size);

    Reply reply = RawHttp.send(port, "POST", "/api/notifications/" + id + "/ticket",
        List.of("Authorization: Bearer alice", "Content-Type: application/x-www-form-urlencoded"), utf8(form));

    assertThat(reply.status()).as(reply.head()).isEqualTo(405);
    assertNoStackTrace(reply);
    assertQuiet(output);
    assertThat(output.getAll()).doesNotContain("zz-form");
  }

  @Test
  void aFormBodyWithAHugeParameterNameAndABadEscapeIsRefusedAndNeverEchoedIntoTheLog(CapturedOutput output) throws Exception {
    Reply reply = RawHttp.send(port, "POST", "/api/notifications/" + id + "/ticket",
        List.of("Authorization: Bearer alice", "Content-Type: application/x-www-form-urlencoded"), utf8("n".repeat(1_500_000) + "=%zz"));

    assertThat(reply.status()).as(reply.head()).isEqualTo(405);
    assertNoStackTrace(reply);
    assertQuiet(output);
  }

  /**
   * Boot's FormContentFilter runs BEFORE the security chain and parses the form body of PUT, PATCH and DELETE: a bad %-escape throws out of the
   * filter chain, Tomcat logs the stack trace (ERROR) even for an anonymous request, and the client gets the 401 of the ERROR dispatch.
   */
  @ParameterizedTest(name = "{0}")
  @ValueSource(strings = {"PUT", "PATCH", "DELETE"})
  void aFormBodyWithABadEscapeOnPutPatchOrDeleteIsAnswered405AndNeverLogged(String method, CapturedOutput output) throws Exception {
    byte[] form = utf8("zz-form=%zz" + "x".repeat(100_000));
    List<String> type = List.of("Content-Type: application/x-www-form-urlencoded");

    Reply anonymous = RawHttp.send(port, method, "/actuator/health", type, form);
    Reply alice = RawHttp.send(port, method, "/api/notifications/" + id + "/ticket", List.of("Authorization: Bearer alice", type.get(0)), form);

    assertThat(anonymous.status()).as(anonymous.head()).isEqualTo(405);
    assertThat(alice.status()).as(alice.head()).isEqualTo(405);
    assertNoStackTrace(anonymous);
    assertNoStackTrace(alice);
    assertQuiet(output);
    assertThat(output.getAll()).doesNotContain("zz-form");
  }

  /**
   * Refused before any controller: StrictHttpFirewall (a semicolon, a double slash, dot segments) answers through the ERROR dispatch, which gives a
   * bare 401 even with a valid token; Tomcat refuses an encoded slash or backslash, a NUL, a bad escape and a request line over 8 KB with its own HTML.
   * Measured, then pinned. Whatever the status, nothing the client sent is in the answer and the token's owner makes no difference.
   */
  @ParameterizedTest(name = "{0} -> {1}")
  @CsvSource(delimiter = '|', value = {
      "/api/notifications/zz-wire@example.test%2F/ticket|400",
      "/api/notifications/%2F/ticket|400",
      "/api/notifications/ID%2f/ticket|400",
      "/api/notifications/ID%2Fticket|400",
      "/api/notifications/zz-wire@example.test%5C/ticket|400",
      "/api/notifications/zz-wire%00@example.test/ticket|400",
      "/api/notifications/zz-wire%zz@example.test/ticket|400",
      "/api/notifications//ID/ticket|401",
      "/api/notifications/zz-wire@example.test//ticket|401",
      "/api/notifications/ID;zz-wire=example.test/ticket|401",
      "/api/notifications/zz-wire@example.test/../ID/ticket|401",
      "/api/notifications/%2e%2e/ID/ticket|401"})
  void aPathRefusedBeforeTheApplicationEchoesNothingAndIsTheSameForEveryCaller(String template, int status, CapturedOutput output) throws Exception {
    String path = template.replace("ID", id.toString());

    Reply alice = raw("GET", "alice", path);
    Reply bob = raw("GET", "bob", path);
    Reply anonymous = raw("GET", null, path);

    assertThat(alice.status()).as(alice.head()).isEqualTo(status);
    assertThat(bob.withoutDate()).isEqualTo(alice.withoutDate());
    for (Reply reply : List.of(alice, bob, anonymous)) {
      assertThat(reply.head() + reply.body()).doesNotContain("zz-wire").doesNotContain("example.test").doesNotContain(id.toString()).doesNotContain("alice");
    }
    assertQuiet(output);
  }

  @ParameterizedTest(name = "{0} characters")
  @ValueSource(ints = {9000, 100_000})
  void aRequestLineOverTheTomcatLimitIsRefusedWithoutEchoingIt(int length, CapturedOutput output) throws Exception {
    String path = "/api/notifications/zz-wire@example.test" + "x".repeat(length) + "/ticket";

    Reply withToken = raw("GET", "alice", path);
    Reply withoutToken = raw("GET", null, path);

    assertThat(withToken.status()).as(withToken.head()).isEqualTo(414);
    assertThat(withoutToken.withoutDate()).isEqualTo(withToken.withoutDate());
    assertThat(withToken.head() + withToken.body()).doesNotContain("zz-wire").doesNotContain("xxxx");
    assertQuiet(output);
  }

  /** Spring turns a blank path id into null, which is a missing path variable (400), not a type mismatch (404): booking measured the same. */
  @ParameterizedTest
  @ValueSource(strings = {"%20", "%20%20"})
  void aBlankIdIs400AndEveryOtherNonIdIs404(String blank) throws Exception {
    Reply aliceBlank = call("GET", "alice", blank);
    Reply bobBlank = call("GET", "bob", blank);

    assertThat(aliceBlank.status()).as(aliceBlank.head()).isEqualTo(400);
    assertThat(aliceBlank.header("Content-Type")).startsWith("application/problem+json");
    assertThat(aliceBlank.body()).contains("\"code\":\"INVALID_REQUEST\"");
    assertThat(bobBlank.withoutDate()).isEqualTo(aliceBlank.withoutDate());
    assertThat(call("GET", "alice", "abc").status()).isEqualTo(404);
  }

  /** The firewall reads Accept inside the filter chain, so a control character in it never reaches the controller (or ProblemAdvice). */
  @Test
  void anAcceptWithAControlCharacterIsRefusedInTheFilterChainWithoutAnEcho(CapturedOutput output) throws Exception {
    String c1 = "" + (char) 0xC4 + (char) 0x91;

    Reply inTheChain = call("GET", "alice", id, "Accept: zz-wire" + c1);
    Reply foreign = call("GET", "bob", id, "Accept: zz-wire" + c1);
    Reply inTomcat = call("GET", "alice", id, "Accept: zz-wire" + (char) 127);

    assertThat(inTheChain.status()).as(inTheChain.head()).isEqualTo(400);
    assertThat(inTheChain.body()).isEmpty();
    assertThat(foreign.withoutDate()).isEqualTo(inTheChain.withoutDate());
    assertThat(inTomcat.status()).as(inTomcat.head()).isEqualTo(400);
    for (Reply reply : List.of(inTheChain, inTomcat)) {
      assertThat(reply.head() + reply.body()).doesNotContain("zz-wire").doesNotContain("A:1:1");
    }
    assertQuiet(output);
  }

  /**
   * What produces does and does not enforce (measured, pinned): a value Spring cannot parse is 406 with no body; q=0 is not honoured, as in
   * realtime (ADR 0013); and an Accept of only application/problem+json gets the ticket, labelled application/problem+json, because the controller
   * lists that type so that errors can be written to such a client.
   */
  @Test
  void whatTheProducesRuleDoesNotEnforce() throws Exception {
    Reply garbage = call("GET", "alice", id, "Accept: garbage");
    Reply zero = call("GET", "alice", id, "Accept: application/json;q=0");
    Reply onlyProblem = call("GET", "alice", id, "Accept: application/problem+json");
    Reply onlyProblemForeign = call("GET", "bob", id, "Accept: application/problem+json");

    assertThat(garbage.status()).as(garbage.head()).isEqualTo(406);
    assertThat(garbage.body()).isEmpty();
    assertThat(call("GET", "bob", id, "Accept: garbage").withoutDate()).isEqualTo(garbage.withoutDate());
    assertThat(zero.status()).as(zero.head()).isEqualTo(200);
    assertThat(onlyProblem.status()).as(onlyProblem.head()).isEqualTo(200);
    assertThat(onlyProblem.header("Content-Type")).startsWith("application/problem+json");
    assertThat(onlyProblemForeign.status()).as(onlyProblemForeign.head()).isEqualTo(404);
  }

  @Test
  void aPreflightIsTheSameForEveryId() throws Exception {
    List<String> cors = List.of("Origin: http://other.test", "Access-Control-Request-Method: GET");
    Reply own = RawHttp.send(port, "OPTIONS", "/api/notifications/" + id + "/ticket", withToken("alice", cors), null);

    for (Reply other : List.of(RawHttp.send(port, "OPTIONS", "/api/notifications/" + id + "/ticket", withToken("bob", cors), null),
        RawHttp.send(port, "OPTIONS", "/api/notifications/" + UUID.randomUUID() + "/ticket", withToken("alice", cors), null),
        RawHttp.send(port, "OPTIONS", "/api/notifications/abc/ticket", withToken("alice", cors), null))) {
      assertThat(other.withoutDate()).isEqualTo(own.withoutDate());
    }
    assertThat(RawHttp.send(port, "OPTIONS", "/api/notifications/" + id + "/ticket", cors, null).status()).isEqualTo(401);
  }

  private static List<String> withToken(String token, List<String> headers) {
    List<String> all = new ArrayList<>(headers);
    all.add("Authorization: Bearer " + token);
    return all;
  }
}
