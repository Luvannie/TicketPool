package dev.ticketpool.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.JsonNode;

/**
 * Danh tính của người gọi lấy từ token (owner là jwt.sub, contactEmail là claim email) có giới hạn của cột: owner varchar(100) not null,
 * contact_email varchar(254). Một token đúng chữ ký nhưng có sub vắng, trắng, dài hơn 100 ký tự hoặc có ký tự điều khiển không dùng được
 * cho API này: 401 cùng một thân problem+json cố định ở MỌI đường, không giá trị nào lọt ra, không dòng nào đổi. Một claim email ngoài
 * giới hạn (dài hơn 254, có ký tự điều khiển, trắng) chỉ là không có email (E11): booking vẫn được tạo.
 */
class CallerIdentityTest extends BookingRestTest {

  private static final JsonNode FIXED_BODY = JSON.readTree(
      "{\"title\":\"Unauthorized\",\"status\":401,\"detail\":\"The token cannot be used for this API\",\"code\":\"INVALID_TOKEN\"}");

  static Stream<String> unusableSubjects() {
    return Stream.of("no-subject", "empty-subject", "blank-subject", "long-subject", "control-subject", "nul-subject", "newline-subject",
        "line-separator-subject", "lone-surrogate-subject");
  }

  static Stream<String> unusableEmails() {
    return Stream.of("long-email", "control-email", "nul-email", "newline-email", "blank-email");
  }

  private String aliceBooking() throws Exception {
    return json(create("alice", "key-1", body("A:1:1", "A:1:2")).andExpect(status().isAccepted()).andReturn()).get("id").asString();
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("unusableSubjects")
  void aSubjectOutsideTheLimitsIs401OnEveryRouteWithOneFixedBodyAndChangesNothing(String token) throws Exception {
    String id = aliceBooking();
    String before = rowOf(id);
    int outbox = outboxRows();

    List<ResultActions> attempts = List.of(create(token, "key-2", body("A:1:3")), read(token, id), cancel(token, id));

    for (ResultActions attempt : attempts) {
      MvcResult result = attempt.andExpect(status().isUnauthorized()).andReturn();
      assertThat(result.getResponse().getContentType()).startsWith("application/problem+json");
      assertThat(result.getResponse().getHeader("WWW-Authenticate")).isEqualTo("Bearer error=\"invalid_token\"");
      assertThat(json(result)).as("the body is this literal for every route and every kind of bad subject").isEqualTo(FIXED_BODY);
      assertThat(text(result)).doesNotContain(MARK).doesNotContain(id);
    }
    assertThat(bookings()).as("only alice's booking").isEqualTo(1);
    assertThat(outboxRows()).isEqualTo(outbox);
    assertThat(rowOf(id)).isEqualTo(before);
  }

  @Test
  void aSubjectOfExactlyOneHundredCharactersIsAcceptedAndOwnsItsBooking() throws Exception {
    String id = json(create("limit-subject", "key-1", body("A:1:1")).andExpect(status().isAccepted()).andReturn()).get("id").asString();

    assertThat(jdbc.queryForObject("select owner from booking", String.class)).isEqualTo("s".repeat(100));
    read("limit-subject", id).andExpect(status().isOk());
    read("alice", id).andExpect(status().isNotFound());
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("unusableEmails")
  void anEmailClaimOutsideTheLimitsIsTreatedAsAbsentAndTheBookingIsStillCreated(String token) throws Exception {
    MvcResult result = create(token, "key-1", body("A:1:1")).andExpect(status().isAccepted()).andReturn();

    assertThat(text(result)).doesNotContain(MARK);
    assertThat(jdbc.queryForObject("select contact_email from booking", String.class)).isNull();
    assertThat(jdbc.queryForObject("select owner from booking", String.class)).isEqualTo("dave");
    assertThat(outboxRows("HoldSeats")).isEqualTo(1);
    assertThat(jdbc.queryForObject("select count(*) from outbox where envelope::text like ?", Integer.class, "%" + MARK + "%"))
        .as("nothing of the claim reaches the outbox").isZero();
  }

  @Test
  void anEmailOfExactlyTwoHundredFiftyFourCharactersIsStoredAsSent() throws Exception {
    create("limit-email", "key-1", body("A:1:1")).andExpect(status().isAccepted());

    String stored = jdbc.queryForObject("select contact_email from booking", String.class);
    assertThat(stored).hasSize(254).startsWith(MARK);
  }
}
