package dev.ticketpool.realtime.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import dev.ticketpool.realtime.app.StreamClosed;
import dev.ticketpool.realtime.app.StreamEvent.CloseReason;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

/** The hub's close callback runs on the Kafka thread for an overflow: it logs and counts, and whatever goes wrong inside it stays inside it. */
class StreamClosedLogTest {

  private static final UUID EVENT = UUID.fromString("e0000000-0000-4000-8000-000000000001");
  private final Logger logger = (Logger) LoggerFactory.getLogger(StreamClosedLog.class);
  private final ListAppender<ILoggingEvent> lines = new ListAppender<>();

  @BeforeEach
  void capture() {
    lines.start();
    logger.addAppender(lines);
  }

  @AfterEach
  void release() {
    logger.detachAppender(lines);
  }

  @Test
  void writesOneLineInTheShapeOfD11AndCountsTheReason() {
    MeterRegistry meters = new SimpleMeterRegistry();

    new StreamClosedLog(meters).accept(new StreamClosed("0000002a", EVENT, CloseReason.OVERFLOW, 12, 34, 5));

    assertThat(lines.list).extracting(ILoggingEvent::getFormattedMessage)
        .containsExactly("stream closed id=0000002a event=" + EVENT + " reason=OVERFLOW seconds=12 sent=34 open=5");
    assertThat(lines.list.get(0).getLevel()).isEqualTo(Level.INFO);
    assertThat(meters.get("realtime.streams.closed").tag("reason", "OVERFLOW").counter().count()).isEqualTo(1.0);
  }

  @Test
  void aFailureInsideItNeverReachesTheCaller() {
    MeterRegistry broken = new SimpleMeterRegistry() {
      @Override
      public Counter counter(String name, String... tags) {
        throw new IllegalStateException("registry is closed\nforged");
      }
    };

    assertThatCode(() -> new StreamClosedLog(broken).accept(new StreamClosed("0000002a", EVENT, CloseReason.CLIENT, 0, 0, 0))).doesNotThrowAnyException();

    assertThat(lines.list).extracting(ILoggingEvent::getLevel).contains(Level.WARN);
    assertThat(lines.list).allSatisfy(line -> {
      assertThat(line.getFormattedMessage()).doesNotContain("\n");
      assertThat(line.getThrowableProxy()).isNull();
    });
  }
}
