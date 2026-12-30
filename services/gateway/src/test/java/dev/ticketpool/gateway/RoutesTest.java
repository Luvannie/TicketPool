package dev.ticketpool.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.RouteDefinition;
import org.springframework.cloud.gateway.route.RouteDefinitionLocator;

@SpringBootTest(properties = "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:1/jwks")
class RoutesTest {

  @Autowired RouteDefinitionLocator locator;

  @Test
  void routesIncludeBookingBehindTheApiPrefix() {
    List<RouteDefinition> routes = locator.getRouteDefinitions().collectList().block();

    assertThat(routes).extracting(RouteDefinition::getId)
        .contains("event-catalog", "seat-inventory", "booking");
    RouteDefinition booking = routes.stream()
        .filter(r -> r.getId().equals("booking")).findFirst().orElseThrow();
    assertThat(booking.getPredicates()).singleElement().satisfies(p -> {
      assertThat(p.getName()).isEqualTo("Path");
      assertThat(p.getArgs().values()).containsExactly("/api/bookings/**");
    });
    assertThat(booking.getUri()).hasPort(8084);
    assertThat(booking.getFilters()).isEmpty();
  }

  @Test
  void routesIncludeRealtimeBehindTheApiPrefix() {
    List<RouteDefinition> routes = locator.getRouteDefinitions().collectList().block();

    assertThat(routes).extracting(RouteDefinition::getId)
        .contains("event-catalog", "seat-inventory", "booking", "realtime");
    RouteDefinition realtime = routes.stream()
        .filter(r -> r.getId().equals("realtime")).findFirst().orElseThrow();
    assertThat(realtime.getPredicates()).singleElement().satisfies(p -> {
      assertThat(p.getName()).isEqualTo("Path");
      assertThat(p.getArgs().values()).containsExactly("/api/realtime/**");
    });
    assertThat(realtime.getUri()).hasPort(8085);
    assertThat(realtime.getFilters()).isEmpty();
  }

  @Test
  void routesIncludeNotificationBehindTheApiPrefix() {
    RouteDefinition notification = locator.getRouteDefinitions().collectList().block().stream()
        .filter(r -> r.getId().equals("notification")).findFirst().orElseThrow();
    assertThat(notification.getPredicates()).singleElement().satisfies(p -> {
      assertThat(p.getName()).isEqualTo("Path");
      assertThat(p.getArgs().values()).containsExactly("/api/notifications/**");
    });
    assertThat(notification.getUri()).hasPort(8086);
    assertThat(notification.getFilters()).isEmpty();
  }
}
