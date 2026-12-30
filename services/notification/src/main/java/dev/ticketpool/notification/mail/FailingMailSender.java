package dev.ticketpool.notification.mail;

import dev.ticketpool.notification.app.FailureCode;
import dev.ticketpool.notification.app.MailSender;
import dev.ticketpool.notification.app.NotificationProperties.FailMode;
import dev.ticketpool.notification.app.SendResult;
import dev.ticketpool.notification.app.TicketMail;
import java.util.concurrent.atomic.AtomicLong;

/** Fails on demand, for tests, demos and scripts: by mode, or always for a recipient at fail.example.test. */
final class FailingMailSender implements MailSender {

  static final String FAILING_DOMAIN = "fail.example.test";

  private final MailSender delegate;
  private final FailMode mode;
  private final int everyNth;
  private final AtomicLong sends = new AtomicLong();

  FailingMailSender(MailSender delegate, FailMode mode, int everyNth) {
    this.delegate = delegate;
    this.mode = mode;
    this.everyNth = everyNth;
  }

  MailSender delegate() {
    return delegate;
  }

  @Override
  public SendResult send(TicketMail mail) {
    boolean fails = FAILING_DOMAIN.equalsIgnoreCase(mail.to().domain()) || switch (mode) {
      case NONE -> false;
      case ALWAYS -> true;
      case EVERY_NTH -> sends.incrementAndGet() % everyNth == 0;
    };
    return fails ? new SendResult.Refused(FailureCode.INJECTED) : delegate.send(mail);
  }
}
