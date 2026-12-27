package dev.ticketpool.realtime.web;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ticketpool.realtime.app.SeatStatus;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * server.tomcat.connection-timeout bounds a blocked write (StalledClientTest); it must not cut a stream that is merely silent. The heartbeat here is three
 * times the timeout, so a cut of idle connections would end the stream before its first ping.
 */
@Import(StubTokens.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "spring.kafka.bootstrap-servers=localhost:1", "server.tomcat.connection-timeout=1s", "realtime.heartbeat=3s"})
@Timeout(60)
class IdleStreamTest extends StreamIT {

  @Test
  void aStreamSilentForLongerThanTheConnectionTimeoutStaysOpenAndStillDeliversAfterwards() throws Exception {
    assertThat(protocol().getConnectionTimeout()).as("the override is in force").isEqualTo(1000);
    SseClient client = open("alice");
    assertThat(client.require(Duration.ofSeconds(5)).event()).isEqualTo("ready");

    SseClient.Frame ping = client.require(Duration.ofSeconds(8));
    hub.publish(change(EVENT, SeatStatus.HELD, "A:1:1", 1, null));
    SseClient.Frame seats = client.require(Duration.ofSeconds(5));

    assertThat(ping.event()).isEqualTo("ping");
    assertThat(seats.event()).isEqualTo("seats");
    assertThat(hub.openCount()).isEqualTo(1);
  }
}
