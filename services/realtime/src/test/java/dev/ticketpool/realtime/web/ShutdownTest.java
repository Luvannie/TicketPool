package dev.ticketpool.realtime.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import dev.ticketpool.messaging.KafkaTestSupport;
import dev.ticketpool.realtime.RealtimeApplication;
import dev.ticketpool.realtime.messaging.RealtimeMessages;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.errors.TopicExistsException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.slf4j.LoggerFactory;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.SmartLifecycle;

/**
 * Its own application on a real broker (the Kafka reader is real, so the clients prove they hear SHUTDOWN and not the RESTART that the reader's own
 * stop would give). Closing the context must end every open stream: the web server's graceful shutdown waits for in-flight requests and a stream is
 * one that never ends on its own.
 */
@Timeout(120)
class ShutdownTest {

  private static final Duration WAIT = Duration.ofSeconds(10);

  private static void createFactsTopic() throws Exception {
    try (Admin admin = KafkaTestSupport.admin()) {
      admin.createTopics(List.of(new NewTopic(RealtimeMessages.FACTS, 3, (short) 1))).all().get();
    } catch (ExecutionException e) {
      if (!(e.getCause() instanceof TopicExistsException)) {
        throw e;
      }
    }
  }

  private static ConfigurableApplicationContext start() throws Exception {
    createFactsTopic();
    return new SpringApplicationBuilder(RealtimeApplication.class, StubTokens.class)
        .run("--server.port=0", "--spring.kafka.bootstrap-servers=" + KafkaTestSupport.bootstrapServers());
  }

  private static SseClient openWhenReady(int port) throws Exception {
    long deadline = System.nanoTime() + Duration.ofSeconds(60).toNanos();
    while (true) {
      SseClient client = SseClient.open(port, Golden.EVENT, "alice");
      if (client.status() == 200) {
        return client;
      }
      client.close();
      if (System.nanoTime() > deadline) {
        throw new AssertionError("the service never became ready; last status " + client.status());
      }
      Thread.sleep(200);
    }
  }

  @Test
  void streamsStopBeforeTheWebServerGracefulPhase() throws Exception {
    ConfigurableApplicationContext context = start();
    try {
      SmartLifecycle graceful = context.getBean("webServerGracefulShutdown", SmartLifecycle.class);
      SmartLifecycle streams = context.getBeansOfType(SmartLifecycle.class).values().stream()
          .filter(bean -> bean.getClass().getSimpleName().equals("StreamShutdown")).findFirst().orElseThrow();

      assertThat(streams.getPhase()).as("a higher phase stops first").isGreaterThan(graceful.getPhase());
      assertThat(streams.isRunning()).as("a lifecycle that is not running is never stopped").isTrue();
    } finally {
      context.close();
    }
  }

  @Test
  void shutdownCompletesOpenStreamsBeforeTheWebServerGracefulPhase() throws Exception {
    ConfigurableApplicationContext context = start();
    int port = Integer.parseInt(context.getEnvironment().getProperty("local.server.port"));
    List<SseClient> clients = new ArrayList<>();
    Logger root = (Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME);
    ListAppender<ILoggingEvent> logged = new ListAppender<>();
    logged.start();
    root.addAppender(logged);
    try {
      for (int i = 0; i < 3; i++) {
        SseClient client = openWhenReady(port);
        assertThat(client.require(WAIT).event()).isEqualTo("ready");
        clients.add(client);
      }
      Thread closer = Thread.ofPlatform().name("closer").start(context::close);

      long closing = System.nanoTime();
      for (SseClient client : clients) {
        SseClient.Frame frame;
        do {
          frame = client.require(WAIT);
        } while (frame.event().equals("ping"));
        assertThat(frame.text()).isEqualTo("event: resync\ndata: {\"reason\":\"SHUTDOWN\"}\n\n");
        assertThat(client.awaitEnd(WAIT)).isTrue();
        assertThat(client.leftover()).isEmpty();
      }
      closer.join(Duration.ofSeconds(5));
      long seconds = Duration.ofNanos(System.nanoTime() - closing).toMillis();
      assertThat(closer.isAlive()).as("the context closed within 5 s (took %d ms) with three streams open", seconds).isFalse();
      await().atMost(WAIT).until(() -> !context.isActive());
      assertThat(logged.list).as("no ERROR line while three streams end for SHUTDOWN").noneMatch(line -> line.getLevel().isGreaterOrEqual(Level.ERROR));
    } finally {
      root.detachAppender(logged);
      clients.forEach(SseClient::close);
      context.close();
    }
  }
}
