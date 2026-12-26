package dev.ticketpool.payment.app;

import java.util.UUID;

/** Một dòng bảng payment. amountMinor và currency null ở "bia mộ" (Refund đến trước Charge). */
public record Payment(UUID bookingId, PaymentStatus status, Long amountMinor, String currency, String paymentToken,
    String paymentRef, String failureCode, String traceId) {}
