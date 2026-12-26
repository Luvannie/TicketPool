package dev.ticketpool.booking.app;

import dev.ticketpool.booking.app.BookingException.KeyReused;
import dev.ticketpool.booking.app.BookingException.NotCancellable;
import dev.ticketpool.booking.app.BookingException.NotFound;
import dev.ticketpool.booking.persistence.BookingRepository;
import dev.ticketpool.booking.persistence.BookingRepository.InsertResult;
import dev.ticketpool.booking.persistence.BookingRepository.NewBooking;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Mọi quyết định của REST nằm ở đây; controller chỉ dịch dạng dây. Tạo: kiểm giới hạn (E9), băm (E10), insert, rồi hoặc chạy bước tạo của
 * saga (dòng mới) hoặc so hash (dòng cũ). Đọc và hủy: không phải chủ và không phải admin là NotFound, cùng một lỗi với "không có dòng"
 * (ADR 0008 mục 3.4, E12: quyết ở service, không ở bảo mật, nên olivia nhận 404 chứ không 403).
 */
@Component
public class BookingService {

  private final BookingRepository repo;
  private final SagaRunner runner;
  private final BookingProperties props;
  private final RequestLimits limits;

  public BookingService(BookingRepository repo, SagaRunner runner, BookingProperties props) {
    this.repo = repo;
    this.runner = runner;
    this.props = props;
    this.limits = new RequestLimits(props.maxSeats());
  }

  /** Booking mới (đã ghi HoldSeats) hoặc booking cũ của cùng khóa và cùng thân; cùng khóa khác thân ném KeyReused. */
  @Transactional
  public Booking create(CreateBooking c) {
    limits.check(c);
    String hash = RequestHash.of(c.eventId(), c.seats(), c.paymentToken());
    NewBooking row = new NewBooking(UUID.randomUUID(), c.owner(), c.idempotencyKey(), hash, c.eventId(), c.seats(), c.paymentToken(),
        props.unitPriceMinor() * c.seats().size(), props.currency(), c.contactEmail(), UUID.randomUUID().toString().replace("-", ""));
    return switch (repo.insert(row)) {
      case InsertResult.Created created -> {
        runner.start(created.locked());
        yield created.locked().booking();
      }
      case InsertResult.Existing existing -> {
        if (!existing.requestHash().equals(hash)) {
          throw new KeyReused();
        }
        yield existing.booking();
      }
    };
  }

  public Booking get(String caller, boolean admin, UUID id) {
    return repo.find(id).filter(b -> mayAccess(b, caller, admin)).orElseThrow(NotFound::new);
  }

  /**
   * E13: PENDING và PAYMENT_PENDING đổi trạng thái; CANCELLED và REFUNDING(CANCELLED) trả nguyên dòng, không gửi gì; mọi trạng thái khác
   * là NotCancellable. Quyền kiểm TRƯỚC khi khóa: người không phải chủ không được giữ khóa dòng của người khác dù chỉ để nhận 404.
   */
  @Transactional
  public Booking cancel(String caller, boolean admin, UUID id) {
    repo.find(id).filter(b -> mayAccess(b, caller, admin)).orElseThrow(NotFound::new);
    LockedBooking locked = repo.lock(id).orElseThrow(NotFound::new);
    Booking before = locked.booking();
    Optional<Booking> after = runner.run(locked, new SagaInput.Cancel());
    if (after.isPresent()) {
      return after.get();
    }
    if (isBeingCancelled(before)) {
      return before;
    }
    throw new NotCancellable();
  }

  private static boolean mayAccess(Booking b, String caller, boolean admin) {
    return admin || b.owner().equals(caller);
  }

  private static boolean isBeingCancelled(Booking b) {
    return b.state() == BookingState.CANCELLED || (b.state() == BookingState.REFUNDING && b.outcome() == Outcome.CANCELLED);
  }
}
