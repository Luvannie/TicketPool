package dev.ticketpool.notification.app;

import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.web.util.HtmlUtils;

public record TicketMail(UUID bookingId, EmailAddress to, String subject, String text, String html) {

  public static TicketMail of(Ticket ticket, EmailAddress to) {
    String items = ticket.seats().stream().map(seat -> "<li>" + HtmlUtils.htmlEscape(seat) + "</li>").collect(Collectors.joining());
    return new TicketMail(ticket.bookingId(), to, "Vé TicketPool " + ticket.code(),
        """
        Đơn đặt chỗ của bạn đã được xác nhận.

        Mã vé: %s
        Ghế: %s
        """.formatted(ticket.code(), String.join(", ", ticket.seats())),
        """
        <!doctype html>
        <html lang="vi"><body>
        <p>Đơn đặt chỗ của bạn đã được xác nhận.</p>
        <p>Mã vé: <strong>%s</strong></p>
        <p>Ghế:</p><ul>%s</ul>
        </body></html>
        """.formatted(ticket.code(), items));
  }
}
