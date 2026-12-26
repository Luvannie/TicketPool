package dev.ticketpool.payment.config;

import dev.ticketpool.payment.app.PaymentCompleter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
@ConditionalOnProperty(name = "payment.completer.enabled", havingValue = "true", matchIfMissing = true)
class CompleterScheduler {

  private final PaymentCompleter completer;

  CompleterScheduler(PaymentCompleter completer) {
    this.completer = completer;
  }

  @Scheduled(fixedDelayString = "${payment.completer.interval:PT0.5S}")
  void tick() {
    while (completer.completeDue() >= PaymentCompleter.BATCH) {
      // còn dòng đến hạn: hoàn tất tiếp ngay
    }
  }
}
