package dev.ticketpool.realtime.web;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ticketpool.realtime.web.RawHttp.Reply;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The 4b-2 class of errors that MockMvc cannot see: the request goes through the real Tomcat and the real filter chain before the API can
 * refuse it. application.yaml switches multipart and form-content handling off (as booking does); these tests pin what each switch buys.
 * Without them a multipart or form request gave a 500 with a stack trace on any path, and a form body with a bad escape put its value in the log.
 */
@SmallStreams
@Timeout(120)
class WireEdgeTest extends StreamIT {

  private static final String STREAM = "/api/realtime/events/" + EVENT + "/stream";

  private static String bearer(String token) {
    return "Authorization: Bearer " + token;
  }

  private static byte[] utf8(String text) {
    return text.getBytes(StandardCharsets.UTF_8);
  }

  private static void assertClean(Reply reply) {
    assertThat(reply.status()).as(reply.head()).isLessThan(500);
    assertThat(reply.body()).doesNotContain("at org.").doesNotContain("Exception");
  }

  /**
   * Boot mounts the multipart resolver unless spring.servlet.multipart.enabled is false, and the DispatcherServlet resolves it BEFORE it picks
   * a handler: a multipart Content-Type without a valid boundary is a MultipartException, and an anonymous health request gets a 500 with a stack trace.
   * The empty-boundary case is a Content-Type that cannot be parsed at all, so the health endpoint refuses it with 415.
   */
  @ParameterizedTest(name = "{0} -> health {1}")
  @CsvSource(delimiter = '|', value = {"multipart/form-data|200", "multipart/mixed|200", "multipart/form-data; boundary=|415"})
  void aMultipartContentTypeIsNeverParsedAndEveryRouteAnswersWithoutAnError(String contentType, int healthStatus) {
    String type = "Content-Type: " + contentType;

    Reply health = RawHttp.send(port, "GET", "/actuator/health", type);
    Reply streamHead = RawHttp.head(port, "GET", STREAM, bearer("alice"), type, "Accept: text/event-stream, application/problem+json;q=0.9");
    Reply postStream = RawHttp.send(port, "POST", STREAM, List.of(bearer("alice"), type), utf8("x"));
    Reply postHealth = RawHttp.send(port, "POST", "/actuator/health", List.of(type), utf8("x"));
    Reply unknown = RawHttp.send(port, "GET", "/api/realtime/nothing", bearer("alice"), type);

    assertThat(health.status()).as(health.head()).isEqualTo(healthStatus);
    assertThat(streamHead.status()).as(streamHead.head()).isEqualTo(200);
    assertThat(postStream.status()).as(postStream.head()).isEqualTo(405);
    assertThat(postHealth.status()).as(postHealth.head()).isEqualTo(405);
    assertThat(unknown.status()).as(unknown.head()).isEqualTo(404);
    for (Reply reply : List.of(health, postStream, postHealth, unknown)) {
      assertClean(reply);
    }
  }

  /**
   * Spring reads a form body through Tomcat's parameter parser BEFORE it checks the content type: a bad %-escape is an InvalidParameterException,
   * and its message carries the parameter value (and name) into the log. Only a route that reads the body can trigger it, so the stream path is probed
   * with a form POST and must answer 405 without reading it.
   */
  @ParameterizedTest(name = "form with a bad escape, {0} bytes of value")
  @ValueSource(ints = {0, 100_000, 1_500_000})
  void aFormBodyWithABadEscapeIsRefusedAndNeverEchoedIntoTheLog(int size) {
    Reply reply = RawHttp.send(port, "POST", STREAM, List.of(bearer("alice"), "Content-Type: application/x-www-form-urlencoded"), utf8("a=%zz" + "x".repeat(size)));

    assertThat(reply.status()).as(reply.head()).isEqualTo(405);
    assertClean(reply);
  }

  @Test
  void aFormBodyWithAHugeParameterNameAndABadEscapeIsRefusedAndNeverEchoedIntoTheLog() {
    Reply reply = RawHttp.send(port, "POST", STREAM, List.of(bearer("alice"), "Content-Type: application/x-www-form-urlencoded"), utf8("n".repeat(1_500_000) + "=%zz"));

    assertThat(reply.status()).as(reply.head()).isEqualTo(405);
    assertClean(reply);
  }

  /**
   * Boot's FormContentFilter runs BEFORE the security chain and parses the form body of PUT, PATCH and DELETE: a bad %-escape throws out of the filter
   * chain, Tomcat logs the stack trace (ERROR) even for an anonymous request, and the client gets the 401 of the ERROR dispatch. The API reads no form body.
   */
  @ParameterizedTest(name = "{0}")
  @ValueSource(strings = {"PUT", "PATCH", "DELETE"})
  void aFormBodyWithABadEscapeOnPutPatchOrDeleteIsAnswered405AndNeverLogged(String method) {
    String form = "a=%zz" + "x".repeat(100_000);
    String type = "Content-Type: application/x-www-form-urlencoded";

    Reply anonymous = RawHttp.send(port, method, "/actuator/health", List.of(type), utf8(form));
    Reply alice = RawHttp.send(port, method, STREAM, List.of(bearer("alice"), type), utf8(form));

    assertThat(anonymous.status()).as(anonymous.head()).isEqualTo(405);
    assertThat(alice.status()).as(alice.head()).isEqualTo(405);
    assertClean(anonymous);
    assertClean(alice);
    assertThat(hub.openCount()).isZero();
  }
}
