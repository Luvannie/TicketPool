package dev.ticketpool.realtime.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import dev.ticketpool.realtime.web.RawHttp.Reply;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Only GET opens a stream. A HEAD request used to run the GET handler: Tomcat swallows the body of a HEAD answer, so no write ever failed when the
 * client left and the hub slot stayed taken until the token's exp (review 5a, B-F4). Real port, real Tomcat, the hub is a spy.
 */
@SmallStreams
@Timeout(60)
class StreamMethodTest extends StreamIT {

  private static final String STREAM = "/api/realtime/events/" + EVENT + "/stream";
  private static final String ACCEPT = "Accept: text/event-stream, application/problem+json;q=0.9";
  private static final int HEADS = 10;

  private static String bearer(String token) {
    return "Authorization: Bearer " + token;
  }

  @Test
  void headIsRefusedWith405AndAllowGetAndNeverTakesASlot() {
    for (int i = 1; i <= HEADS; i++) {
      Reply reply = RawHttp.head(port, "HEAD", STREAM, bearer("alice"), ACCEPT);

      assertThat(reply.status()).as("HEAD %d answered:%n%s%nopen streams in the hub: %d", i, reply.head(), hub.openCount()).isEqualTo(405);
      assertThat(reply.header("Allow")).isEqualTo("GET");
      assertThat(reply.header("Content-Type")).doesNotContain("event-stream");
    }

    sleep(1500);
    assertThat(hub.openCount()).as("slots held 1.5 s after ten HEAD requests whose clients are gone (five heartbeats of 300 ms)").isZero();
    verify(hub, never()).subscribe(any(), any(), any());
    assertThat(messages()).noneMatch(m -> m.startsWith("stream opened"));
  }

  @Test
  void tenHeadRequestsLeaveTheWholePerUserCapFreeAndGetStillStreams() throws Exception {
    for (int i = 1; i <= HEADS; i++) {
      RawHttp.head(port, "HEAD", STREAM, bearer("alice"), ACCEPT);
    }

    SseClient first = open("alice");
    SseClient second = open("alice");

    assertThat(first.status()).isEqualTo(200);
    assertThat(second.status()).isEqualTo(200);
    assertThat(first.require(Duration.ofSeconds(5)).event()).isEqualTo("ready");
    assertThat(second.require(Duration.ofSeconds(5)).event()).isEqualTo("ready");
    assertThat(hub.openCount()).as("the two GET streams are the only ones open (per-user cap is 2)").isEqualTo(2);
  }

  @ParameterizedTest(name = "{0}")
  @ValueSource(strings = {"POST", "PUT", "PATCH", "DELETE"})
  void everyOtherWritingMethodIs405ProblemJsonAndNeverSubscribes(String method) {
    Reply reply = RawHttp.send(port, method, STREAM, List.of(bearer("alice"), ACCEPT), null);

    assertThat(reply.status()).as(reply.head()).isEqualTo(405);
    assertThat(reply.header("Content-Type")).startsWith("application/problem+json");
    assertThat(reply.body()).contains("\"code\":\"METHOD_NOT_ALLOWED\"");
    assertThat(reply.header("Allow")).isEqualTo("GET");
    verify(hub, never()).subscribe(any(), any(), any());
  }

  @Test
  void optionsAnswersTheAllowListAndNeverSubscribes() {
    Reply reply = RawHttp.send(port, "OPTIONS", STREAM, List.of(bearer("alice")), null);

    assertThat(reply.status()).as(reply.head()).isEqualTo(200);
    assertThat(reply.header("Allow")).as("Spring lists HEAD for every GET mapping; the HEAD answer itself is 405").isEqualTo("GET,HEAD,OPTIONS");
    assertThat(reply.header("Content-Type")).doesNotContain("event-stream");
    verify(hub, never()).subscribe(any(), any(), any());
    assertThat(hub.openCount()).isZero();
  }
}
