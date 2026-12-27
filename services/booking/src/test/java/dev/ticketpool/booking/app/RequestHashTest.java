package dev.ticketpool.booking.app;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** E10: SHA-256 hex của eventId, ghế sắp xếp và token; token vắng và token rỗng là một. Hàm thuần, không Spring. */
class RequestHashTest {

  private static final UUID EVENT = UUID.fromString("0f0e0d0c-0b0a-4908-8706-050403020100");

  @Test
  void theFormatIsPinnedByAnIndependentlyComputedVector() {
    assertThat(RequestHash.of(EVENT, List.of("A:1:2", "A:1:1"), "test_ok"))
        .as("printf 'eventId\\nA:1:1\\nA:1:2\\ntest_ok' | sha256sum")
        .isEqualTo("9d5a53810f557c3f24d5efe377c751b77f2958907702910f0d1b0ff703bffaea");
    assertThat(RequestHash.of(EVENT, List.of("A:1:1", "A:1:2"), null))
        .as("printf 'eventId\\nA:1:1\\nA:1:2\\n' | sha256sum")
        .isEqualTo("a18ec578fb8cff04ed0b0a119e69d90b7def09202cf501c45445b8536daa2cda");
  }

  @Test
  void itIsSixtyFourLowerCaseHexCharactersToFitCharSixtyFour() {
    assertThat(RequestHash.of(EVENT, List.of("A:1:1"), null)).matches("[0-9a-f]{64}");
  }

  @Test
  void seatOrderDoesNotChangeTheHash() {
    assertThat(RequestHash.of(EVENT, List.of("C", "A", "B"), "t")).isEqualTo(RequestHash.of(EVENT, List.of("A", "B", "C"), "t"));
  }

  @Test
  void anAbsentTokenAndAnEmptyTokenAreOneBodyButAnExplicitTestOkIsAnother() {
    String absent = RequestHash.of(EVENT, List.of("A"), null);
    assertThat(RequestHash.of(EVENT, List.of("A"), "")).isEqualTo(absent);
    assertThat(RequestHash.of(EVENT, List.of("A"), "test_ok")).isNotEqualTo(absent);
  }

  @Test
  void everyPartOfTheBodyChangesTheHash() {
    String base = RequestHash.of(EVENT, List.of("A", "B"), "t");
    assertThat(RequestHash.of(UUID.randomUUID(), List.of("A", "B"), "t")).isNotEqualTo(base);
    assertThat(RequestHash.of(EVENT, List.of("A", "C"), "t")).isNotEqualTo(base);
    assertThat(RequestHash.of(EVENT, List.of("A"), "t")).isNotEqualTo(base);
    assertThat(RequestHash.of(EVENT, List.of("A", "B"), "u")).isNotEqualTo(base);
  }

  /** Dấu phẩy là ký tự hợp lệ của một khóa ghế; một dấu phẩy làm dấu tách thì ["a,b"] và ["a","b"] trùng hash. */
  @Test
  void aSeatWithACommaAndTwoSeatsDoNotCollide() {
    assertThat(RequestHash.of(EVENT, List.of("a,b"), null)).isNotEqualTo(RequestHash.of(EVENT, List.of("a", "b"), null));
  }

  /** Token đứng cuối sau một dấu xuống dòng mà ghế và token đều không có: ["a"] với token "b" khác ["a","b"] với token rỗng. */
  @Test
  void aTokenAndASeatAreNeverConfused() {
    assertThat(RequestHash.of(EVENT, List.of("a"), "b")).isNotEqualTo(RequestHash.of(EVENT, List.of("a", "b"), null));
  }
}
