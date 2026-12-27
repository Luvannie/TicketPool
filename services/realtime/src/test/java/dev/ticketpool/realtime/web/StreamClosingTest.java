package dev.ticketpool.realtime.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import dev.ticketpool.realtime.app.SeatStatus;
import dev.ticketpool.realtime.app.StreamLimits;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;

/** Heartbeat, the container async timeout, the end of the token, overflow and a client that goes away. */
@SmallStreams
@Timeout(60)
class StreamClosingTest extends StreamIT {

  private static final Duration WAIT = Duration.ofSeconds(5);
  private static final Pattern VERSION = Pattern.compile("\"version\":(\\d+)");

  @Autowired StreamLimits limits;

  @Test
  void theLimitsComeFromTheProperties() {
    assertThat(limits).isEqualTo(new StreamLimits(5, 2, 3, Duration.ofMillis(300)));
  }

  @Test
  void heartbeatPingArrivesWithinTheConfiguredInterval() throws Exception {
    SseClient client = open("alice");
    SseClient.Frame ready = client.require(WAIT);

    SseClient.Frame first = client.require(WAIT);
    SseClient.Frame second = client.require(WAIT);

    assertThat(first.text()).isEqualTo(Golden.ping());
    assertThat(second.text()).isEqualTo(Golden.ping());
    long firstGap = (first.arrivedNanos() - ready.arrivedNanos()) / 1_000_000;
    long secondGap = (second.arrivedNanos() - first.arrivedNanos()) / 1_000_000;
    assertThat(firstGap).as("ms from ready to the first ping").isBetween(200L, 1000L);
    assertThat(secondGap).as("ms between two pings").isBetween(200L, 1000L);
  }

  @Test
  void aStreamOutlivesTheContainerAsyncTimeout() throws Exception {
    SseClient client = open("alice");
    client.require(WAIT);

    long deadline = System.nanoTime() + Duration.ofSeconds(3).toNanos();
    List<String> events = new ArrayList<>();
    while (System.nanoTime() < deadline) {
      SseClient.Frame frame = client.next(Duration.ofMillis(100));
      if (frame != null) {
        events.add(frame.event());
      }
    }

    assertThat(client.awaitEnd(Duration.ZERO)).as("the stream is still open after 3 s with a 1 s async timeout").isFalse();
    assertThat(events).as("pings during the 3 s").hasSizeGreaterThanOrEqualTo(5).containsOnly("ping");
    hub.publish(change(EVENT, SeatStatus.HELD, "A:1:1", 1, null));
    assertThat(drainUntil(client, "seats")).isNotNull();
  }

  @Test
  void theStreamEndsWithResyncTokenExpiredAtJwtExp() throws Exception {
    SseClient client = open("short");
    long opened = System.nanoTime();

    SseClient.Frame frame = drainUntil(client, "resync");

    assertThat(frame).isNotNull();
    assertThat(frame.text()).isEqualTo("event: resync\ndata: {\"reason\":\"TOKEN_EXPIRED\"}\n\n");
    long elapsed = (frame.arrivedNanos() - opened) / 1_000_000;
    assertThat(elapsed).as("ms from the request to the resync, with a token that expires after 1 s").isBetween(500L, 3000L);
    assertThat(client.awaitEnd(WAIT)).isTrue();
    assertThat(client.leftover()).isEmpty();
  }

  @Test
  void aFullQueueEndsTheStreamWithResyncOverflowAfterTheQueuedDeltas() throws Exception {
    SseClient client = open("alice");
    SseClient.Frame ready = client.require(WAIT);
    assertThat(ready.event()).isEqualTo("ready");

    int published = 0;
    while (hub.openCount() == 1 && published < 5000) {
      hub.publish(change(EVENT, SeatStatus.HELD, "A:1:1", ++published, null));
    }
    assertThat(hub.openCount()).as("the stream was closed by the overflow within %d deltas", published).isZero();

    List<SseClient.Frame> frames = new ArrayList<>();
    SseClient.Frame frame;
    while ((frame = client.next(WAIT)) != null) {
      frames.add(frame);
      if (frame.event().equals("resync")) {
        break;
      }
    }
    assertThat(frames).isNotEmpty();
    SseClient.Frame last = frames.get(frames.size() - 1);
    assertThat(last.text()).isEqualTo(Golden.resyncOverflow());
    List<Long> versions = new ArrayList<>();
    for (SseClient.Frame seen : frames.subList(0, frames.size() - 1)) {
      if (seen.event().equals("seats")) {
        Matcher m = VERSION.matcher(seen.data());
        assertThat(m.find()).isTrue();
        versions.add(Long.parseLong(m.group(1)));
      }
    }
    assertThat(versions).as("no delta is lost before the resync").isNotEmpty();
    for (int i = 0; i < versions.size(); i++) {
      assertThat(versions.get(i)).isEqualTo(i + 1L);
    }
    assertThat(client.awaitEnd(WAIT)).isTrue();
    assertThat(client.leftover()).isEmpty();
    assertThat(messages()).anyMatch(m -> m.startsWith("stream closed id=") && m.contains(" reason=OVERFLOW "));
  }

  @Test
  void aClientDisconnectFreesItsSlotWithinTwoHeartbeatsLogsReasonClientAndProducesNoErrorLine() throws Exception {
    SseClient client = open("alice");
    client.require(WAIT);
    assertThat(hub.openCount()).isEqualTo(1);

    long closed = System.nanoTime();
    client.close();
    await().pollInterval(Duration.ofMillis(10)).atMost(Duration.ofSeconds(5)).until(() -> hub.openCount() == 0);
    long freedAfterMs = (System.nanoTime() - closed) / 1_000_000;

    assertThat(freedAfterMs).as("ms from the client close to the freed slot: the first ping after the close is accepted by the kernel, the second one fails (heartbeat 300 ms)").isLessThan(1200);
    assertThat(messages()).anyMatch(m -> m.startsWith("stream closed id=") && m.contains(" reason=CLIENT "));
    assertThat(messages()).noneMatch(m -> m.contains("Unhandled") || m.contains("stream failed"));
  }

  private static SseClient.Frame drainUntil(SseClient client, String event) throws InterruptedException {
    long deadline = System.nanoTime() + Duration.ofSeconds(10).toNanos();
    while (System.nanoTime() < deadline) {
      SseClient.Frame frame = client.next(Duration.ofMillis(200));
      if (frame != null && frame.event().equals(event)) {
        return frame;
      }
    }
    return null;
  }
}
