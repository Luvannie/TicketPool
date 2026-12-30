package dev.ticketpool.notification.mail;

import dev.ticketpool.notification.app.MailSender;
import dev.ticketpool.notification.app.NotificationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

@Configuration(proxyBeanMethods = false)
public class MailSenderConfig {

  @Bean
  public MailSender mailSender(NotificationProperties properties) {
    NotificationProperties.Mail mail = properties.mail();
    MailSender sender = StringUtils.hasText(mail.smtpHost()) ? new SmtpMailSender(mail) : new LoggingMailSender();
    return new FailingMailSender(sender, mail.failMode(), mail.failEveryNth());
  }
}
