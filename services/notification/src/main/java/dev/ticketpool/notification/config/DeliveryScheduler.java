package dev.ticketpool.notification.config;

import dev.ticketpool.notification.app.DeliveryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
@ConditionalOnProperty("notification.delivery.enabled")
class DeliveryScheduler {

  private static final Logger log = LoggerFactory.getLogger(DeliveryScheduler.class);

  private final DeliveryService delivery;

  DeliveryScheduler(DeliveryService delivery) {
    this.delivery = delivery;
  }

  @Scheduled(fixedDelayString = "${notification.delivery.interval}")
  void deliverDue() {
    try {
      delivery.runDue();
    } catch (RuntimeException e) {
      log.warn("delivery run failed error={}", e.getClass().getSimpleName());
    }
  }
}
