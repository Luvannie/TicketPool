package dev.ticketpool.realtime.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.management.HotSpotDiagnosticMXBean;
import dev.ticketpool.realtime.app.SeatChange;
import dev.ticketpool.realtime.app.SeatStatus;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.tomcat.TomcatConnectorCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

/**
 * A client that stops reading (review 5a, B-F5). The hub frees the slot at once when its queue overflows, but the drain thread of that stream stays
 * blocked in the socket write, and so does the connection: the per-user cap bounded the slots, not the threads or the sockets. The service now ends
 * a write that makes no progress (server.tomcat.connection-timeout in application.yaml, which this test does not override), so every stream thread and
 * every connection of a stalled client is gone within {@link #BOUND} of its slot being freed. Real port, raw sockets with a 1 KB receive buffer that
 * are never read until the bound has passed (reading would unblock the writer and prove nothing). The server's send buffer is pinned small in this
 * test's context only (a kernel may otherwise take every frame of this test into its own buffers and no writer would ever block); the timeout
 * under test is still the one of application.yaml.
 */
@Import(StubTokens.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "spring.kafka.bootstrap-servers=localhost:1", "realtime.max-streams=50", "realtime.max-streams-per-user=2"})
@Timeout(300)
class StalledClientTest extends StreamIT {

  @TestConfiguration
  static class SmallSendBuffer {
    @Bean
    TomcatConnectorCustomizer smallSendBuffer() {
      return connector -> connector.setProperty("socket.txBufSize", "16384");
    }
  }

  /** The contract: how long after its slot was freed a stalled client may still hold a thread or a connection. The configured write timeout is shorter. */
  static final Duration BOUND = Duration.ofSeconds(20);

  private static final String STREAM = "/api/realtime/events/" + EVENT + "/stream";
  private static final int ROUNDS = 3;
  private static final int PER_USER_CAP = 2;
  private static final int SEATS_PER_DELTA = 100;

  @Test
  void theConnectorRunsWithTheTimeoutsOfApplicationYaml() {
    assertThat(protocol().getConnectionTimeout()).as("ms, also the longest a blocked write may wait").isEqualTo(10_000);
    assertThat(protocol().getKeepAliveTimeout()).as("ms, kept at the Tomcat default of 60 s so the gateway's pooled connections live as before").isEqualTo(60_000);
  }

  @Test
  void everyThreadAndConnectionOfAStalledClientIsGoneWithinTheBoundOfItsSlotBeingFreed() throws Exception {
    List<String> seats = new ArrayList<>();
    for (int i = 0; i < SEATS_PER_DELTA; i++) {
      seats.add("S:" + "x".repeat(90) + ":" + i);
    }
    long connectionsBefore = protocol().getConnectionCount();
    List<Socket> stalled = new ArrayList<>();
    long version = 0;
    List<Integer> publishedPerRound = new ArrayList<>();
    for (int round = 1; round <= ROUNDS; round++) {
      for (int i = 0; i < PER_USER_CAP; i++) {
        stalled.add(openStalled());
      }
      awaitOpen(PER_USER_CAP);
      assertThat(RawHttp.send(port, "GET", STREAM, Duration.ofSeconds(5), "Authorization: Bearer alice", "Accept: text/event-stream").status())
          .as("round %d: a third stream of the same user is over the cap", round).isEqualTo(503);
      int published = 0;
      long deadline = System.nanoTime() + Duration.ofSeconds(60).toNanos();
      while (hub.openCount() > 0 && System.nanoTime() < deadline) {
        hub.publish(new SeatChange(EVENT, SeatStatus.HELD, seats, ++version, null));
        if (++published % 20 == 0) {
          sleep(1);
        }
      }
      assertThat(hub.openCount()).as("round %d: both slots were freed by the overflow after %d deltas of %d seats", round, published, SEATS_PER_DELTA).isZero();
      publishedPerRound.add(published);
    }
    long freedAt = System.nanoTime();

    sleep(1000);
    assertThat(streamThreads()).as("precondition: the writers of the stalled clients are still blocked 1 s after every slot is free (else the kernel took everything)")
        .isGreaterThan(0);
    long waitedMs = 0;
    long threads = -1;
    long extraConnections = -1;
    long limit = BOUND.toMillis();
    while (waitedMs < limit) {
      threads = streamThreads();
      extraConnections = protocol().getConnectionCount() - connectionsBefore;
      if (threads == 0 && extraConnections == 0) {
        break;
      }
      sleep(250);
      waitedMs = (System.nanoTime() - freedAt) / 1_000_000;
    }
    System.out.println("STALLED|rounds=" + ROUNDS + " published=" + publishedPerRound + " clients=" + stalled.size() + " threads=" + threads + " connections=" + extraConnections + " afterFreedMs=" + waitedMs);
    assertThat(threads).as("stream threads %d ms after the last slot was freed", waitedMs).isZero();
    assertThat(extraConnections).as("server connections above the baseline %d ms after the last slot was freed", waitedMs).isZero();

    for (Socket socket : stalled) {
      assertThat(endsWithinTheServerClosing(socket)).as("the server closed the connection of a client that never read").isTrue();
      socket.close();
    }
  }

  private Socket openStalled() throws IOException {
    Socket socket = new Socket();
    socket.setReceiveBufferSize(1024);
    socket.connect(new InetSocketAddress("127.0.0.1", port));
    socket.getOutputStream().write(("GET " + STREAM + " HTTP/1.1\r\nHost: localhost\r\nAuthorization: Bearer alice\r\nAccept: text/event-stream\r\n\r\n")
        .getBytes(StandardCharsets.ISO_8859_1));
    socket.getOutputStream().flush();
    return socket;
  }

  private void awaitOpen(int count) {
    long end = System.nanoTime() + Duration.ofSeconds(5).toNanos();
    while (hub.openCount() < count && System.nanoTime() < end) {
      sleep(20);
    }
    assertThat(hub.openCount()).isEqualTo(count);
  }

  /** Reads what the client had buffered; true when the stream then ends (EOF or reset), false when the server holds the connection open. */
  private static boolean endsWithinTheServerClosing(Socket socket) throws IOException {
    socket.setSoTimeout(5000);
    byte[] buffer = new byte[65536];
    long end = System.nanoTime() + Duration.ofSeconds(30).toNanos();
    try {
      while (System.nanoTime() < end) {
        if (socket.getInputStream().read(buffer) < 0) {
          return true;
        }
      }
      return false;
    } catch (SocketTimeoutException stillOpen) {
      return false;
    } catch (IOException reset) {
      return true;
    }
  }

  private static long streamThreads() throws IOException {
    Path file = Files.createTempFile("tp-stalled", ".txt");
    Files.delete(file);
    try {
      ManagementFactory.getPlatformMXBean(HotSpotDiagnosticMXBean.class).dumpThreads(file.toString(), HotSpotDiagnosticMXBean.ThreadDumpFormat.TEXT_PLAIN);
      return Files.readString(file).lines().filter(line -> line.contains("\"stream-")).count();
    } finally {
      Files.deleteIfExists(file);
    }
  }
}
