package dev.ticketpool.notification.mail;

import dev.ticketpool.notification.app.MailSender;
import dev.ticketpool.notification.app.NotificationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class MailSenderConfig {

  @Bean
  public MailSender mailSender(NotificationProperties properties) {
    NotificationProperties.Mail mail = properties.mail();
    return new FailingMailSender(new LoggingMailSender(), mail.failMode(), mail.failEveryNth());
  }
}
