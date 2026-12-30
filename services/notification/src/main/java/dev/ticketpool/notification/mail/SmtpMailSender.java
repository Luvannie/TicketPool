package dev.ticketpool.notification.mail;

import dev.ticketpool.notification.app.FailureCode;
import dev.ticketpool.notification.app.MailSender;
import dev.ticketpool.notification.app.NotificationProperties;
import dev.ticketpool.notification.app.SendResult;
import dev.ticketpool.notification.app.TicketMail;
import jakarta.mail.MessagingException;
import jakarta.mail.SendFailedException;
import jakarta.mail.internet.MimeMessage;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Properties;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;

/** The JavaMailSenderImpl stays inside: as a bean it would bring a health indicator that ties our health to the mail server's. */
final class SmtpMailSender implements MailSender {

  private static final Logger log = LoggerFactory.getLogger(SmtpMailSender.class);

  private final JavaMailSenderImpl smtp = new JavaMailSenderImpl();
  private final String from;

  SmtpMailSender(NotificationProperties.Mail mail) {
    from = mail.from();
    smtp.setHost(mail.smtpHost());
    smtp.setPort(mail.smtpPort());
    Properties properties = smtp.getJavaMailProperties();
    properties.setProperty("mail.smtp.connectiontimeout", Long.toString(mail.connectTimeout().toMillis()));
    properties.setProperty("mail.smtp.timeout", Long.toString(mail.readTimeout().toMillis()));
    properties.setProperty("mail.smtp.writetimeout", Long.toString(mail.writeTimeout().toMillis()));
  }

  Properties javaMailProperties() {
    return smtp.getJavaMailProperties();
  }

  @Override
  public SendResult send(TicketMail mail) {
    try {
      smtp.send(message(mail));
      return new SendResult.Delivered();
    } catch (MailException | MessagingException e) {
      if (closeFailedAfterSending(e)) {
        log.warn("smtp connection did not close cleanly after the mail was accepted bookingId={} error={}", mail.bookingId(), e.getClass().getSimpleName());
        return new SendResult.Delivered();
      }
      FailureCode code = codeOf(e);
      log.warn("smtp send failed bookingId={} code={} error={}", mail.bookingId(), code, e.getClass().getSimpleName());
      return new SendResult.Refused(code);
    }
  }

  /** The same Message-ID on every attempt lets a mailbox recognise the rare second copy. */
  private MimeMessage message(TicketMail mail) throws MessagingException {
    MimeMessage message = smtp.createMimeMessage();
    MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
    helper.setFrom(from);
    helper.setTo(mail.to().value());
    helper.setSubject(mail.subject());
    helper.setText(mail.text(), mail.html());
    message.setHeader("Message-ID", "<" + mail.bookingId() + "@" + from.substring(from.indexOf('@') + 1) + ">");
    return message;
  }

  /**
   * JavaMailSenderImpl reports a failure of transport.close() after a good send as a MailSendException without any failed message; every other
   * MailSendException it throws names at least one. The server has the mail then, and a retry would send a second copy.
   */
  private static boolean closeFailedAfterSending(Throwable failure) {
    return failure instanceof MailSendException send && send.getFailedMessages().isEmpty();
  }

  private static FailureCode codeOf(Throwable failure) {
    if (causes(failure).anyMatch(SocketTimeoutException.class::isInstance)) {
      return FailureCode.SMTP_TIMEOUT;
    }
    if (causes(failure).anyMatch(SendFailedException.class::isInstance)) {
      return FailureCode.SMTP_REJECTED;
    }
    return failure instanceof MailSendException ? FailureCode.SMTP_UNREACHABLE : FailureCode.INTERNAL;
  }

  /** Spring keeps the failures of single messages beside the cause, not in it. */
  private static Stream<Throwable> causes(Throwable failure) {
    if (failure == null) {
      return Stream.empty();
    }
    Stream<Throwable> beside = failure instanceof MailSendException send && send.getMessageExceptions() != null
        ? Arrays.stream(send.getMessageExceptions()).flatMap(SmtpMailSender::causes) : Stream.empty();
    return Stream.concat(Stream.of(failure), Stream.concat(beside, causes(failure.getCause())));
  }
}
