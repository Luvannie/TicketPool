package dev.ticketpool.inventory;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.ticketpool.inventory.app.CatalogLayout;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
@Import(JwtRoleWiringTest.KeycloakLikeTokens.class)
class JwtRoleWiringTest extends InventoryIntegrationTest {

  @TestConfiguration(proxyBeanMethods = false)
  static class KeycloakLikeTokens {
    @Bean
    @Primary
    JwtDecoder jwtDecoder() {
      return token -> {
        var builder = Jwt.withTokenValue(token).header("alg", "none").subject("user")
            .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(300));
        if (token.equals("organizer")) {
          builder.claim("realm_access", Map.of("roles", List.of("organizer")));
        } else if (token.equals("customer")) {
          builder.claim("realm_access", Map.of("roles", List.of("customer")));
        } else {
          builder.claim("scope", "none");
        }
        return builder.build();
      };
    }
  }

  @Autowired MockMvc mvc;
  @Autowired FakeCatalogConfig.FakeCatalogClient catalog;

  private String openUrl(UUID event) {
    return "/api/inventory/events/" + event + "/open";
  }

  @Test
  void keycloakOrganizerTokenCanOpenSales() throws Exception {
    UUID event = UUID.randomUUID();
    catalog.layouts.put(event, new CatalogLayout(List.of(new CatalogLayout.Section("A", List.of(new CatalogLayout.Row("1", 2))))));

    mvc.perform(post(openUrl(event)).header("Authorization", "Bearer organizer")).andExpect(status().isOk());
  }

  @Test
  void keycloakCustomerTokenCannotOpenSales() throws Exception {
    mvc.perform(post(openUrl(UUID.randomUUID())).header("Authorization", "Bearer customer")).andExpect(status().isForbidden());
  }

  @Test
  void tokenWithoutRealmRolesCannotOpenSales() throws Exception {
    mvc.perform(post(openUrl(UUID.randomUUID())).header("Authorization", "Bearer plain")).andExpect(status().isForbidden());
  }
}
