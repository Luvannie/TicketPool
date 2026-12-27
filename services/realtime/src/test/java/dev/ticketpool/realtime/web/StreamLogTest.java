package dev.ticketpool.realtime.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import dev.ticketpool.realtime.app.SeatStatus;
import dev.ticketpool.realtime.app.StreamEvent.CloseReason;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Duration;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;

/** D11: one INFO line per open and per close, the metrics that count them, and nothing of the caller in either. */
@SmallStreams
@Timeout(60)
class StreamLogTest extends StreamIT {

  private static final Duration WAIT = Duration.ofSeconds(5);
  private static final String QUERY = "ZZQUERYZZ";
  private static final String SUBJECT = "ZZSUBJECTZZ";
  private static final String TOKEN = "user-" + SUBJECT;
  private static final Pattern OPENED = Pattern.compile("stream opened id=([0-9a-f]{8}) event=(" + EVENT + ") open=(\\d+)");
  private static final Pattern CLOSED = Pattern.compile("stream closed id=([0-9a-f]{8}) event=(" + EVENT + ") reason=([A-Z_]+) seconds=(\\d+) sent=(\\d+) open=(\\d+)");

  @Autowired MeterRegistry meters;

  private List<String> streamLines() {
    return messages().stream().filter(m -> m.startsWith("stream ")).toList();
  }

  @Test
  void logsOpenAndCloseWithoutTokenSubOrQuery() throws Exception {
    SseClient first = track(SseClient.open(port, "/api/realtime/events/" + EVENT + "/stream?q=" + QUERY, TOKEN));
    first.require(WAIT);
    SseClient second = track(SseClient.open(port, "/api/realtime/events/" + EVENT + "/stream?q=" + QUERY, TOKEN));
    second.require(WAIT);
    hub.publish(change(EVENT, SeatStatus.HELD, "A:1:1", 1, null));
    first.require(WAIT);
    hub.closeAll(CloseReason.RESTART);
    await().atMost(WAIT).until(() -> streamLines().size() == 4);

    List<String> lines = streamLines();
    Matcher open1 = OPENED.matcher(lines.get(0));
    Matcher open2 = OPENED.matcher(lines.get(1));
    assertThat(open1.matches()).as(lines.get(0)).isTrue();
    assertThat(open2.matches()).as(lines.get(1)).isTrue();
    assertThat(open1.group(1)).isNotEqualTo(open2.group(1));
    assertThat(open1.group(3)).isEqualTo("1");
    assertThat(open2.group(3)).isEqualTo("2");
    for (String line : lines.subList(2, 4)) {
      Matcher closed = CLOSED.matcher(line);
      assertThat(closed.matches()).as(line).isTrue();
      assertThat(closed.group(3)).isEqualTo("RESTART");
    }
    assertThat(List.of(lines.get(2), lines.get(3)).stream().map(l -> {
      Matcher m = CLOSED.matcher(l);
      m.matches();
      return m.group(6);
    }).sorted().toList()).containsExactly("0", "1");
    String all = String.join("\n", lines);
    assertThat(all).doesNotContain("Bearer").doesNotContain(TOKEN).doesNotContain(SUBJECT).doesNotContain(QUERY).doesNotContain("?");
    assertThat(String.join("\n", messages())).as("every line of the test, not only the stream lines")
        .doesNotContain("Bearer").doesNotContain(TOKEN).doesNotContain(SUBJECT).doesNotContain(QUERY).doesNotContain("?");
  }

  @Test
  void theMetricsCountOpenStreamsAndClosesByReasonAndFactsAreNotCountedHere() throws Exception {
    double closedBefore = counter("RESTART");
    SseClient client = open("alice");
    client.require(WAIT);

    assertThat(meters.get("realtime.streams.open").gauge().value()).isEqualTo(1.0);
    hub.closeAll(CloseReason.RESTART);
    await().atMost(WAIT).until(() -> hub.openCount() == 0);

    assertThat(meters.get("realtime.streams.open").gauge().value()).isEqualTo(0.0);
    assertThat(counter("RESTART")).isEqualTo(closedBefore + 1);
  }

  private double counter(String reason) {
    var counter = meters.find("realtime.streams.closed").tag("reason", reason).counter();
    return counter == null ? 0.0 : counter.count();
  }
}
