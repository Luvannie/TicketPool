package dev.ticketpool.booking;

import static org.assertj.core.api.Assertions.assertThat;

import au.com.dius.pact.provider.junit5.HttpTestTarget;
import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junit5.PactVerificationInvocationContextProvider;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.State;
import au.com.dius.pact.provider.junitsupport.loader.PactFolder;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * Hợp đồng REST mà web đọc (pacts/ticketpool-web-booking-rest.json): yêu cầu của pact được phát lại qua Tomcat THẬT và chuỗi bảo mật THẬT,
 * token "alice" là bí danh của BookingRestTest.Tokens (không phải JWT). Provider tên "booking-rest", không phải "booking": pact-jvm không bỏ qua
 * tương tác HTTP trong BookingCommandPactVerificationTest (cùng tên provider, MessageTestTarget), nên hai bài kiểm không dùng chung một tên.
 * Mỗi @State đặt hàng bằng SQL rồi đổi id sang id cố định của pact; trạng thái của khóa idempotency gửi một yêu cầu thật trước.
 */
@Provider("booking-rest")
@PactFolder("../../pacts")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "booking.deadline.enabled=false")
@Import(BookingRestTest.Tokens.class)
class BookingWebPactVerificationTest extends BookingIntegrationTest {

  private static final String EVENT_ID = "e0000000-0000-4000-8000-000000000001";
  private static final String BOOKING_ID = "a04a11f9-a58f-4f5c-9976-56403dcdfc7e";
  private static final String SLOW_BOOKING_ID = "ee6949e5-f366-4576-b8f3-4f877af5692b";
  private static final String FAILED_BOOKING_ID = "3aedf436-4ba3-4074-8d61-a16c84f96c77";
  private static final String MISSING_ID = "00000000-0000-4000-8000-000000000000";
  private static final String IDEMPOTENCY_KEY = "5b0f4d1e-0f6f-4a53-8a2c-7f3a2b9c1d10";

  @Value("${local.server.port}") int port;

  @BeforeEach
  void target(PactVerificationContext context) {
    context.setTarget(new HttpTestTarget("localhost", port));
  }

  @TestTemplate
  @ExtendWith(PactVerificationInvocationContextProvider.class)
  void verify(PactVerificationContext context) {
    context.verifyInteraction();
  }

  @State("booking " + SLOW_BOOKING_ID + " is PAYMENT_PENDING")
  void paymentPending() {
    seedWithId(SLOW_BOOKING_ID, new Seed().state("PAYMENT_PENDING").hold(BookingRestTest.LATER).deadline(BookingRestTest.SOON));
  }

  @State("booking " + BOOKING_ID + " is CONFIRMED")
  void confirmed() {
    seedWithId(BOOKING_ID, new Seed().state("CONFIRMED").hold(BookingRestTest.LATER));
  }

  @State("booking " + FAILED_BOOKING_ID + " is FAILED with SEAT_ALREADY_HELD")
  void failedWithSeatAlreadyHeld() {
    seedWithId(FAILED_BOOKING_ID, new Seed().state("FAILED").failureCode("SEAT_ALREADY_HELD"));
  }

  @State("booking " + MISSING_ID + " does not exist")
  void missing() {
    assertThat(jdbc.queryForObject("select count(*) from booking", Integer.class)).isZero();
  }

  @State("Idempotency-Key " + IDEMPOTENCY_KEY + " was used to book seat C:4:13")
  void keyUsedForOtherSeats() throws Exception {
    String body = "{\"eventId\":\"" + EVENT_ID + "\",\"seats\":[\"C:4:13\"],\"paymentToken\":\"test_ok\"}";
    HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/bookings"))
        .header("Authorization", "Bearer alice")
        .header("Idempotency-Key", IDEMPOTENCY_KEY)
        .header("Content-Type", "application/json")
        .header("Accept", "application/json")
        .POST(BodyPublishers.ofString(body))
        .build();
    try (HttpClient client = HttpClient.newHttpClient()) {
      HttpResponse<String> reply = client.send(request, BodyHandlers.ofString());
      assertThat(reply.statusCode()).as(reply.body()).isEqualTo(202);
    }
  }

  private void seedWithId(String id, Seed seed) {
    UUID generated = seed(seed);
    jdbc.update("update booking set id = ? where id = ?", UUID.fromString(id), generated);
  }
}
