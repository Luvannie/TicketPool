package dev.ticketpool.realtime.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import dev.ticketpool.realtime.web.RawHttp.Reply;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** What a client sees when the stream is refused: status, content type and code, never a value of its own request and never a stack trace. */
@SmallStreams
@Timeout(60)
class ProblemEdgeTest extends StreamIT {

  private static final String MARK = "ZZMARKERZZ";
  private static final String STREAM = "/api/realtime/events/" + EVENT + "/stream";

  private Reply get(String path, String... headers) {
    return RawHttp.send(port, "GET", path, headers);
  }

  private static String bearer(String token) {
    return "Authorization: Bearer " + token;
  }

  private static void assertProblem(Reply reply, int status, String code) {
    assertThat(reply.status()).as(reply.head()).isEqualTo(status);
    assertThat(reply.header("Content-Type")).startsWith("application/problem+json");
    assertThat(reply.body()).contains("\"status\":" + status).contains("\"code\":\"" + code + "\"").doesNotContain(MARK).doesNotContain("at org.");
  }

  @ParameterizedTest(name = "{0}")
  @ValueSource(strings = {"not-a-uuid", "ZZMARKERZZ", "%20", "1-1-1-1-1", "e0000000-0000-4000-8000-00000000000g", "e0000000-0000-4000-8000-0000000000011"})
  void invalidEventIdIs400ProblemJson(String id) {
    Reply reply = get("/api/realtime/events/" + id + "/stream", bearer("alice"), "Accept: text/event-stream, application/problem+json;q=0.9");

    assertProblem(reply, 400, "INVALID_EVENT_ID");
    assertThat(hub.openCount()).isZero();
  }

  @Test
  void aHugeInvalidEventIdIsRefusedAndNeverEchoedIntoTheLog() {
    Reply reply = get("/api/realtime/events/" + MARK + "e".repeat(4000) + "/stream", bearer("alice"), "Accept: text/event-stream, application/problem+json;q=0.9");

    assertProblem(reply, 400, "INVALID_EVENT_ID");
    assertThat(messages()).noneMatch(m -> m.contains(MARK));
  }

  @Test
  void anUpperCaseEventIdIsTheSameEventAsTheLowerCaseOne() throws Exception {
    SseClient client = track(SseClient.open(port, "/api/realtime/events/" + EVENT.toString().toUpperCase() + "/stream", "alice"));

    assertThat(client.status()).isEqualTo(200);
    assertThat(client.require(Duration.ofSeconds(5)).event()).isEqualTo("ready");
    assertThat(hub.openCount()).isEqualTo(1);
  }

  @Test
  void notReadyIs503ProblemJsonWithRetryAfter() {
    hub.setReady(false);

    Reply reply = get(STREAM, bearer("alice"), "Accept: text/event-stream, application/problem+json;q=0.9");

    assertProblem(reply, 503, "NOT_READY");
    assertThat(reply.header("Retry-After")).isEqualTo("5");
  }

  @Test
  void notReadyStaysA503WhenTheAcceptCannotCarryTheProblemBody() {
    hub.setReady(false);

    Reply reply = get(STREAM, bearer("alice"), "Accept: text/event-stream");

    assertThat(reply.status()).as(reply.head()).isEqualTo(503);
    assertThat(reply.header("Retry-After")).isEqualTo("5");
    assertThat(reply.header("Content-Type")).as("Spring 7.1.1 writes a ProblemDetail as problem+json whatever the Accept says").startsWith("application/problem+json");
    assertThat(reply.body()).contains("\"code\":\"NOT_READY\"").doesNotContain("at org.");
  }

  @Test
  void overCapIs503StreamCapacity() throws Exception {
    open("alice");
    open("alice");
    open("bob");
    open("bob");
    open("carol");
    await().atMost(Duration.ofSeconds(5)).until(() -> hub.openCount() == 5);

    Reply reply = get(STREAM, bearer("dave"), "Accept: text/event-stream, application/problem+json;q=0.9");

    assertProblem(reply, 503, "STREAM_CAPACITY");
    assertThat(reply.header("Retry-After")).isEqualTo("5");
    assertThat(hub.openCount()).isEqualTo(5);
  }

  @Test
  void perUserCapIs503() throws Exception {
    open("alice");
    open("alice");
    await().atMost(Duration.ofSeconds(5)).until(() -> hub.openCount() == 2);

    Reply refused = get(STREAM, bearer("alice"), "Accept: text/event-stream, application/problem+json;q=0.9");
    SseClient other = open("bob");

    assertProblem(refused, 503, "STREAM_CAPACITY");
    assertThat(refused.header("Retry-After")).isEqualTo("5");
    assertThat(other.status()).isEqualTo(200);
  }

  @Test
  void aSlotFreedByAClosedStreamCanBeUsedAgain() throws Exception {
    SseClient first = open("alice");
    open("alice");
    first.require(Duration.ofSeconds(5));
    assertThat(get(STREAM, bearer("alice")).status()).isEqualTo(503);

    first.close();
    await().atMost(Duration.ofSeconds(5)).until(() -> hub.openCount() == 1);

    assertThat(open("alice").status()).isEqualTo(200);
  }

  @ParameterizedTest(name = "Accept {0}")
  @ValueSource(strings = {"application/xml", "text/html", "text/plain", "garbage", "application/json", "application/problem+json"})
  void anAcceptThatTheStreamCannotSatisfyIs406BeforeAnyStreamStarts(String accept) {
    Reply reply = RawHttp.send(port, "GET", STREAM, Duration.ofSeconds(3), bearer("alice"), "Accept: " + accept);

    assertThat(reply.status()).as(reply.head()).isEqualTo(406);
    if (accept.equals("garbage")) {
      assertThat(reply.body()).as("an Accept header that is not a media type at all has no problem body").isEmpty();
    } else {
      assertThat(reply.header("Content-Type")).startsWith("application/problem+json");
      assertThat(reply.body()).contains("\"code\":\"NOT_ACCEPTABLE\"").doesNotContain("event:").doesNotContain("at org.").doesNotContain(accept);
    }
    verify(hub, never()).subscribe(any(), any(), any());
    assertThat(hub.openCount()).isZero();
    assertThat(messages()).noneMatch(m -> m.startsWith("stream opened"));
  }

  @Test
  void anUnreadableTokenIs401WithAnEmptyBodyAndTheHubIsNotTouched() {
    Reply reply = get(STREAM, bearer("garbage"), "Accept: text/event-stream, application/problem+json;q=0.9");

    assertThat(reply.status()).isEqualTo(401);
    assertThat(reply.body()).isEmpty();
    verify(hub, never()).subscribe(any(), any(), any());
  }

  @ParameterizedTest(name = "{0}")
  @ValueSource(strings = {"no-subject", "no-expiry"})
  void aTokenWithoutASubjectOrAnExpiryIs401BecauseTheStreamCannotBeBoundedByIt(String token) {
    Reply reply = get(STREAM, bearer(token), "Accept: text/event-stream, application/problem+json;q=0.9");

    assertThat(reply.status()).as(reply.head()).isEqualTo(401);
    assertThat(reply.header("WWW-Authenticate")).startsWith("Bearer");
    assertThat(reply.body()).isEmpty();
    verify(hub, never()).subscribe(any(), any(), any());
  }

  @Test
  void aMethodThatIsNotGetIs405ProblemJsonWithFixedText() {
    Reply reply = RawHttp.send(port, "DELETE", STREAM, java.util.List.of(bearer("alice")), null);

    assertThat(reply.status()).as(reply.head()).isEqualTo(405);
    assertThat(reply.header("Content-Type")).startsWith("application/problem+json");
    assertThat(reply.body()).contains("\"code\":\"METHOD_NOT_ALLOWED\"").doesNotContain("DELETE").doesNotContain("at org.");
  }

  @ParameterizedTest(name = "{0}")
  @ValueSource(strings = {"/api/realtime/nothing", "/api/realtime/events/" + MARK + "/other", "/" + MARK})
  void anUnknownPathIs404ProblemJsonThatDoesNotEchoThePath(String path) {
    Reply reply = get(path, bearer("alice"));

    assertProblem(reply, 404, "NOT_FOUND");
  }
}
