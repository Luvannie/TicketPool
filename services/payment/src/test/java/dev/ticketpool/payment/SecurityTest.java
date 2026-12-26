package dev.ticketpool.payment;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.test.web.servlet.MockMvc;

/** Payment không có REST nghiệp vụ. Health mở; mọi đường khác bị từ chối (403: không có cơ chế đăng nhập nào được cấu hình). */
@AutoConfigureMockMvc
class SecurityTest extends PaymentIntegrationTest {

  @Autowired MockMvc mvc;
  @Autowired UserDetailsService users;

  @Test
  void healthIsOpenWithoutCredentials() throws Exception {
    mvc.perform(get("/actuator/health")).andExpect(status().isOk());
  }

  @Test
  void everyOtherPathIsDenied() throws Exception {
    mvc.perform(get("/")).andExpect(status().isForbidden());
    mvc.perform(get("/payments")).andExpect(status().isForbidden());
    mvc.perform(post("/payments")).andExpect(status().isForbidden());
    mvc.perform(get("/actuator/env")).andExpect(status().isForbidden());
  }

  @Test
  void noDefaultUserExists() {
    assertThatThrownBy(() -> users.loadUserByUsername("user")).isInstanceOf(UsernameNotFoundException.class);
  }
}
