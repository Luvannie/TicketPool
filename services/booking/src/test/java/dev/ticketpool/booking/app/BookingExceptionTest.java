package dev.ticketpool.booking.app;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class BookingExceptionTest {

  /** Lý do từ chối là enum: thông báo chỉ có thể là một văn bản cố định, không bao giờ một giá trị của client. */
  @Test
  void everyRejectionReasonIsAShortFixedText() {
    for (BookingException.Reason reason : BookingException.Reason.values()) {
      assertThat(reason.text()).as(reason.name()).isNotBlank().hasSizeLessThanOrEqualTo(200);
    }
  }

  @Test
  void aRejectionCarriesNoStackTraceAndTheTextOfItsReasonOnly() {
    var e = new BookingException.InvalidRequest(BookingException.Reason.SEAT_VALUE);

    assertThat(e.getMessage()).isEqualTo(BookingException.Reason.SEAT_VALUE.text());
    assertThat(e.getStackTrace()).isEmpty();
    assertThat(e.code()).isEqualTo("INVALID_BOOKING_REQUEST");
  }
}
