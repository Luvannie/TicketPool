package dev.ticketpool.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MvcResult;

/** Idempotency-Key (ADR 0008 mục 5, E10): cùng khóa cùng thân là cùng booking; cùng khóa khác thân là 422; khóa thuộc về từng chủ. */
class IdempotencyTest extends BookingRestTest {

  private String idOf(MvcResult result) throws Exception {
    return json(result).get("id").asString();
  }

  @Test
  void replayWithTheSameBodyReturns202WithTheSameIdAndNoSecondMessage() throws Exception {
    String first = idOf(create("alice", "key-1", body("A:1:1", "A:1:2")).andExpect(status().isAccepted()).andReturn());
    MvcResult replay = create("alice", "key-1", body("A:1:1", "A:1:2")).andExpect(status().isAccepted()).andReturn();

    assertThat(idOf(replay)).isEqualTo(first);
    assertThat(replay.getResponse().getHeader("Location")).isEqualTo("/api/bookings/" + first);
    assertThat(bookings()).isEqualTo(1);
    assertThat(outboxRows("HoldSeats")).as("no second HoldSeats").isEqualTo(1);
    assertThat(outboxRows()).isEqualTo(1);
  }

  @Test
  void aReplayShowsTheCurrentStateOfTheBooking() throws Exception {
    String id = idOf(create("alice", "key-1", body("A:1:1")).andReturn());
    jdbc.update("update booking set state = 'FAILED', failure_code = 'SEAT_ALREADY_HELD', deadline_at = null where id = ?::uuid", id);

    create("alice", "key-1", body("A:1:1")).andExpect(status().isAccepted())
        .andExpect(jsonPath("$.id").value(id)).andExpect(jsonPath("$.state").value("FAILED")).andExpect(jsonPath("$.failureCode").value("SEAT_ALREADY_HELD"));
  }

  @Test
  void sameKeyDifferentSeatsIs422() throws Exception {
    create("alice", "key-1", body("A:1:1", "A:1:2")).andExpect(status().isAccepted());

    create("alice", "key-1", body("A:1:1", "A:1:3")).andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_REUSED"));
    assertThat(bookings()).isEqualTo(1);
    assertThat(outboxRows()).isEqualTo(1);
  }

  @Test
  void sameKeyDifferentTokenIs422() throws Exception {
    create("alice", "key-1", body(List.of("A:1:1"), "test_declined")).andExpect(status().isAccepted());

    create("alice", "key-1", body(List.of("A:1:1"), "test_slow")).andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_REUSED"));
  }

  @Test
  void sameKeyDifferentEventIs422() throws Exception {
    create("alice", "key-1", body("A:1:1")).andExpect(status().isAccepted());

    create("alice", "key-1", bodyFor(UUID.randomUUID(), List.of("A:1:1"), null)).andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_REUSED"));
  }

  @Test
  void sameKeyDifferentOwnerIsADifferentBooking() throws Exception {
    String alice = idOf(create("alice", "key-1", body("A:1:1")).andExpect(status().isAccepted()).andReturn());
    String bob = idOf(create("bob", "key-1", body("A:1:1")).andExpect(status().isAccepted()).andReturn());

    assertThat(bob).isNotEqualTo(alice);
    assertThat(bookings()).isEqualTo(2);
    assertThat(outboxRows("HoldSeats")).isEqualTo(2);
  }

  @Test
  void seatOrderDoesNotChangeTheHash() throws Exception {
    String first = idOf(create("alice", "key-1", body("B:2:2", "A:1:1", "A:1:3")).andExpect(status().isAccepted()).andReturn());

    String second = idOf(create("alice", "key-1", body("A:1:3", "B:2:2", "A:1:1")).andExpect(status().isAccepted()).andReturn());

    assertThat(second).isEqualTo(first);
    assertThat(outboxRows("HoldSeats")).isEqualTo(1);
  }

  /** E10: tách ghế bằng dấu phẩy trong bản đầu của kế hoạch làm hai thân khác nhau cho cùng một hash. */
  @Test
  void aSeatContainingACommaIsNotTheSameBodyAsTwoSeats() throws Exception {
    create("alice", "key-1", body("A:1:1,A:1:2")).andExpect(status().isAccepted());

    create("alice", "key-1", body("A:1:1", "A:1:2")).andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_REUSED"));
  }

  @Test
  void anAbsentTokenAndAnEmptyTokenAreTheSameBodyButExplicitTestOkIsNot() throws Exception {
    String absent = idOf(create("alice", "key-1", body("A:1:1")).andExpect(status().isAccepted()).andReturn());

    String empty = idOf(create("alice", "key-1", body(List.of("A:1:1"), "")).andExpect(status().isAccepted()).andReturn());
    String explicitNull = idOf(create("alice", "key-1",
        "{\"eventId\":\"" + EVENT + "\",\"seats\":[\"A:1:1\"],\"paymentToken\":null}").andExpect(status().isAccepted()).andReturn());

    assertThat(empty).isEqualTo(absent);
    assertThat(explicitNull).isEqualTo(absent);
    create("alice", "key-1", body(List.of("A:1:1"), "test_ok")).andExpect(status().isUnprocessableEntity())
        .andExpect(jsonPath("$.code").value("IDEMPOTENCY_KEY_REUSED"));
    assertThat(outboxRows("HoldSeats")).isEqualTo(1);
  }

  @Test
  void eightSimultaneousRequestsWithOneKeyMakeOneBookingAndOneHoldSeats() throws Exception {
    int threads = 8;
    ExecutorService pool = Executors.newFixedThreadPool(threads);
    CountDownLatch ready = new CountDownLatch(threads);
    CountDownLatch go = new CountDownLatch(1);
    try {
      List<Future<MvcResult>> futures = new ArrayList<>();
      for (int i = 0; i < threads; i++) {
        futures.add(pool.submit(() -> {
          ready.countDown();
          go.await();
          return create("alice", "one-key", body("A:1:1", "A:1:2")).andReturn();
        }));
      }
      assertThat(ready.await(10, TimeUnit.SECONDS)).isTrue();
      go.countDown();

      Set<String> ids = new HashSet<>();
      for (Future<MvcResult> future : futures) {
        MvcResult result = future.get(30, TimeUnit.SECONDS);
        assertThat(result.getResponse().getStatus()).as(text(result)).isEqualTo(202);
        ids.add(idOf(result));
      }
      assertThat(ids).hasSize(1);
    } finally {
      pool.shutdownNow();
    }

    assertThat(bookings()).isEqualTo(1);
    assertThat(outboxRows("HoldSeats")).isEqualTo(1);
    assertThat(outboxRows()).isEqualTo(1);
  }
}
