package dev.ticketpool.notification.app;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TicketMailTest {

  private static final EmailAddress TO = new EmailAddress("alice@example.test");

  @Test
  void bothPartsCarryTheCodeAndEverySeat() {
    Ticket ticket = new Ticket(UUID.fromString("ab12cd3e-0000-4000-8000-000000000001"), UUID.randomUUID(), List.of("A:1:1", "A:1:2"));
    TicketMail mail = TicketMail.of(ticket, TO);
    assertThat(mail.subject()).isEqualTo("Vé TicketPool TP-AB12CD3E");
    assertThat(mail.text()).contains("TP-AB12CD3E", "A:1:1", "A:1:2");
    assertThat(mail.html()).contains("TP-AB12CD3E", "<li>A:1:1</li>", "<li>A:1:2</li>");
    assertThat(mail.toString()).doesNotContain("alice@");
  }

  @Test
  void aSeatNameIsTextInTheHtmlPart() {
    TicketMail mail = TicketMail.of(new Ticket(UUID.randomUUID(), UUID.randomUUID(), List.of("<script>x</script>")), TO);
    assertThat(mail.html()).doesNotContain("<script>").contains("&lt;script&gt;");
  }
}
