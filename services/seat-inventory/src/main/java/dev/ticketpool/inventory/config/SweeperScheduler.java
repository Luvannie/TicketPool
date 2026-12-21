package dev.ticketpool.inventory.config;

import dev.ticketpool.inventory.app.ExpirySweeper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
@ConditionalOnProperty(name = "inventory.sweeper.enabled", havingValue = "true", matchIfMissing = true)
class SweeperScheduler {

  private final ExpirySweeper sweeper;

  SweeperScheduler(ExpirySweeper sweeper) {
    this.sweeper = sweeper;
  }

  @Scheduled(fixedDelayString = "${inventory.sweeper.interval:PT5S}")
  void tick() {
    while (sweeper.sweepOnce() >= ExpirySweeper.BATCH) {
      // còn hold quá hạn: quét tiếp ngay
    }
  }
}
