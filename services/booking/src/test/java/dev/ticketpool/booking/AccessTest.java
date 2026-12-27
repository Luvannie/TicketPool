package dev.ticketpool.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

/**
 * E12 và ADR 0008 mục 3.4 và 5: chỉ chủ (jwt.sub == owner) hoặc admin đọc và hủy; người khác và booking không tồn tại nhận CÙNG MỘT 404
 * (olivia nhận 404, không 403). Token đi qua bộ chuyển đổi vai thật; admin chỉ là test đơn vị vì realm Keycloak không có user admin.
 */
class AccessTest extends BookingRestTest {

  private String aliceBooking() throws Exception {
    return json(create("alice", "key-1", body("A:1:1", "A:1:2")).andExpect(status().isAccepted()).andReturn()).get("id").asString();
  }

  @Test
  void theOwnerReadsHerBooking() throws Exception {
    String id = aliceBooking();

    MvcResult result = read("alice", id).andExpect(status().isOk()).andReturn();

    JsonNode view = json(result);
    assertThat(view.get("id").asString()).isEqualTo(id);
    assertThat(view.get("state").asString()).isEqualTo("PENDING");
    assertThat(view.properties().stream().map(Map.Entry::getKey))
        .containsExactlyInAnyOrder("id", "eventId", "seats", "state", "outcome", "failureCode", "paymentDeadline", "amountMinor", "currency", "createdAt", "updatedAt");
  }

  @Test
  void oliviaGetsA404AndNotA403ForAlicesBooking() throws Exception {
    String id = aliceBooking();

    read("olivia", id).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("BOOKING_NOT_FOUND"));
  }

  @Test
  void anotherCustomerGetsA404TooAndAnAdminReadsAnyBooking() throws Exception {
    String id = aliceBooking();

    read("bob", id).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("BOOKING_NOT_FOUND"));
    read("admin", id).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id));
  }

  @Test
  void noTokenIs401OnEveryRoute() throws Exception {
    String id = aliceBooking();

    create(null, "key-2", body("A:1:3")).andExpect(status().isUnauthorized());
    read(null, id).andExpect(status().isUnauthorized());
    cancel(null, id).andExpect(status().isUnauthorized());
    assertThat(bookings()).isEqualTo(1);
  }

  @Test
  void anUnknownTokenIs401() throws Exception {
    create("nobody", "key-2", body("A:1:3")).andExpect(status().isUnauthorized());
  }

  @Test
  void oliviaCannotCreateABookingAndNeitherCanAnAdmin() throws Exception {
    create("olivia", "key-1", body("A:1:1")).andExpect(status().isForbidden());
    create("admin", "key-1", body("A:1:1")).andExpect(status().isForbidden());

    assertThat(bookings()).isZero();
    assertThat(outboxRows()).isZero();
  }

  /** Cùng trạng thái, cùng tiêu đề, cùng thân (từng byte): không ai phân biệt được "không có" với "của người khác". */
  @Test
  void aMissingBookingAndSomeoneElsesBookingAreIndistinguishable() throws Exception {
    String id = aliceBooking();
    String missing = UUID.randomUUID().toString();

    MvcResult noRow = read("alice", missing).andExpect(status().isNotFound()).andReturn();
    MvcResult notYours = read("olivia", id).andExpect(status().isNotFound()).andReturn();
    MvcResult notAnId = read("alice", "not-a-uuid").andExpect(status().isNotFound()).andReturn();
    MvcResult cancelNoRow = cancel("alice", missing).andExpect(status().isNotFound()).andReturn();
    MvcResult cancelNotYours = cancel("olivia", id).andExpect(status().isNotFound()).andReturn();

    String body = text(noRow);
    assertThat(json(noRow).get("code").asString()).isEqualTo("BOOKING_NOT_FOUND");
    for (MvcResult other : new MvcResult[] {notYours, notAnId, cancelNoRow, cancelNotYours}) {
      assertThat(text(other)).isEqualTo(body);
      assertThat(other.getResponse().getContentType()).isEqualTo(noRow.getResponse().getContentType());
      assertThat(other.getResponse().getHeaderNames()).containsExactlyInAnyOrderElementsOf(noRow.getResponse().getHeaderNames());
    }
    assertThat(body).doesNotContain(id).doesNotContain(missing);
  }

  @Test
  void oliviaCannotCancelAlicesBookingAndTheRowIsUnchanged() throws Exception {
    String id = aliceBooking();
    String before = rowOf(id);
    int outbox = outboxRows();

    cancel("olivia", id).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("BOOKING_NOT_FOUND"));

    assertThat(rowOf(id)).isEqualTo(before);
    assertThat(outboxRows()).isEqualTo(outbox);
  }

  /** ADR 0008 mục 5: "hủy cùng quy tắc với GET", nên admin hủy được booking của người khác. */
  @Test
  void anAdminCancelsAnyBooking() throws Exception {
    String id = aliceBooking();

    cancel("admin", id).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id)).andExpect(jsonPath("$.state").value("CANCELLED"));
  }
}
