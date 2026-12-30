package dev.ticketpool.notification.mail;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ticketpool.notification.TestProperties;
import dev.ticketpool.notification.app.EmailAddress;
import dev.ticketpool.notification.app.FailureCode;
import dev.ticketpool.notification.app.MailSender;
import dev.ticketpool.notification.app.NotificationProperties;
import dev.ticketpool.notification.app.NotificationProperties.FailMode;
import dev.ticketpool.notification.app.SendResult;
import dev.ticketpool.notification.app.Ticket;
import dev.ticketpool.notification.app.TicketMail;
import dev.ticketpool.notification.mail.FakeSmtpServer.Mode;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

/** A missing timeout must show as a red test and not as a hang: the worker thread stays blocked in the socket read, the run goes on. */
@Timeout(value = 20, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
@ExtendWith(OutputCaptureExtension.class)
class SmtpMailSenderTest {

  private static final TicketMail MAIL = TicketMail.of(
      new Ticket(UUID.fromString("ab12cd3e-0000-4000-8000-000000000001"), UUID.randomUUID(), List.of("A:1:1")), new EmailAddress("zz-smtp@example.test"));

  private static MailSender sender(int port) {
    return new MailSenderConfig().mailSender(TestProperties.smtp("127.0.0.1", port));
  }

  private static SendResult refused(FailureCode code) {
    return new SendResult.Refused(code);
  }

  @Test
  void aMailArrivesWithOneRecipientBothPartsAndAMessageIdMadeOfTheBooking() throws Exception {
    try (var server = new FakeSmtpServer(Mode.ACCEPT)) {
      assertThat(sender(server.port()).send(MAIL)).isEqualTo(new SendResult.Delivered());

      assertThat(server.mails).hasSize(1);
      var received = new MimeMessage(Session.getInstance(new Properties()), new ByteArrayInputStream(server.mails.getFirst().getBytes(StandardCharsets.UTF_8)));
      assertThat(received.getAllRecipients()).hasSize(1);
      assertThat(received.getSubject()).isEqualTo("Vé TicketPool TP-AB12CD3E");
      assertThat(received.getMessageID()).isEqualTo("<" + MAIL.bookingId() + "@ticketpool.example.test>");
      assertThat(received.getContentType()).startsWith("multipart/");
      var raw = new ByteArrayOutputStream();
      received.writeTo(raw);
      assertThat(raw.toString(StandardCharsets.UTF_8)).contains("text/plain").contains("text/html");
    }
  }

  /** The server's answer quotes the address; neither the result nor the log may. */
  @Test
  void aRejectedRecipientIsACodeAndTheAnswerOfTheServerIsNotLogged(CapturedOutput output) throws Exception {
    try (var server = new FakeSmtpServer(Mode.REJECT_RECIPIENT)) {
      assertThat(sender(server.port()).send(MAIL)).isEqualTo(refused(FailureCode.SMTP_REJECTED));
    }
    assertThat(output.getAll()).doesNotContain("zz-smtp").doesNotContain("no mailbox");
  }

  @Test
  void aServerThatNeverAnswersIsATimeoutAndNotAHang() throws Exception {
    try (var server = new FakeSmtpServer(Mode.SILENT)) {
      long started = System.nanoTime();
      assertThat(sender(server.port()).send(MAIL)).isEqualTo(refused(FailureCode.SMTP_TIMEOUT));
      assertThat((System.nanoTime() - started) / 1_000_000).isLessThan(5_000);
    }
  }

  @Test
  void aClosedPortIsUnreachable() throws Exception {
    int port;
    try (var server = new FakeSmtpServer(Mode.ACCEPT)) {
      port = server.port();
    }
    assertThat(sender(port).send(MAIL)).isEqualTo(refused(FailureCode.SMTP_UNREACHABLE));
  }

  /** The server took the mail (250 after the data) and then never answered QUIT: the mail is out, so it must not be sent again. */
  @Test
  void aServerThatTookTheMailAndNeverAnswersQuitHasDeliveredIt(CapturedOutput output) throws Exception {
    try (var server = new FakeSmtpServer(Mode.QUIT_SILENT)) {
      assertThat(sender(server.port()).send(MAIL)).isEqualTo(new SendResult.Delivered());
      assertThat(server.mails).hasSize(1);
    }
    assertThat(output.getAll()).doesNotContain("zz-smtp");
  }

  /** The limit no code removes: the server has the mail, the sender only knows it got no answer, so the next attempt sends a second copy. */
  @Test
  void aServerThatTookTheMailButNeverConfirmsItLooksLikeATimeoutAndHasTheMail() throws Exception {
    try (var server = new FakeSmtpServer(Mode.DATA_UNCONFIRMED)) {
      assertThat(sender(server.port()).send(MAIL)).isEqualTo(refused(FailureCode.SMTP_TIMEOUT));
      assertThat(server.mails).hasSize(1);
    }
  }

  /** Three different values, so that a swap of two of them shows. Only the read timeout can be seen at work here: no portable test makes a connect or a write hang. */
  @Test
  void eachTimeoutIsSetFromItsOwnProperty() {
    var mail = new NotificationProperties.Mail("no-reply@ticketpool.example.test", FailMode.NONE, 3, "127.0.0.1", 1025,
        Duration.ofMillis(1111), Duration.ofMillis(2222), Duration.ofMillis(3333));
    assertThat(new SmtpMailSender(mail).javaMailProperties()).containsEntry("mail.smtp.connectiontimeout", "1111")
        .containsEntry("mail.smtp.timeout", "2222").containsEntry("mail.smtp.writetimeout", "3333");
  }
}
