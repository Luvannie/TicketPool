package dev.ticketpool.payment.app;

import java.util.Objects;
import java.util.UUID;

/** Đầu vào chưa kiểm của ChargePayment. traceId bị chặn ngay tại đây để mọi đường đi (cột DB, trả lời) đều an toàn. */
public record ChargeRequest(UUID bookingId, Long amountMinor, String currency, String paymentToken, String traceId) {

  public ChargeRequest {
    Objects.requireNonNull(bookingId, "bookingId");
    traceId = Bounded.text(traceId, Bounded.TRACE_ID_MAX);
  }
}
