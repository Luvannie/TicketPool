package dev.ticketpool.notification.mail;

import dev.ticketpool.notification.app.EmailAddress;
import dev.ticketpool.notification.app.MailSender;
import dev.ticketpool.notification.app.SendResult;
import dev.ticketpool.notification.app.TicketMail;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** The default: no mail leaves. The salt lives only in this process, so the fingerprint cannot be matched to an address later. */
final class LoggingMailSender implements MailSender {

  private static final Logger log = LoggerFactory.getLogger(LoggingMailSender.class);

  private final byte[] salt = new SecureRandom().generateSeed(16);

  @Override
  public SendResult send(TicketMail mail) {
    log.info("ticket mail logged bookingId={} recipient={}", mail.bookingId(), fingerprint(mail.to()));
    return new SendResult.Delivered();
  }

  String fingerprint(EmailAddress address) {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      digest.update(salt);
      return HexFormat.of().formatHex(digest.digest(address.value().getBytes(StandardCharsets.UTF_8)), 0, 4);
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }
}
