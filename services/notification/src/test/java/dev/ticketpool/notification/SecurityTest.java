package dev.ticketpool.notification;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
class SecurityTest extends NotificationIntegrationTest {

  @Autowired MockMvc mvc;

  @Test
  void healthIsOpenWithoutAToken() throws Exception {
    mvc.perform(get("/actuator/health")).andExpect(status().isOk());
  }

  @Test
  void aTicketRequiresAToken() throws Exception {
    mvc.perform(get("/api/notifications/" + UUID.randomUUID() + "/ticket")).andExpect(status().isUnauthorized());
  }
}
