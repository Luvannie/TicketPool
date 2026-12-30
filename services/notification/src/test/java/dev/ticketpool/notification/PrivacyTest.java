package dev.ticketpool.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import dev.ticketpool.messaging.EnvelopeCodec;
import dev.ticketpool.notification.app.ConfirmedBooking;
import dev.ticketpool.notification.app.DeliveryService;
import dev.ticketpool.notification.app.EmailAddress;
import dev.ticketpool.notification.app.Ticket;
import dev.ticketpool.notification.mail.FakeSmtpServer;
import dev.ticketpool.notification.mail.MailSenderConfig;
import dev.ticketpool.notification.messaging.BookingEventHandler;
import dev.ticketpool.notification.persistence.NotificationRepository;
import io.micrometer.core.instrument.MeterRegistry;
import java.net.http.HttpResponse;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.logging.LogLevel;
import org.springframework.boot.logging.LoggingSystem;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

/**
 * The address of a booking leaves this service in one way: the mail. Every other path is followed here with a marker address. The dead-letter path
 * is closed by ArchitectureTest.theOutboxHalfOfTheLibraryIsNotUsed and watched on a real broker in BookingEventsKafkaTest (this class never starts the listener).
 */
@ExtendWith(OutputCaptureExtension.class)
class PrivacyTest extends HttpTest {

  private static final String SECRET = "zz-privacy";
  private static final String ADDRESS = SECRET + "@example.test";

  @Autowired BookingEventHandler handler;
  @Autowired EnvelopeCodec codec;
  @Autowired NotificationRepository repo;
  @Autowired MeterRegistry meters;

  private UUID confirmed() throws Exception {
    UUID bookingId = UUID.randomUUID();
    handler.handle(codec.read(EventJson.confirmed(UUID.randomUUID(), bookingId, "\"" + ADDRESS + "\"")));
    return bookingId;
  }

  private void deliverTo(FakeSmtpServer server) {
    new DeliveryService(repo, TestProperties.defaults(), new MailSenderConfig().mailSender(TestProperties.smtp("127.0.0.1", server.port())), tm).runDue();
  }

  @Test
  void aBookingGoesThroughEveryPathAndTheAddressStaysOut(CapturedOutput output) throws Exception {
    UUID delivered = confirmed();
    assertThat(column(delivered, "contact_email")).as("the row holds the address until the mail is out").isEqualTo(ADDRESS);
    try (var server = new FakeSmtpServer(FakeSmtpServer.Mode.ACCEPT)) {
      deliverTo(server);
      assertThat(server.mails).as("the address leaves by mail").hasSize(1);
      assertThat(server.mails.get(0)).contains(ADDRESS);
    }
    assertThat(column(delivered, "state || ':' || (contact_email is null)")).isEqualTo("SENT:true");

    UUID refused = confirmed();
    try (var server = new FakeSmtpServer(FakeSmtpServer.Mode.REJECT_RECIPIENT)) {
      deliverTo(server);
    }
    assertThat(column(refused, "last_error")).isEqualTo("SMTP_REJECTED");

    UUID mailed = confirmed();
    new DeliveryService(repo, TestProperties.defaults(), new MailSenderConfig().mailSender(TestProperties.defaults()), tm).runDue();
    assertThat(column(mailed, "notification")).contains("SENT").doesNotContain(SECRET);

    String ticketPath = "/api/notifications/" + refused + "/ticket";
    Map<String, HttpResponse<String>> answers = new LinkedHashMap<>();
    Map<String, Integer> statuses = new LinkedHashMap<>();
    answers.put("the owner, a mail that was refused", send("GET", ticketPath, "alice"));
    statuses.put("the owner, a mail that was refused", 200);
    answers.put("the owner, a mail that was sent", send("GET", "/api/notifications/" + mailed + "/ticket", "alice"));
    statuses.put("the owner, a mail that was sent", 200);
    answers.put("someone else", send("GET", ticketPath, "bob"));
    statuses.put("someone else", 404);
    answers.put("an Accept that cannot be served", send("GET", ticketPath, "alice", "Accept", "text/html"));
    statuses.put("an Accept that cannot be served", 406);
    answers.put("the address as id", send("GET", "/api/notifications/" + ADDRESS + "/ticket", "alice"));
    statuses.put("the address as id", 404);
    answers.put("the health endpoint", send("GET", "/actuator/health", null));
    statuses.put("the health endpoint", 200);
    answers.forEach((what, response) -> {
      assertThat(response.statusCode()).as(what).isEqualTo(statuses.get(what));
      assertThat(response.body() + response.headers().map()).as(what).doesNotContain(SECRET);
    });

    assertThat(meters.getMeters().stream().map(meter -> meter.getId().toString()).collect(Collectors.joining())).isNotEmpty().doesNotContain(SECRET);
    assertThat(output.getAll()).as("the log of the whole flow").contains(mailed.toString()).doesNotContain(SECRET);
  }

  /** What an operator does to find a fault. The libraries that know the address have a level of their own in application.yaml, which root does not change. */
  @Test
  void anOperatorWhoRaisesTheRootLoggerToDebugStillSeesNoAddress(CapturedOutput output) throws Exception {
    LoggingSystem logging = LoggingSystem.get(getClass().getClassLoader());
    logging.setLogLevel(LoggingSystem.ROOT_LOGGER_NAME, LogLevel.DEBUG);
    try (var server = new FakeSmtpServer(FakeSmtpServer.Mode.ACCEPT)) {
      confirmed();
      deliverTo(server);
      assertThat(server.mails).hasSize(1);
    } finally {
      logging.setLogLevel(LoggingSystem.ROOT_LOGGER_NAME, LogLevel.INFO);
    }
    assertThat(output.getAll().lines().filter(line -> line.contains(" DEBUG "))).as("root is at DEBUG").isNotEmpty();
    assertThat(output.getAll().lines().filter(line -> line.contains(SECRET))).isEmpty();
  }

  /** Postgres quotes the whole row in the detail of a failed check; pgjdbc must not put it into the exception. */
  @Test
  void aDatabaseErrorDoesNotQuoteTheRow() {
    ConfirmedBooking tooManySeats = new ConfirmedBooking(new Ticket(UUID.randomUUID(), UUID.randomUUID(), List.of("1", "2", "3", "4", "5", "6", "7", "8", "9")),
        "alice", Optional.of(new EmailAddress(ADDRESS)));
    Throwable failure = catchThrowable(() -> repo.insert(tooManySeats));
    assertThat(failure).isNotNull();
    List<String> chain = Stream.iterate(failure, t -> t != null, Throwable::getCause).map(Throwable::toString).toList();
    assertThat(chain).as("the failure is the check on the seats").anyMatch(text -> text.contains("check constraint"));
    assertThat(chain).noneMatch(text -> text.contains(SECRET));
  }
}
