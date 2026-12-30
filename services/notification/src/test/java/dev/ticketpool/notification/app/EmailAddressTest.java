package dev.ticketpool.notification.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class EmailAddressTest {

  @ParameterizedTest
  @ValueSource(strings = {"alice@example.test", "a.b+tag@mail.example.test", "o'neil@example.test"})
  void anOrdinaryAddressIsUsable(String raw) {
    assertThat(EmailAddress.parse(raw)).map(EmailAddress::value).contains(raw);
  }

  @ParameterizedTest
  @NullSource
  @ValueSource(strings = {"", "   ", "alice", "alice@", "@example.test", "alice@localhost", "alice@@example.test",
      "alice@example.test ", "al ice@example.test", "alice@example.test,bob@example.test", "Alice <alice@example.test>",
      "alice@example.test\n", "alice@example.test\r\nBcc: bob@example.test", "alice\0@example.test", "alice@exa_mple.test",
      "a..b@example.test", ".a@example.test", "a.@example.test"})
  void anythingElseIsNoRecipient(String raw) {
    assertThat(EmailAddress.parse(raw)).isEmpty();
  }

  @Test
  void theColumnLengthIsTheLimit() {
    String longest = "a".repeat(64) + "@" + ("d".repeat(60) + ".").repeat(3) + "exampl";
    assertThat(longest).hasSize(EmailAddress.MAX_LENGTH);
    assertThat(EmailAddress.parse(longest)).isPresent();
    assertThat(EmailAddress.parse(longest + "e")).isEmpty();
    assertThat(EmailAddress.parse("a".repeat(65) + "@example.test")).as("a local part over 64 characters").isEmpty();
  }

  @Test
  void theAddressIsNeverPrinted() {
    EmailAddress address = new EmailAddress("alice@example.test");
    assertThat(address.toString()).doesNotContain("alice").doesNotContain("example");
    assertThatThrownBy(() -> new EmailAddress("alice@")).hasMessageNotContaining("alice");
    assertThat(address.domain()).isEqualTo("example.test");
  }
}
