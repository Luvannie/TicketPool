package dev.ticketpool.booking.config;

import dev.ticketpool.booking.app.DeadlineService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/** Gọi DeadlineService mỗi booking.deadline.interval; lô đầy thì chạy tiếp ngay cho tới khi hết dòng đến hạn (như CompleterScheduler của payment). */
@Configuration(proxyBeanMethods = false)
@EnableScheduling
@ConditionalOnProperty(name = "booking.deadline.enabled", havingValue = "true", matchIfMissing = true)
class DeadlineScheduler {

  private final DeadlineService service;

  DeadlineScheduler(DeadlineService service) {
    this.service = service;
  }

  @Scheduled(fixedDelayString = "${booking.deadline.interval}")
  void tick() {
    while (service.runOnce() >= service.batch()) {
      continue;
    }
  }
}
