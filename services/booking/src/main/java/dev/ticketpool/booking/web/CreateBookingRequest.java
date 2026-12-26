package dev.ticketpool.booking.web;

import dev.ticketpool.booking.app.BookingException.InvalidRequest;
import dev.ticketpool.booking.app.BookingException.Reason;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;
import tools.jackson.databind.JsonNode;

/**
 * Dạng dây của POST /api/bookings, đọc TỪ CÂY JSON chứ không bằng ràng buộc kiểu mặc định của Jackson: ràng buộc mặc định ép số và boolean
 * thành chuỗi (ghế [1, true] thành "1", "true"), nhận UUID ở dạng không chuẩn và biến phần tử null thành NPE. Ở đây eventId là chuỗi UUID
 * chuẩn 36 ký tự, seats là mảng chỉ gồm chuỗi, paymentToken vắng, null hoặc chuỗi; trường lạ (kể cả owner, email) bị bỏ qua.
 * Giới hạn độ dài và ký tự là việc của RequestLimits trong service, không ở đây.
 */
record CreateBookingRequest(UUID eventId, List<String> seats, String paymentToken) {

  private static final Pattern CANONICAL_UUID =
      Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

  static CreateBookingRequest parse(JsonNode body) {
    if (body == null || !body.isObject()) {
      throw new InvalidRequest(Reason.BODY_NOT_OBJECT);
    }
    return new CreateBookingRequest(eventId(body.get("eventId")), seats(body.get("seats")), paymentToken(body.get("paymentToken")));
  }

  private static UUID eventId(JsonNode node) {
    if (node == null || !node.isString() || !CANONICAL_UUID.matcher(node.stringValue()).matches()) {
      throw new InvalidRequest(Reason.EVENT_ID);
    }
    return UUID.fromString(node.stringValue());
  }

  private static List<String> seats(JsonNode node) {
    if (node == null || !node.isArray()) {
      throw new InvalidRequest(Reason.SEATS_SHAPE);
    }
    List<String> seats = new ArrayList<>();
    for (JsonNode element : node) {
      if (!element.isString()) {
        throw new InvalidRequest(Reason.SEATS_SHAPE);
      }
      seats.add(element.stringValue());
    }
    return seats;
  }

  private static String paymentToken(JsonNode node) {
    if (node == null || node.isNull()) {
      return null;
    }
    if (!node.isString()) {
      throw new InvalidRequest(Reason.TOKEN_SHAPE);
    }
    return node.stringValue();
  }
}
