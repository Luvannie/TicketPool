package dev.ticketpool.booking.app;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * Yêu cầu tạo booking sau khi đã tách khỏi dạng dây. owner và contactEmail là của token đã xác thực (jwt.sub và claim email, E11), không
 * bao giờ của thân yêu cầu. Danh sách ghế giữ thứ tự của yêu cầu (E17) và có thể chứa null: RequestLimits từ chối chúng thay cho một NPE.
 */
public record CreateBooking(
    String owner,
    String contactEmail,
    String idempotencyKey,
    UUID eventId,
    List<String> seats,
    String paymentToken) {

  public CreateBooking {
    seats = seats == null ? List.of() : Collections.unmodifiableList(new ArrayList<>(seats));
  }
}
