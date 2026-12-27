package dev.ticketpool.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

/** ADR 0011 D7: view REST công bố hold_expires_at để UI đếm ngược; trước khi giữ ghế xong thì giá trị là null. */
class BookingViewTest extends BookingRestTest {

  private JsonNode view(UUID id) throws Exception {
    return json(read("alice", id.toString()).andExpect(status().isOk()).andReturn());
  }

  @Test
  void holdExpiresAtIsNullInPendingAndCarriesTheStoredInstantAfterTheHold() throws Exception {
    JsonNode pending = view(seed(new Seed().state("PENDING").deadline(SOON)));

    assertThat(pending.has("holdExpiresAt")).as("the key is present even before the hold").isTrue();
    assertThat(pending.get("holdExpiresAt").isNull()).isTrue();

    UUID held = seed(new Seed().state("PAYMENT_PENDING").hold(LATER).deadline(SOON));
    Instant stored = jdbc.queryForObject("select hold_expires_at from booking where id = ?", Timestamp.class, held).toInstant();
    JsonNode paying = view(held);

    assertThat(paying.has("holdExpiresAt")).as("the key is present after the hold").isTrue();
    assertThat(paying.get("holdExpiresAt").isNull()).as("the stored instant is not hidden").isFalse();
    assertThat(Instant.parse(paying.get("holdExpiresAt").asString())).isEqualTo(stored);
  }
}
