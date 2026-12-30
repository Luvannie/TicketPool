package dev.ticketpool.notification;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.annotation.DirtiesContext;

/** Tomcat logs only the first rejected header of a connector at INFO, so this needs a server that has not rejected one yet. */
@ExtendWith(OutputCaptureExtension.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_CLASS)
class RejectedHeaderTest extends HttpTest {

  @Test
  void aTokenWithABadByteIsRefusedAndNotLogged(CapturedOutput output) {
    RawHttp.Reply reply = RawHttp.send(port, "GET", "/api/notifications/abc/ticket", "Authorization: Bearer zz-token" + (char) 127);

    assertThat(reply.status()).as(reply.head()).isEqualTo(400);
    assertThat(reply.head() + reply.body()).doesNotContain("zz-token");
    assertThat(output.getAll().lines().filter(line -> line.contains("zz-token"))).isEmpty();
  }
}
