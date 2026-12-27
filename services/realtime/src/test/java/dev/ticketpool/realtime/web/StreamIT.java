package dev.ticketpool.realtime.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.ThrowableProxyUtil;
import ch.qos.logback.core.AppenderBase;
import dev.ticketpool.realtime.app.SeatChange;
import dev.ticketpool.realtime.app.SeatStatus;
import dev.ticketpool.realtime.app.StreamEvent.CloseReason;
import dev.ticketpool.realtime.app.StreamHub;
import dev.ticketpool.realtime.messaging.FactConsumer;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import org.apache.coyote.AbstractProtocol;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.slf4j.LoggerFactory;
import org.springframework.boot.tomcat.TomcatWebServer;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

/**
 * Real Tomcat on a random port, the real security chain, the real hub (a spy, so a test can see or force what the controller calls).
 * The Kafka reader is a mock: the test owns the hub's ready flag, because a reader pointed at a dead address would flip it to not ready
 * every seven seconds. Every test ends by closing its clients and the hub's streams, and then the log of the test must hold no ERROR line
 * and no line of 1000 characters or more (the CI limit is 100000; a 1.5 MB line once hung a CI run).
 */
abstract class StreamIT {

  protected static final UUID EVENT = Golden.EVENT;
  protected static final UUID OTHER_EVENT = UUID.fromString("e0000000-0000-4000-8000-000000000002");
  protected static final int LINE_LIMIT = 1000;

  static final class Capture extends AppenderBase<ILoggingEvent> {
    final List<ILoggingEvent> events = new CopyOnWriteArrayList<>();

    @Override
    protected void append(ILoggingEvent event) {
      events.add(event);
    }
  }

  @MockitoBean FactConsumer factConsumer;
  @MockitoSpyBean StreamHub hub;
  @Value("${local.server.port}") int port;
  @Autowired org.springframework.context.ApplicationContext context;

  protected final List<SseClient> clients = new ArrayList<>();
  protected final Logger root = (Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME);
  protected Capture captured;
  protected boolean errorsExpected;

  @BeforeEach
  void readyHubAndCapture() {
    hub.setReady(true);
    captured = new Capture();
    captured.start();
    root.addAppender(captured);
    errorsExpected = false;
  }

  @AfterEach
  void closeEverythingAndCheckTheLog() {
    clients.forEach(SseClient::close);
    hub.closeAll(CloseReason.CLIENT);
    await().atMost(Duration.ofSeconds(10)).until(() -> hub.openCount() == 0);
    sleep(300);
    root.detachAppender(captured);
    if (!errorsExpected) {
      assertThat(errorLines()).as("no ERROR line").isEmpty();
    }
    int longest = longestLogLine();
    assertThat(longest < LINE_LIMIT).as("longest log line is %d characters; the limit is %d", longest, LINE_LIMIT).isTrue();
  }

  /** The protocol handler of the Tomcat connector of this test's context: the timeouts it runs with and the connections it holds. */
  protected AbstractProtocol<?> protocol() {
    TomcatWebServer tomcat = (TomcatWebServer) ((WebServerApplicationContext) context).getWebServer();
    return (AbstractProtocol<?>) tomcat.getTomcat().getConnector().getProtocolHandler();
  }

  protected SseClient open(String token, String... headers) throws Exception {
    return track(SseClient.open(port, EVENT, token, headers));
  }

  protected SseClient open(UUID event, String token, String... headers) throws Exception {
    return track(SseClient.open(port, event, token, headers));
  }

  protected SseClient track(SseClient client) {
    clients.add(client);
    return client;
  }

  protected static SeatChange change(UUID event, SeatStatus status, String seat, long version, String reason) {
    return new SeatChange(event, status, List.of(seat), version, reason);
  }

  protected static void sleep(long millis) {
    try {
      Thread.sleep(millis);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }

  protected List<String> messages() {
    return captured.events.stream().map(ILoggingEvent::getFormattedMessage).toList();
  }

  protected List<String> errorLines() {
    List<String> errors = new ArrayList<>();
    for (ILoggingEvent event : List.copyOf(captured.events)) {
      if (event.getLevel().isGreaterOrEqual(Level.ERROR)) {
        String message = event.getFormattedMessage();
        errors.add(event.getLoggerName() + ": " + message.substring(0, Math.min(200, message.length())));
      }
    }
    return errors;
  }

  protected int longestLogLine() {
    int longest = 0;
    for (ILoggingEvent event : List.copyOf(captured.events)) {
      String text = event.getFormattedMessage() + "\n" + (event.getThrowableProxy() == null ? "" : ThrowableProxyUtil.asString(event.getThrowableProxy()));
      longest = Math.max(longest, text.lines().mapToInt(String::length).max().orElse(0));
    }
    return longest;
  }
}
