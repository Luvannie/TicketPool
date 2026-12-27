package dev.ticketpool.realtime.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ch.qos.logback.classic.spi.ILoggingEvent;
import dev.ticketpool.realtime.app.StreamEvent.CloseReason;
import dev.ticketpool.realtime.app.Subscription;
import dev.ticketpool.realtime.web.RawHttp.Reply;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/** What the service does when it is the one that fails: a failure before the first byte is a 500 with no detail, a failure after it ends the stream. */
@SmallStreams
@Timeout(60)
class FailureTest extends StreamIT {

  private static final String MARK = "ZZMARKERZZ";
  private static final String STREAM = "/api/realtime/events/" + EVENT + "/stream";

  @Test
  void catchAllLogsOneBoundedLineAndAnswers500WithoutDetail() {
    errorsExpected = true;
    String huge = MARK + "\nforged line: stream closed id=00000000 event=x reason=CLIENT\r\n" + "x".repeat(1_000_000);
    doThrow(new IllegalStateException(huge)).when(hub).subscribe(any(), any(), any());

    Reply reply = RawHttp.send(port, "GET", STREAM, "Authorization: Bearer alice", "Accept: text/event-stream, application/problem+json;q=0.9");

    assertThat(reply.status()).as(reply.head()).isEqualTo(500);
    assertThat(reply.header("Content-Type")).startsWith("application/problem+json");
    assertThat(reply.body()).contains("\"code\":\"INTERNAL_ERROR\"").doesNotContain(MARK).doesNotContain("at org.").doesNotContain("IllegalStateException");
    List<ILoggingEvent> errors = captured.events.stream().filter(e -> e.getLevel().toInt() >= ch.qos.logback.classic.Level.ERROR_INT).toList();
    assertThat(errors).as("one ERROR line").hasSize(1);
    ILoggingEvent error = errors.get(0);
    assertThat(error.getFormattedMessage().length()).as("characters in the line").isLessThan(500);
    assertThat(error.getFormattedMessage()).doesNotContain("\n").doesNotContain("\r").contains("IllegalStateException");
    assertThat(error.getThrowableProxy()).as("no Throwable (and so no stack trace) in the log").isNull();
    assertThat(messages()).as("the forged text is not a line of its own").noneMatch(m -> m.startsWith("forged line"));
  }

  @Test
  void aFailureInTheWriterAfterTheStreamStartedEndsItWithoutAnyMoreJsonAndFreesTheSubscription() throws Exception {
    errorsExpected = true;
    Subscription broken = mock(Subscription.class);
    when(broken.id()).thenReturn("deadbeef");
    when(broken.eventId()).thenReturn(EVENT);
    when(broken.next(any())).thenThrow(new IllegalStateException(MARK + "\n" + "y".repeat(100_000)));
    doReturn(broken).when(hub).subscribe(any(), any(), any());

    SseClient client = open("alice");

    assertThat(client.status()).isEqualTo(200);
    assertThat(client.require(Duration.ofSeconds(5)).event()).isEqualTo("ready");
    assertThat(client.awaitEnd(Duration.ofSeconds(5))).as("the stream ends").isTrue();
    assertThat(client.drain()).as("no frame after ready").isEmpty();
    assertThat(client.leftover()).as("nothing but whole frames on the wire").isEmpty();
    await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> verify(broken).close(CloseReason.ERROR));
    List<ILoggingEvent> errors = captured.events.stream().filter(e -> e.getLevel().toInt() >= ch.qos.logback.classic.Level.ERROR_INT).toList();
    assertThat(errors).as("one ERROR line").hasSize(1);
    assertThat(errors.get(0).getFormattedMessage()).startsWith("stream failed id=deadbeef").doesNotContain("\n").hasSizeLessThan(500);
    assertThat(errors.get(0).getThrowableProxy()).isNull();
    assertThat(errors.get(0).getLoggerName()).doesNotContain("ProblemAdvice");
  }
}
