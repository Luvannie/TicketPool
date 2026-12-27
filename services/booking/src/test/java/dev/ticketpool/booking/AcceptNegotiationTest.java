package dev.ticketpool.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Một Accept mà phản hồi không đáp ứng được phải bị từ chối 406 TRƯỚC khi bộ xử lý chạy: nếu không, tạo hoặc hủy đã commit rồi mới tới lúc
 * ghi thân trả lời thất bại 406, và client được báo "lỗi" cho một việc đã xảy ra. Bốn giá trị đáp ứng được (không có, ký tự đại diện, application/json,
 * application/problem+json) giữ nguyên hành vi, kể cả thân lỗi problem+json; các giá trị bên dưới là kết quả đo trước khi thêm produces.
 */
class AcceptNegotiationTest extends BookingRestTest {

  private ResultActions perform(MockHttpServletRequestBuilder request, String accept) throws Exception {
    request.header("Authorization", "Bearer alice");
    if (accept != null) {
      request.header("Accept", accept);
    }
    return mvc.perform(request);
  }

  private ResultActions createAccepting(String accept, String key, String body) throws Exception {
    MockHttpServletRequestBuilder request = post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(body);
    if (key != null) {
      request.header("Idempotency-Key", key);
    }
    return perform(request, accept);
  }

  @ParameterizedTest(name = "Accept {0}")
  @ValueSource(strings = {"application/xml", "text/html", "text/plain", "garbage"})
  void anAcceptTheResponseCannotSatisfyIsRefusedBeforeAnythingIsWritten(String accept) throws Exception {
    createAccepting(accept, "key-1", body("A:1:1")).andExpect(status().isNotAcceptable());

    assertThat(bookings()).as("bookings").isZero();
    assertThat(outboxRows()).as("outbox rows").isZero();
  }

  @ParameterizedTest(name = "Accept {0}")
  @ValueSource(strings = {"application/xml", "text/html", "text/plain", "garbage"})
  void anUnsatisfiableAcceptDoesNotCancelAndTheBookingCanStillBeCancelled(String accept) throws Exception {
    String id = json(createAccepting(null, "key-1", body("A:1:1")).andExpect(status().isAccepted()).andReturn()).get("id").asString();
    String row = rowOf(id);
    int outbox = outboxRows();

    perform(post("/api/bookings/" + id + "/cancel"), accept).andExpect(status().isNotAcceptable());
    perform(get("/api/bookings/" + id), accept).andExpect(status().isNotAcceptable());

    assertThat(rowOf(id)).isEqualTo(row);
    assertThat(outboxRows()).isEqualTo(outbox);
    perform(post("/api/bookings/" + id + "/cancel"), null).andExpect(status().isOk()).andExpect(jsonPath("$.state").value("CANCELLED"));
  }

  @ParameterizedTest(name = "Accept {0}")
  @NullSource
  @ValueSource(strings = {"*/*", "application/json", "application/problem+json"})
  void anAcceptTheResponseCanSatisfyChangesNothingNotEvenTheErrorBodies(String accept) throws Exception {
    String success = MediaType.APPLICATION_PROBLEM_JSON_VALUE.equals(accept) ? MediaType.APPLICATION_PROBLEM_JSON_VALUE : MediaType.APPLICATION_JSON_VALUE;
    String problem = MediaType.APPLICATION_PROBLEM_JSON_VALUE;

    MvcResult created = createAccepting(accept, "key-1", body("A:1:1")).andExpect(status().isAccepted()).andReturn();
    String id = json(created).get("id").asString();
    assertThat(created.getResponse().getContentType()).isEqualTo(success);
    assertThat(created.getResponse().getHeader("Location")).isEqualTo("/api/bookings/" + id);
    assertThat(perform(get("/api/bookings/" + id), accept).andExpect(status().isOk()).andReturn().getResponse().getContentType()).isEqualTo(success);

    for (ResultActions error : new ResultActions[] {
        perform(get("/api/bookings/" + UUID.randomUUID()), accept).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("BOOKING_NOT_FOUND")),
        perform(get("/api/bookings/not-a-uuid"), accept).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("BOOKING_NOT_FOUND")),
        perform(post("/api/bookings/" + UUID.randomUUID() + "/cancel"), accept).andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("BOOKING_NOT_FOUND")),
        createAccepting(accept, null, body("A:1:2")).andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_BOOKING_REQUEST")),
        createAccepting(accept, "key-2", "[]").andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("INVALID_BOOKING_REQUEST")),
        createAccepting(accept, "key-1", body("A:1:9")).andExpect(status().is(422)).andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_REUSED")),
        perform(post("/api/bookings").contentType(MediaType.TEXT_PLAIN).content("x").header("Idempotency-Key", "key-3"), accept)
            .andExpect(status().isUnsupportedMediaType()).andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"))}) {
      assertThat(error.andReturn().getResponse().getContentType()).isEqualTo(problem);
    }

    MvcResult cancelled = perform(post("/api/bookings/" + id + "/cancel"), accept).andExpect(status().isOk()).andExpect(jsonPath("$.state").value("CANCELLED")).andReturn();
    assertThat(cancelled.getResponse().getContentType()).isEqualTo(success);
  }
}
