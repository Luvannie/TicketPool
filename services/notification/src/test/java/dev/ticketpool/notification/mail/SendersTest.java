package dev.ticketpool.notification.mail;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ticketpool.notification.TestProperties;
import dev.ticketpool.notification.app.EmailAddress;
import dev.ticketpool.notification.app.FailureCode;
import dev.ticketpool.notification.app.MailSender;
import dev.ticketpool.notification.app.NotificationProperties.FailMode;
import dev.ticketpool.notification.app.SendResult;
import dev.ticketpool.notification.app.Ticket;
import dev.ticketpool.notification.app.TicketMail;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class SendersTest {

  private static final SendResult OK = new SendResult.Delivered();
  private static final SendResult INJECTED = new SendResult.Refused(FailureCode.INJECTED);

  private static TicketMail mail(String to) {
    return TicketMail.of(new Ticket(UUID.randomUUID(), UUID.randomUUID(), List.of("A:1:1")), new EmailAddress(to));
  }

  @Test
  void theLoggingSenderNamesTheBookingAndNotTheAddress(CapturedOutput output) {
    TicketMail mail = mail("zz-log@example.test");
    assertThat(new LoggingMailSender().send(mail)).isEqualTo(OK);
    assertThat(output.getAll()).contains("ticket mail logged bookingId=" + mail.bookingId()).doesNotContain("zz-log").doesNotContain("example.test");
  }

  @Test
  void theFingerprintIsStableInOneProcessAndDiffersInAnother() {
    EmailAddress address = new EmailAddress("alice@example.test");
    LoggingMailSender one = new LoggingMailSender();
    assertThat(one.fingerprint(address)).matches("[0-9a-f]{8}").isEqualTo(one.fingerprint(address));
    assertThat(new LoggingMailSender().fingerprint(address)).isNotEqualTo(one.fingerprint(address));
  }

  @Test
  void theFailModesDoWhatTheySay() {
    MailSender always = new FailingMailSender(mail -> OK, FailMode.ALWAYS, 3);
    MailSender third = new FailingMailSender(mail -> OK, FailMode.EVERY_NTH, 3);
    MailSender none = new FailingMailSender(mail -> OK, FailMode.NONE, 3);
    assertThat(always.send(mail("alice@example.test"))).isEqualTo(INJECTED);
    assertThat(IntStream.range(0, 6).mapToObj(i -> third.send(mail("alice@example.test")))).containsExactly(OK, OK, INJECTED, OK, OK, INJECTED);
    assertThat(none.send(mail("alice@example.test"))).isEqualTo(OK);
    assertThat(none.send(mail("alice@fail.example.test"))).isEqualTo(INJECTED);
  }

  /** Compose passes an empty string when mail is off. */
  @Test
  void anEmptyHostSelectsTheLoggingSender() {
    assertThat(((FailingMailSender) new MailSenderConfig().mailSender(TestProperties.defaults())).delegate()).isInstanceOf(LoggingMailSender.class);
  }
}
