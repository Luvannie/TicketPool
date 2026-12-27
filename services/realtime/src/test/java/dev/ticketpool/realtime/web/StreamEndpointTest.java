package dev.ticketpool.realtime.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import dev.ticketpool.realtime.app.SeatStatus;
import dev.ticketpool.realtime.app.StreamLimits;
import dev.ticketpool.realtime.app.StreamEvent.CloseReason;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/** The stream on a real port with the default limits: a heartbeat of 15 s, so the ready frame is the golden one. */
@Import(StubTokens.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "spring.kafka.bootstrap-servers=localhost:1")
@Timeout(60)
class StreamEndpointTest extends StreamIT {

  private static final Duration WAIT = Duration.ofSeconds(5);

  @Autowired StreamLimits limits;

  @Test
  void theDefaultLimitsAreTheOnesOfTheDesign() {
    assertThat(limits).isEqualTo(StreamLimits.defaults());
  }

  @Test
  void opensAStreamAndSendsReadyFirst() throws Exception {
    SseClient client = open("alice");

    assertThat(client.status()).isEqualTo(200);
    assertThat(client.header("Content-Type")).startsWith("text/event-stream");
    SseClient.Frame first = client.require(WAIT);
    assertThat(first.text()).isEqualTo(Golden.ready());
    assertThat(hub.openCount()).isEqualTo(1);
  }

  @Test
  void theFirstFrameArrivesWhileTheConnectionIsStillOpen() throws Exception {
    SseClient client = open("alice");

    SseClient.Frame ready = client.require(WAIT);

    assertThat(ready.event()).isEqualTo("ready");
    assertThat(client.awaitEnd(Duration.ofMillis(200))).as("the stream is still open after the first frame").isFalse();
  }

  @Test
  void theHeadersTellProxiesNotToBufferOrCacheAndAppearOnce() throws Exception {
    SseClient client = open("alice");
    client.require(WAIT);

    assertThat(client.response.headers().allValues("cache-control")).containsExactly("no-store");
    assertThat(client.response.headers().allValues("x-accel-buffering")).containsExactly("no");
    assertThat(client.header("Content-Type")).isEqualToIgnoringCase("text/event-stream;charset=UTF-8");
    assertThat(client.header("Transfer-Encoding")).isEqualTo("chunked");
  }

  @Test
  void aDeltaPublishedAfterReadyArrivesWithinAHundredMs() throws Exception {
    SseClient client = open("alice");
    client.require(WAIT);
    hub.publish(change(EVENT, SeatStatus.HELD, "Z:9:9", 1, null));
    client.require(WAIT);

    List<Long> millis = new ArrayList<>();
    for (int i = 0; i < 5; i++) {
      long published = System.nanoTime();
      hub.publish(change(EVENT, SeatStatus.HELD, "A:1:1", 6341, null));
      SseClient.Frame frame = client.require(WAIT);
      millis.add((frame.arrivedNanos() - published) / 1_000_000);
      assertThat(frame.text()).isEqualTo(Golden.held());
    }

    assertThat(millis).as("milliseconds from publish to arrival on the socket").allMatch(ms -> ms < 100);
  }

  @Test
  void framesOnTheSocketEqualTheGoldenFileByteForByte() throws Exception {
    SseClient client = open("alice");
    SseClient.Frame ready = client.require(WAIT);
    hub.publish(change(EVENT, SeatStatus.HELD, "A:1:1", 6341, null));
    SseClient.Frame held = client.require(WAIT);
    hub.publish(change(EVENT, SeatStatus.AVAILABLE, "C:4:15", 6342, "RELEASED"));
    SseClient.Frame released = client.require(WAIT);

    assertThat(ready.text() + held.text() + released.text()).isEqualTo(String.join("", Golden.frames().subList(0, 3)));
    assertThat(Golden.frames()).hasSize(5);
    assertThat(String.join("", Golden.frames())).isEqualTo(Golden.file());
  }

  @Test
  void aSeatKeyWithNonAsciiCharactersTravelsAsUtf8() throws Exception {
    SseClient client = open("alice");
    client.require(WAIT);

    hub.publish(change(EVENT, SeatStatus.HELD, "Ghế:Đ:1", 7, null));

    SseClient.Frame frame = client.require(WAIT);
    assertThat(frame.text()).isEqualTo("event: seats\ndata: {\"eventId\":\"" + EVENT + "\",\"status\":\"HELD\",\"seats\":[\"Ghế:Đ:1\"],\"version\":7}\n\n");
    assertThat(frame.text().getBytes(StandardCharsets.UTF_8)).contains("Ghế".getBytes(StandardCharsets.UTF_8));
  }

  @Test
  void aDeltaGoesOnlyToTheStreamsOfItsEvent() throws Exception {
    SseClient mine = open(EVENT, "alice");
    SseClient other = open(OTHER_EVENT, "alice");
    mine.require(WAIT);
    other.require(WAIT);

    hub.publish(change(OTHER_EVENT, SeatStatus.SOLD, "B:2:2", 9, null));

    assertThat(other.require(WAIT).data()).contains("\"status\":\"SOLD\"");
    assertThat(mine.next(Duration.ofMillis(300))).as("the other event's delta").isNull();
  }

  @ParameterizedTest(name = "Accept {0}")
  @ValueSource(strings = {"text/event-stream, application/problem+json;q=0.9", "text/event-stream", "*/*", "text/*"})
  void anAcceptThatTheStreamCanSatisfyStreams(String accept) throws Exception {
    SseClient client = open("alice", "Accept", accept);

    assertThat(client.status()).isEqualTo(200);
    assertThat(client.require(WAIT).text()).isEqualTo(Golden.ready());
  }

  @Test
  void noAcceptHeaderStreamsToo() throws Exception {
    SseClient client = open("alice");

    assertThat(client.status()).isEqualTo(200);
    assertThat(client.require(WAIT).event()).isEqualTo("ready");
  }

  @Test
  void aQueryStringOnTheStreamPathIsIgnored() throws Exception {
    SseClient client = track(SseClient.open(port, "/api/realtime/events/" + EVENT + "/stream?access_token=x&last=5", "alice"));

    assertThat(client.status()).isEqualTo(200);
    assertThat(client.require(WAIT).event()).isEqualTo("ready");
  }

  @ParameterizedTest(name = "closed for {0}")
  @ValueSource(strings = {"CLIENT", "ERROR"})
  void aStreamClosedForAReasonTheClientCannotActOnEndsWithoutAFrame(String reason) throws Exception {
    SseClient client = open("alice");
    client.require(WAIT);

    hub.closeAll(CloseReason.valueOf(reason));

    assertThat(client.awaitEnd(WAIT)).as("the response ends").isTrue();
    assertThat(client.drain()).as("no frame, not even a resync").isEmpty();
    assertThat(client.leftover()).isEmpty();
    await().atMost(WAIT).until(() -> hub.openCount() == 0);
  }

  @Test
  void closingTheStreamFromTheServerEndsTheResponse() throws Exception {
    SseClient client = open("alice");
    client.require(WAIT);

    hub.closeAll(CloseReason.RESTART);

    assertThat(client.require(WAIT).text()).isEqualTo("event: resync\ndata: {\"reason\":\"RESTART\"}\n\n");
    assertThat(client.awaitEnd(WAIT)).isTrue();
    assertThat(client.leftover()).isEmpty();
    await().atMost(WAIT).until(() -> hub.openCount() == 0);
  }
}
