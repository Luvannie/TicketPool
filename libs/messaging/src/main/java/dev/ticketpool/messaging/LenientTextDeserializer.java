package dev.ticketpool.messaging;

import tools.jackson.core.JsonParser;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.deser.std.StdDeserializer;

/**
 * Trường chỉ để đối chiếu log (traceId của envelope, reason của RefundPayment) nhận mọi giá trị JSON và không bao giờ
 * làm hỏng cả thông điệp: chuỗi giữ nguyên, số và boolean thành chữ như cách Jackson ép kiểu, object và mảng thành
 * chuỗi JSON gọn cắt còn MAX_CONTAINER_CHARS, null thành null. Một trường chẩn đoán sai kiểu từng làm lệnh bồi hoàn
 * không bao giờ chạy (ADR 0008 Errata 5 nói reason không bao giờ bị từ chối).
 */
public final class LenientTextDeserializer extends StdDeserializer<String> {

  public static final int MAX_CONTAINER_CHARS = 100;

  public LenientTextDeserializer() {
    super(String.class);
  }

  @Override
  public String deserialize(JsonParser parser, DeserializationContext context) {
    JsonNode node = context.readTree(parser);
    if (node.isContainer()) {
      return Text.truncate(node.toString(), MAX_CONTAINER_CHARS);
    }
    return node.isNull() || node.isMissingNode() ? null : node.asString();
  }
}
