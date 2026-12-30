package dev.ticketpool.notification.app;

import dev.ticketpool.notification.persistence.NotificationRepository;
import dev.ticketpool.notification.persistence.NotificationRepository.OwnedTicket;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class TicketService {

  private final NotificationRepository repo;

  public TicketService(NotificationRepository repo) {
    this.repo = repo;
  }

  /** The state of the mail plays no part. Someone else's ticket is the same answer as none. */
  public Ticket find(UUID bookingId, String caller, boolean admin) {
    return repo.findTicket(bookingId).filter(owned -> admin || owned.owner().equals(caller)).map(OwnedTicket::ticket)
        .orElseThrow(TicketNotFoundException::new);
  }
}
