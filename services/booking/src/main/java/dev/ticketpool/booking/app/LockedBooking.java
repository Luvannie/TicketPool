package dev.ticketpool.booking.app;

import java.util.UUID;

/**
 * Bằng chứng rằng người cầm nó đang giữ khóa của dòng booking trong transaction hiện tại: chỉ BookingRepository.lock và
 * BookingRepository.insert tạo ra nó (ArchUnit ép, vì interface không thể là sealed khi lớp cài đặt nằm ở package khác).
 * Hai phương thức trừu tượng để một lambda không giả được nó. Chỉ là biến cục bộ hoặc tham số, không bao giờ là trường.
 * Giới hạn đã biết: không gì chặn một LockedBooking của transaction cũ bị truyền sang transaction mới.
 */
public interface LockedBooking {

  UUID id();

  /** Ảnh chụp dòng đọc sau khi khóa; không phản ánh các bước sau đó trong cùng transaction. */
  Booking booking();
}
