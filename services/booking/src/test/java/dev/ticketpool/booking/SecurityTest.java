package dev.ticketpool.booking;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

/** Booking là resource server JWT như seat-inventory: health mở, mọi đường khác cần token (E12). */
@AutoConfigureMockMvc
class SecurityTest extends BookingIntegrationTest {

  @Autowired MockMvc mvc;

  @Test
  void healthIsOpenWithoutAToken() throws Exception {
    mvc.perform(get("/actuator/health")).andExpect(status().isOk());
  }

  @Test
  void bookingsRequireAToken() throws Exception {
    mvc.perform(get("/api/bookings/" + UUID.randomUUID())).andExpect(status().isUnauthorized());
  }

  /** Một token hợp lệ đi qua bảo mật tới controller và nhận 404 vì booking không tồn tại, không phải 401 hay 403. */
  @Test
  void aValidTokenPassesSecurity() throws Exception {
    mvc.perform(get("/api/bookings/" + UUID.randomUUID()).with(jwt())).andExpect(status().isNotFound());
  }
}
