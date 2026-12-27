package dev.ticketpool.realtime.web;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;

import dev.ticketpool.realtime.app.SeatChange;
import dev.ticketpool.realtime.app.SeatStatus;
import dev.ticketpool.realtime.app.StreamEvent;
import dev.ticketpool.realtime.app.StreamEvent.CloseReason;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class SseFramesTest {

  private static final UUID EVENT = UUID.fromString("e0000000-0000-4000-8000-000000000001");

  private static StreamEvent seats(SeatStatus status, long version, String reason, String... seats) {
    return new StreamEvent.Seats(new SeatChange(EVENT, status, List.of(seats), version, reason));
  }

  private static byte[] goldenBytes() throws IOException {
    try (var in = SseFramesTest.class.getResourceAsStream("/contract/stream-frames.txt")) {
      assertThat(in).as("contract/stream-frames.txt on the test classpath").isNotNull();
      return in.readAllBytes();
    }
  }

  @Test
  void framesMatchTheGoldenFileByteForByte() throws IOException {
    String actual = SseFrames.frame(new StreamEvent.Ready(15))
        + SseFrames.frame(seats(SeatStatus.HELD, 6341, null, "A:1:1"))
        + SseFrames.frame(seats(SeatStatus.AVAILABLE, 6342, "RELEASED", "C:4:15"))
        + SseFrames.frame(new StreamEvent.Ping())
        + SseFrames.frame(new StreamEvent.Resync(CloseReason.OVERFLOW));

    byte[] golden = goldenBytes();

    assertThat(actual).isEqualTo(new String(golden, UTF_8));
    assertThat(actual.getBytes(UTF_8)).isEqualTo(golden);
  }

  @Test
  void dataIsOneLineEvenWhenASeatKeyContainsANewline() {
    String frame = SseFrames.frame(seats(SeatStatus.HELD, 7, null, "A:1\n1", "B:2\r2", "C:3" + (char) 0x2028 + "3"));
    String[] lines = frame.split("\n", -1);

    assertThat(frame).doesNotContain("\r");
    assertThat(lines).hasSize(4);
    assertThat(lines[0]).isEqualTo("event: seats");
    assertThat(lines[1]).startsWith("data: {").contains("A:1\\n1").contains("B:2\\r2");
    assertThat(lines[2]).isEmpty();
    assertThat(lines[3]).isEmpty();
  }

  @Test
  void noReasonFieldOnHeldOrSold() {
    assertThat(SseFrames.frame(seats(SeatStatus.HELD, 1, null, "A:1:1"))).doesNotContain("reason");
    assertThat(SseFrames.frame(seats(SeatStatus.SOLD, 2, null, "A:1:1"))).doesNotContain("reason");
    assertThat(SseFrames.frame(seats(SeatStatus.HELD, 3, "RELEASED", "A:1:1"))).doesNotContain("reason");
  }

  @Test
  void anAvailableSeatWithoutAReasonHasNoReasonField() {
    assertThat(SseFrames.frame(seats(SeatStatus.AVAILABLE, 4, null, "A:1:1"))).doesNotContain("reason");
  }

  @Test
  void expiredIsCarriedAsTheReasonOfAnAvailableSeat() {
    assertThat(SseFrames.frame(seats(SeatStatus.AVAILABLE, 5, "EXPIRED", "A:1:1")))
        .isEqualTo("event: seats\ndata: {\"eventId\":\"" + EVENT + "\",\"status\":\"AVAILABLE\",\"seats\":[\"A:1:1\"],\"version\":5,\"reason\":\"EXPIRED\"}\n\n");
  }

  @Test
  void aSoldFrameCarriesTheSoldStatusAndSeveralSeatsInOrder() {
    assertThat(SseFrames.frame(seats(SeatStatus.SOLD, 9, null, "A:1:2", "A:1:1")))
        .isEqualTo("event: seats\ndata: {\"eventId\":\"" + EVENT + "\",\"status\":\"SOLD\",\"seats\":[\"A:1:2\",\"A:1:1\"],\"version\":9}\n\n");
  }

  @Test
  void theReadyFrameCarriesTheHeartbeatInSeconds() {
    assertThat(SseFrames.frame(new StreamEvent.Ready(30))).isEqualTo("event: ready\ndata: {\"heartbeatSeconds\":30}\n\n");
  }

  @ParameterizedTest
  @EnumSource(value = CloseReason.class, names = {"OVERFLOW", "RESTART", "TOKEN_EXPIRED", "SHUTDOWN"})
  void aResyncFrameCarriesTheNameOfTheReason(CloseReason reason) {
    assertThat(SseFrames.frame(new StreamEvent.Resync(reason))).isEqualTo("event: resync\ndata: {\"reason\":\"" + reason.name() + "\"}\n\n");
  }
}
