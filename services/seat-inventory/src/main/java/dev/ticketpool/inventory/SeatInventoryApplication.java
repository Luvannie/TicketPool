package dev.ticketpool.inventory;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class SeatInventoryApplication {
  public static void main(String[] args) {
    SpringApplication.run(SeatInventoryApplication.class, args);
  }
}
