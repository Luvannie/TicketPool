package dev.ticketpool.notification;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ticketpool.notification.RawHttp.Reply;
import dev.ticketpool.notification.app.FailureCode;
import dev.ticketpool.notification.persistence.NotificationRepository;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(OutputCaptureExtension.class)
class TicketApiTest extends HttpTest {

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final String ADDRESS = "zz-api@example.test";

  @Autowired NotificationRepository repo;

  private UUID id;

  @BeforeEach
  void aliceHasATicket() {
    id = UUID.randomUUID();
    repo.insert(booking(id, ADDRESS));
  }

  private HttpResponse<String> ticket(String token, Object bookingId, String... headers) throws Exception {
    return send("GET", "/api/notifications/" + bookingId + "/ticket", token, headers);
  }

  private static void assertProblem(HttpResponse<String> response, int status, String code) {
    assertThat(response.statusCode()).as(response.body()).isEqualTo(status);
    assertThat(response.headers().firstValue("Content-Type").orElse("")).startsWith("application/problem+json");
    assertThat(JSON.readTree(response.body()).get("code").asString()).isEqualTo(code);
  }

  @Test
  void theOwnerReadsExactlyFourFields() throws Exception {
    HttpResponse<String> response = ticket("alice", id);
    assertThat(response.statusCode()).isEqualTo(200);
    JsonNode body = JSON.readTree(response.body());
    assertThat(body.propertyNames()).containsExactlyInAnyOrder("bookingId", "eventId", "ticketCode", "seats");
    assertThat(body.get("ticketCode").asString()).isEqualTo("TP-" + id.toString().substring(0, 8).toUpperCase());
    assertThat(body.get("seats").toString()).isEqualTo("[\"A:1:1\",\"A:1:2\"]");
  }

  /** Every state the row can be in, the same row before and after the change, and the state read back so that a failed setup cannot pass. */
  @Test
  void theStateOfTheMailDoesNotMatter() throws Exception {
    HttpResponse<String> pending = ticket("alice", id);
    assertThat(column(id, "state")).isEqualTo("PENDING");
    assertThat(pending.statusCode()).isEqualTo(200);

    repo.lease(id, 1, Duration.ofMinutes(2));
    assertThat(column(id, "state || ':' || attempts || ':' || (lease_until is not null)")).isEqualTo("PENDING:1:true");
    assertThat(ticket("alice", id).body()).isEqualTo(pending.body());

    assertThat(repo.markSent(id)).isTrue();
    assertThat(column(id, "state || ':' || (contact_email is null)")).isEqualTo("SENT:true");
    HttpResponse<String> sent = ticket("alice", id);
    assertThat(sent.statusCode()).isEqualTo(200);
    assertThat(sent.body()).isEqualTo(pending.body());

    UUID failed = UUID.randomUUID();
    repo.insert(booking(failed, ADDRESS));
    String beforeFailing = ticket("alice", failed).body();
    repo.lease(failed, 6, Duration.ofMinutes(2));
    assertThat(repo.giveUp(failed, 6, FailureCode.SMTP_TIMEOUT)).isTrue();
    assertThat(column(failed, "state || ':' || last_error")).isEqualTo("FAILED:SMTP_TIMEOUT");
    HttpResponse<String> afterFailing = ticket("alice", failed);
    assertThat(afterFailing.statusCode()).isEqualTo(200);
    assertThat(afterFailing.body()).isEqualTo(beforeFailing);

    UUID noRecipient = UUID.randomUUID();
    repo.insert(booking(noRecipient, null));
    assertThat(column(noRecipient, "state")).isEqualTo("NO_RECIPIENT");
    HttpResponse<String> withoutAddress = ticket("alice", noRecipient);
    assertThat(withoutAddress.statusCode()).isEqualTo(200);
    assertThat(JSON.readTree(withoutAddress.body()).get("bookingId").asString()).isEqualTo(noRecipient.toString());
  }

  @Test
  void anAdminReadsAnyTicket() throws Exception {
    HttpResponse<String> response = ticket("admin", id);
    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(JSON.readTree(response.body()).get("bookingId").asString()).isEqualTo(id.toString());
    assertProblem(ticket("admin", UUID.randomUUID()), 404, "TICKET_NOT_FOUND");
  }

  /** Same status, same body: nobody learns from the answer that a booking exists. The whole head is compared on the wire in TicketWireTest. */
  @Test
  void aMissingTicketSomeoneElsesAndANonIdAreTheSame404() throws Exception {
    HttpResponse<String> missing = ticket("alice", UUID.randomUUID());
    assertProblem(missing, 404, "TICKET_NOT_FOUND");
    for (HttpResponse<String> other : List.of(ticket("bob", id), ticket("olivia", id), ticket("no-subject", id), ticket("alice", "abc"),
        ticket("alice", "x".repeat(4000)))) {
      assertProblem(other, 404, "TICKET_NOT_FOUND");
      assertThat(other.body()).isEqualTo(missing.body());
    }
  }

  @Test
  void noTokenAndABadTokenAre401() throws Exception {
    assertThat(ticket(null, id).statusCode()).isEqualTo(401);
    assertThat(ticket("nobody", id).statusCode()).isEqualTo(401);
  }

  @Test
  void anAcceptHeaderWeCannotServeIs406WithoutATicket() throws Exception {
    HttpResponse<String> response = ticket("alice", id, "Accept", "text/html");
    assertThat(response.statusCode()).isEqualTo(406);
    assertThat(response.body()).doesNotContain("A:1:1");
  }

  @ParameterizedTest
  @ValueSource(strings = {"POST", "PUT", "DELETE"})
  void anotherMethodIs405(String method) throws Exception {
    assertProblem(send(method, "/api/notifications/" + id + "/ticket", "alice"), 405, "METHOD_NOT_ALLOWED");
  }

  @Test
  void aMultipartContentTypeIsNotParsedAndNothingIsLoggedAsAnError(CapturedOutput output) throws Exception {
    assertThat(ticket("alice", id, "Content-Type", "multipart/form-data").statusCode()).isEqualTo(200);
    assertProblem(ticket("alice", UUID.randomUUID(), "Content-Type", "multipart/mixed"), 404, "TICKET_NOT_FOUND");
    ticket("alice", "y".repeat(6000));
    assertThat(output.getAll()).doesNotContain("ERROR");
    assertThat(output.getAll().lines().mapToInt(String::length).max().orElse(0)).isLessThan(1000);
  }

  @Test
  void aDatabaseFailureIsA500WithoutDetail(CapturedOutput output) throws Exception {
    jdbc.execute("alter table notification rename to notification_away");
    HttpResponse<String> response;
    try {
      response = ticket("alice", id);
    } finally {
      jdbc.execute("alter table notification_away rename to notification");
    }
    assertProblem(response, 500, "INTERNAL_ERROR");
    assertThat(response.body()).doesNotContain("notification\"").doesNotContain("select").doesNotContain("zz-").doesNotContain("alice");
    assertThat(output.getAll()).contains("Unhandled exception").doesNotContain("select ").doesNotContain("zz-");
  }

  /** The address, the owner and the caller's subject are in the row and in the token: no answer, success or error, shows any of them. */
  @Test
  void noAnswerShowsTheAddressTheOwnerOrTheSubject() {
    String path = "/api/notifications/" + id + "/ticket";
    String missing = "/api/notifications/" + UUID.randomUUID() + "/ticket";
    List<Reply> replies = new ArrayList<>();
    for (String token : List.of("alice", "admin", "bob", "olivia", "no-subject", "nobody")) {
      replies.add(RawHttp.send(port, "GET", path, "Authorization: Bearer " + token));
      replies.add(RawHttp.send(port, "GET", missing, "Authorization: Bearer " + token));
      replies.add(RawHttp.send(port, "GET", path, "Authorization: Bearer " + token, "Accept: text/html"));
      replies.add(RawHttp.send(port, "POST", path, "Authorization: Bearer " + token));
    }
    replies.add(RawHttp.send(port, "GET", path));
    replies.add(RawHttp.send(port, "GET", "/api/notifications/" + ADDRESS + "/ticket", "Authorization: Bearer alice"));

    assertThat(replies.stream().map(Reply::status)).contains(200, 401, 404, 405, 406);
    for (Reply reply : replies) {
      assertThat(reply.head() + reply.body()).as(reply.head()).doesNotContain("zz-api").doesNotContain("example.test").doesNotContain("alice")
          .doesNotContain("bob").doesNotContain("olivia").doesNotContain("root");
    }
  }
}
