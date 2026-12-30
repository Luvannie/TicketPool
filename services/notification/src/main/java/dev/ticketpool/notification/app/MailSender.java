package dev.ticketpool.notification.app;

@FunctionalInterface
public interface MailSender {

  SendResult send(TicketMail mail);
}
