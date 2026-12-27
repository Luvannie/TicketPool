# Giai đoạn 4c: giao diện giữ ghế và thanh toán

Mục tiêu: khách đã đăng nhập chọn tối đa 8 ghế, tạo booking (`POST /api/bookings`), xem nó đi qua giữ ghế, thanh toán và xác nhận, hủy được, và luôn thấy một trạng thái cuối rõ ràng (CONFIRMED, FAILED, EXPIRED hoặc CANCELLED); tải lại trang thì vẫn thấy đúng booking đó. Chỉ phần web đổi, cộng một thay đổi Java cộng thêm: view của booking có trường `paymentDeadline`. Không có endpoint mới và không có dependency npm mới. Quyết định D1 đến D18 và số đo: docs/adr/0011-phase4c-deviations.md; kế hoạch: docs/superpowers/plans/2026-12-27-phase4c-ui.md. Hai quyết định của kế hoạch đã bị thay ở Task 7b: bộ đếm không còn đếm tới `holdExpiresAt` (D4, D7) mà tới `paymentDeadline`; trang này mô tả bản hiện hành.

Các sơ đồ vẽ tay từ mã đã đọc. Chúng **chưa được render thử ở đây** (không có mermaid-cli, ổ C đầy 99% nên không cài gì); nhãn đặt trong dấu nháy như các trang trước.

## Vị trí trong hệ thống

Ba route nằm trong `Protected` (chưa đăng nhập thì chỉ thấy lời nhắc đăng nhập và không có request nào đi ra). Web gọi cùng một origin: Vite proxy `/api` tới gateway :8080, vì gateway không có CORS (kế hoạch 4c, F3). Compose không có service web, nên giao diện chỉ chạy bằng `npm run dev` (cổng 5173, đúng redirect URI của client Keycloak `ticketpool-web`).

| Đường dẫn | Trang | Việc |
|---|---|---|
| `/` | EventListPage | danh sách sự kiện (đã có từ giai đoạn 2) |
| `/events/:id` | EventDetailPage | sơ đồ ghế (đã có) cộng chọn ghế, chọn chế độ thanh toán thử nghiệm, nút "Giữ ghế" |
| `/bookings/:id` | BookingPage | một booking: poll, trạng thái, đếm ngược, hủy; tải lại hoặc dán đường dẫn vẫn mở đúng booking |

## Luồng đường vui: chọn ghế tới "Đặt chỗ thành công"

```mermaid
sequenceDiagram
  participant U as "Người dùng"
  participant W as "Web React :5173"
  participant B as "booking, qua Gateway :8080"
  U->>W: "chọn ghế, chọn Thanh toán thành công, bấm Giữ ghế"
  W->>W: "idempotencyStore.keyFor(bản nháp): một UUID cho mỗi bản nháp, giữ trong sessionStorage"
  W->>B: "POST /api/bookings, Idempotency-Key, eventId, seats, paymentToken"
  B-->>W: "202 + view PENDING"
  W->>W: "điều hướng tới /bookings/{id}"
  loop "useBookingFeed: 1 giây, 3 giây khi booking quá 60 giây tuổi, 10 giây khi quá 10 phút"
    W->>B: "GET /api/bookings/{id}"
    B-->>W: "view + header Date"
  end
  Note over W,B: "PENDING, PAYMENT_PENDING, CONFIRMING: UI có thể không thấy một trạng thái nếu nó trôi qua giữa hai lần poll"
  B-->>W: "view CONFIRMED"
  W->>W: "dừng poll, quên khóa idempotency của bản nháp, hiện Đặt chỗ thành công"
  U->>W: "bấm Về danh sách sự kiện, mở lại sự kiện"
  W->>U: "ghế hiện sold trong snapshot"
```

Ba điều cần biết khi đọc sơ đồ:

- `202` chỉ nói "đã nhận". Việc giữ ghế, thanh toán và xác nhận chạy bất đồng bộ qua Kafka trong booking; UI chỉ đọc kết quả bằng GET.
- Với `test_ok`, CONFIRMED đến sau khoảng 1.2 giây và PAYMENT_PENDING, CONFIRMING có thể trôi qua giữa hai lần poll (đo bằng GET mỗi khoảng 150 ms ở kế hoạch, F7). Vì thế màn hình không bao giờ giả định đã thấy mọi trạng thái.
- Id của booking lấy từ thân 202, không từ `Location` (D1).

## Luồng thẻ bị từ chối

```mermaid
sequenceDiagram
  participant U as "Người dùng"
  participant W as "Web React"
  participant B as "booking, qua Gateway"
  U->>W: "chọn Thẻ bị từ chối rồi bấm Giữ ghế"
  W->>B: "POST /api/bookings với paymentToken test_declined"
  B-->>W: "202 + view PENDING, thẻ bị từ chối không phải lỗi HTTP"
  W->>B: "GET /api/bookings/{id}, lặp lại"
  B-->>W: "PENDING, có thể thấy PAYMENT_PENDING"
  B-->>W: "FAILED, failureCode CARD_DECLINED"
  W->>W: "dừng poll, quên khóa, role=alert: Thẻ bị từ chối. Ghế của bạn đã được nhả. Bạn có thể thử lại."
  U->>W: "bấm Chọn ghế khác"
  W->>U: "về /events/{id}, ghế đã nhả hiện available trong snapshot"
```

Khi booking tới một trạng thái cuối, trang quên khóa của bản nháp đã tạo ra nó (`forgetBooking`), nên chọn lại đúng các ghế đó gửi một khóa mới: dùng lại khóa cũ thì server phát lại booking đã chết. Nếu 202 trả về một thân đã FAILED, EXPIRED hoặc CANCELLED (phát lại), hook xoay khóa và gửi lại đúng một lần (D2), chỉ ở lần gửi đầu: khi gửi lại một yêu cầu đóng băng mà gặp booking đã chết, trang mở booking đó thay vì xoay khóa. Tranh ghế cũng đi đường này: nếu ghế bị người khác giữ giữa lúc chọn và lúc bấm, POST vẫn trả 202 và booking thành FAILED với `SEAT_ALREADY_HELD` sau khoảng 0.3 giây (đo trên dây ở kế hoạch, F9; chưa thấy trên trình duyệt).

## Hủy

```mermaid
sequenceDiagram
  participant U as "Người dùng"
  participant W as "Web React"
  participant B as "booking, qua Gateway"
  U->>W: "bấm Hủy đặt chỗ"
  W->>U: "hỏi: Hủy đặt chỗ này? Ghế của bạn sẽ được nhả. Focus ở Giữ đặt chỗ"
  U->>W: "bấm Có, hủy đặt chỗ"
  W->>B: "POST /api/bookings/{id}/cancel"
  B-->>W: "200, REFUNDING với outcome CANCELLED"
  W->>B: "feed.refresh(), rồi poll tiếp"
  B-->>W: "CANCELLED"
  W->>U: "Đã hủy đặt chỗ, ghế nhả"
```

Nút "Hủy đặt chỗ" chỉ có ở PENDING và PAYMENT_PENDING; ở CONFIRMING và CONFIRMED server trả 409 `BOOKING_NOT_CANCELLABLE` (kế hoạch 4c, F8). Hộp xác nhận nằm ngay trong trang (không `window.confirm`, không `<dialog>`), nút mặc định là "Giữ đặt chỗ" (D13).

## Trạng thái của booking → màn hình

Màn hình là một hàm thuần của view: `presentBooking(view, serverNowMs)` trong web/src/booking/presentBooking.ts. Chuỗi nằm hết trong web/src/booking/text.ts (D14). `state` và `outcome` là hai trường riêng của view: REFUNDING mang `outcome` cho biết nó đang hoàn tiền vì lý do nào.

| `state` (`outcome`) | Tiêu đề (h1) | Chi tiết | Vùng đọc | Hủy được | Liên kết tiếp |
|---|---|---|---|---|---|
| (đang tải) | Đang tải đơn đặt chỗ… | | status | không | |
| PENDING | Đang giữ ghế cho bạn | Chúng tôi đang giữ N ghế cho bạn. | status | có | |
| PAYMENT_PENDING | Đang chờ thanh toán | Ghế của bạn đã được giữ. Khoản thanh toán đang được xử lý (chế độ thử nghiệm). Kèm đếm ngược tới `paymentDeadline` | status | có | |
| CONFIRMING | Đang xác nhận đặt chỗ | Đã nhận được thanh toán. Chúng tôi đang hoàn tất việc giữ ghế cho bạn. | status | không | |
| REFUNDING (CANCELLED) | Đang hủy đặt chỗ | Chúng tôi đang nhả ghế và hoàn lại khoản thanh toán (nếu có). | status | không | |
| REFUNDING (EXPIRED) | Đang hoàn tiền | Thời gian giữ ghế đã hết trước khi đặt chỗ được xác nhận. Chúng tôi đang hoàn lại mọi khoản thanh toán (nếu có). | status | không | |
| REFUNDING (FAILED, hoặc outcome rỗng) | Đang hoàn tiền | câu theo `failureCode` (bảng dưới) cộng "Chúng tôi đang hoàn lại mọi khoản thanh toán (nếu có)."; riêng PAYMENT_TIMEOUT dùng câu riêng ở dưới bảng | status | không | |
| CONFIRMED | Đặt chỗ thành công | Ghế {ghế}. Tổng cộng {tiền}. Mã tham chiếu {id}. | status | không | Về danh sách sự kiện (`/`) |
| FAILED | Đặt chỗ không thành công | câu theo `failureCode` | alert | không | Chọn ghế khác (`/events/:id`) |
| EXPIRED | Hết thời gian giữ ghế | Thời gian giữ ghế đã hết trước khi đặt chỗ được xác nhận. Mọi khoản thanh toán đã được hoàn lại. | alert | không | Chọn lại ghế |
| CANCELLED | Đã hủy đặt chỗ | Ghế của bạn đã được nhả. | status | không | Quay lại sự kiện |
| HTTP 404 khi đọc | Không tìm thấy đơn đặt chỗ | alert: Không tìm thấy đơn đặt chỗ này. | alert | không | Về danh sách sự kiện |
| HTTP 400, 403, 406, 413 hoặc 4xx khác khi đọc (không kể 401, 404, 408, 429) | Không mở được đơn đặt chỗ | Yêu cầu xem đơn đặt chỗ này không được chấp nhận. Hãy kiểm tra lại đường dẫn hoặc thử lại. | alert | không | nút "Thử lại" (hỏi một lần, poll tiếp nếu booking tải được), Về danh sách sự kiện |
| HTTP 401 | Phiên đăng nhập đã hết hạn | Hãy đăng nhập lại để xem đơn đặt chỗ này. | status | không | |

- CONFIRMING và REFUNDING còn thêm câu "Việc này đang mất nhiều thời gian hơn bình thường. Hãy giữ trang này mở hoặc quay lại sau với mã tham chiếu {id}." khi đã quá 3 phút kể từ `createdAt` (đồng hồ server; `updatedAt` không dùng được vì mỗi lần gửi lại cũng đặt lại nó, kế hoạch 4c F17).
- `paymentDeadline` chỉ khác null ở PAYMENT_PENDING (BookingViewTest ghim). Ở CONFIRMING và REFUNDING `deadline_at` là hạn trả lời hoặc giờ gửi lại, không phải hạn của người dùng, nên view giấu nó.
- 401 chỉ hiện ở màn này giữa lúc nhận 401 và lúc `useSessionGuard` đăng xuất xong; sau đó `Protected` thay trang bằng lời nhắc đăng nhập (suy ra từ mã, ADR 0011 Task 5 lệch 10).

Câu theo `failureCode` (mã lạ hoặc rỗng có câu dự phòng "Không thể hoàn tất đặt chỗ. Mã lỗi: {mã}." hoặc "Không thể hoàn tất đặt chỗ."):

| Mã | Câu hiện ra |
|---|---|
| SEAT_ALREADY_HELD | Một số ghế vừa bị người khác giữ mất. Vui lòng chọn ghế khác. |
| SEAT_NOT_FOUND | Một trong các ghế không tồn tại ở sự kiện này. |
| EVENT_NOT_OPEN | Sự kiện này chưa mở bán. |
| CATALOG_UNAVAILABLE | Dịch vụ sự kiện đang không khả dụng. Vui lòng thử lại sau ít phút. |
| CARD_DECLINED | Thẻ bị từ chối. Ghế của bạn đã được nhả. Bạn có thể thử lại. |
| PAYMENT_VOIDED | Khoản thanh toán đã bị hủy. Ghế của bạn đã được nhả. |
| PAYMENT_TIMEOUT | Thanh toán không hoàn tất kịp thời. Ghế của bạn đã được nhả và mọi khoản thanh toán đã được hoàn lại. |
| HOLD_TIMEOUT | Không giữ được ghế kịp thời. Vui lòng thử lại. |

Các câu này là của màn FAILED, nơi việc hoàn tiền đã xong. Ở REFUNDING (hoàn tiền chưa xong) mọi câu đều nói "đang": câu theo `failureCode` được thêm "Chúng tôi đang hoàn lại mọi khoản thanh toán (nếu có).", còn PAYMENT_TIMEOUT là "Thanh toán không hoàn tất kịp thời. Chúng tôi đang nhả ghế của bạn và hoàn lại mọi khoản thanh toán (nếu có)." Ở đường PAYMENT_TIMEOUT saga phát lệnh nhả ghế cùng lệnh hoàn tiền (`Saga.startRefund`) và chỉ chờ kết quả hoàn tiền, nên câu không khẳng định ghế đã nhả.

Lỗi HTTP khi tạo, đọc và hủy đi qua `toBookingProblem(error, operation)` (web/src/booking/bookingErrors.ts), theo mã trạng thái:

| Nguyên nhân | Khóa idempotency | Hiện ở đâu |
|---|---|---|
| Tạo: lỗi mạng, 5xx, 408 | giữ; yêu cầu bị đóng băng | alert "Chưa xác nhận được…" và nút "Gửi lại đúng yêu cầu vừa rồi" là nút duy nhất của bảng; ghế và chế độ thanh toán đã gửi hiện lại và bị khóa; còn nguyên sau khi tải lại trang |
| Tạo, lần gửi đầu: 400, 415, 422, 429, 4xx khác, 403, 404, 409 | bỏ khóa | alert, không có nút gửi lại; chọn lại được |
| Tạo, lần gửi đầu: 401 | bỏ khóa | `useSessionGuard` đăng xuất, đăng nhập lại (đọc mã: quay về cùng đường dẫn; chưa chạy); không để lại yêu cầu nghi ngờ |
| Gửi lại yêu cầu đóng băng: 401, 403, 429 | giữ | câu trả lời không nói gì về POST trước, yêu cầu vẫn đóng băng |
| Gửi lại yêu cầu đóng băng: 400, 415, 422 | bỏ khóa | yêu cầu bị từ chối thật: hết đóng băng, chọn lại được |
| Đọc: 404 | không áp dụng | màn "Không tìm thấy đơn đặt chỗ"; poll dừng |
| Đọc: 400, 403, 406, 413, 4xx khác (không kể 401, 404, 408, 429) | không áp dụng | màn "Không mở được đơn đặt chỗ" và nút "Thử lại"; poll dừng |
| Đọc: lỗi mạng, 5xx, 408, 429 | không áp dụng | alert "Hệ thống vẫn đang thử lại" trong trang, trang vẫn hiện trạng thái thật; poll tiếp, giãn 1, 2, 4, 8 rồi 10 giây giữa các lần, một lần thành công đặt lại về chu kỳ thường |
| Đọc: 401 | không áp dụng | `useSessionGuard` đăng xuất |
| Hủy: 409 | không áp dụng | alert "Đơn đặt chỗ này không thể hủy nữa." và làm mới feed |
| Hủy: lỗi mạng, 5xx | không áp dụng | alert "Chưa xác nhận được việc hủy…", trang vẫn hiện trạng thái thật |

## Bản đồ component và hook

```mermaid
flowchart TB
  App["App.tsx: Protected, route /events/:id và /bookings/:id"] --> EDP["pages/EventDetailPage"]
  App --> BP["pages/BookingPage"]
  EDP --> SM["components/SeatMap: nút ghế, aria-pressed"]
  EDP --> SEL["booking/seatSelection: selectionReducer, tối đa 8 ghế"]
  EDP --> PAN["booking/BookingPanel: chế độ thanh toán, nút Giữ ghế"]
  PAN --> SUM["booking/SelectionSummary: một vùng role=status"]
  EDP --> UCB["booking/useCreateBooking: đóng băng thân, một lần gửi một lúc"]
  UCB --> IK["booking/idempotencyKeys: khóa theo bản nháp, sessionStorage"]
  UCB --> ERR["booking/bookingErrors: toBookingProblem"]
  UCB --> API["api/booking.ts: create, get, cancel"]
  BP --> UBF["booking/useBookingFeed: nơi duy nhất biết cập nhật đến bằng cách nào"]
  UBF --> UP["hooks/usePolling: stopWhen, refresh"]
  UBF --> PI["booking/pollInterval"]
  UBF --> CD["booking/countdown: estimateSkewMs, secondsLeft"]
  UBF --> API
  BP --> PB["booking/presentBooking: view thành màn hình, hàm thuần"]
  PB --> TX["booking/text.ts: mọi chuỗi tiếng Việt"]
  BP --> BS["booking/BookingStatus: h1, vùng status, vùng alert"]
  BP --> PC["booking/PaymentCountdown"]
  BP --> CC["booking/CancelControl: hỏi trong trang"]
  BP --> UCN["booking/useCancelBooking"]
  UCN --> API
  API --> CL["api/client.ts: apiRequest trả Timed, ném ApiError"]
  UBF -. "401" .-> SG["hooks/useSessionGuard"]
  UCB -. "401" .-> SG
  UCN -. "401" .-> SG
```

| Muốn hiểu | Mở |
|---|---|
| Chọn ghế: reducer thuần, giới hạn 8, loại ghế không còn trống | web/src/booking/seatSelection.ts, web/src/components/SeatMap.tsx, web/src/pages/EventDetailPage.tsx |
| Tạo booking: yêu cầu chưa biết kết quả bị đóng băng, một POST một lúc, khóa theo bản nháp | web/src/booking/useCreateBooking.ts, idempotencyKeys.ts, BookingPanel.tsx |
| Đọc booking: poll, dừng ở trạng thái cuối hoặc lỗi 4xx cố định, giãn khi lỗi, độ lệch đồng hồ | web/src/booking/useBookingFeed.ts, web/src/hooks/usePolling.ts, pollInterval.ts, bookingErrors.ts, countdown.ts |
| Hủy | web/src/booking/useCancelBooking.ts, CancelControl.tsx |
| Trạng thái thành chữ | web/src/booking/presentBooking.ts, text.ts |
| Trang và panel | web/src/pages/BookingPage.tsx, web/src/booking/BookingPanel.tsx, BookingStatus.tsx, PaymentCountdown.tsx, SelectionSummary.tsx |
| Client HTTP | web/src/api/booking.ts, client.ts, types.ts |

## Các quyết định đáng biết

- **Khóa idempotency theo bản nháp; yêu cầu chưa biết kết quả thì đóng băng (D2, ADR 0011 mục "Sửa sau phản biện 4c").** Một UUID cho mỗi tổ hợp (sự kiện, ghế đã sắp xếp, chế độ thanh toán), giữ trong `sessionStorage` (`tp.idem.v1`) dưới dạng `{key, bookingId?}`. Bất biến của kho: một bản ghi chưa có `bookingId` là một yêu cầu chưa biết kết quả. Lỗi mạng, 5xx và 408 giữ khóa và để yêu cầu ở trạng thái đó; từ lúc ấy `useCreateBooking` chỉ gửi lại chính yêu cầu đó (thân và khóa), `BookingPanel` hiện đúng ghế và chế độ thanh toán đã gửi, khóa chúng và chỉ còn một nút "Gửi lại đúng yêu cầu vừa rồi", kể cả sau khi tải lại trang: không còn đường nào tạo yêu cầu thứ hai khi yêu cầu đầu chưa có kết quả. Câu trả lời cho thấy server chưa xử lý (400, 401, 403, 404, 409, 415, 422, 429 ở lần gửi đầu) bỏ khóa; gửi lại mà gặp 401, 403 hoặc 429 không nói gì về POST trước nên vẫn giữ. Nếu 202 về muộn sau khi người dùng đã rời trang, booking được gắn vào khóa (`attach`) và trang sự kiện, khi người dùng quay lại, hiện liên kết "Xem đơn đặt chỗ" cho tới khi trang booking thấy nó kết thúc (`forgetBooking`). Một cờ `inFlight` đồng bộ chặn lần gọi thứ hai trong cùng một tick (D12).
- **Poll sau một hook duy nhất (D3).** `useBookingFeed` trả `{booking, error, skewMs, refresh}`; thay bằng đẩy ở giai đoạn 5 chỉ đổi thân hook. Chu kỳ 1 giây, 3 giây khi booking quá 60 giây tuổi, 10 giây khi quá 10 phút; tuổi tính theo đồng hồ server tại lúc đặt lịch lần poll kế tiếp, không phải lúc có câu trả lời thành công cuối. Dừng ở trạng thái cuối hoặc lỗi 4xx mà thử lại không đổi được (mọi 4xx trừ 408 và 429, gồm 401 và 404). Lỗi mạng, 5xx, 408 và 429 giãn lần poll sau 1, 2, 4, 8 rồi 10 giây, và một câu trả lời thành công đặt lại về chu kỳ thường (`pollDelayMs`).
- **Đếm ngược chỉ để hiển thị (D4 sau Task 7b).** Nhãn "Thời gian còn lại để hoàn tất thanh toán: m:ss", đếm tới `paymentDeadline` (cột `deadline_at` của PAYMENT_PENDING; ở một lần đo, khóa JSON và cột DB trùng từng ký tự, ADR 0011 Task 7b). Độ lệch đồng hồ ước lượng từ header `Date` (độ phân giải 1 giây). Ở 0 hiện "0:00" cùng câu "Đã hết thời gian thanh toán. Đang chờ máy chủ xác nhận kết quả." và vẫn poll; UI không tự chuyển booking sang trạng thái nào. Bộ đếm nằm ngoài vùng live để trình đọc màn hình không đọc mỗi giây.
- **Chọn ghế bằng nút thật (D5).** Ghế là `<button aria-pressed>`; ghế held, sold, unknown bị `disabled`. Mỗi snapshot 5 giây loại các ghế đã chọn mà không còn trống và báo trong vùng status; việc loại tạm dừng khi đang gửi hoặc khi lỗi mạng còn giữ khóa. Lựa chọn, chế độ thanh toán và hook tạo nằm ở EventDetailPage phía trên các return sớm, nên làm mới token không làm mất lựa chọn (D9); khi token được gia hạn, `useAsync(load, id)` giữ sơ đồ ghế đã tải trên màn hình trong lúc tải lại cùng sự kiện, nên nút ghế đang focus không bị gỡ và giữ focus (lỗi, kể cả 401, và sự kiện khác vẫn không bị giữ lại). Ghế là nút 24 px có viền 1 px màu `#1e3a8a` (tương phản 10.36:1 với nền trắng; WCAG 2.5.8 và 1.4.11).
- **Test mode, không có thẻ (D6).** Nhóm radio năm token (`test_ok` mặc định, `test_declined`, `test_slow`, `test_refund_fails`, `test_random`); không có form thẻ, không lưu dữ liệu thẻ.
- **Focus.** h1 của trang booking nhận focus khi vào và khi nút hủy biến mất mà focus rơi về body; hộp hủy đặt focus vào "Giữ đặt chỗ".

## Chứng cứ

Số đo ở lần chạy cổng cuối của Task 8 (nhánh `feat/phase4c-ui`; chi tiết và lệnh ở mục Task 8 của ADR 0011); các dòng web và e2e đã đo lại sau năm bản sửa phản biện (ADR 0011, mục "Sửa sau phản biện 4c"). Chưa có lần chạy CI nào cho nhánh này.

| Lớp | Kết quả (measured, Task 8) |
|---|---|
| web `npm test` | 22 file, 496 test (vitest, jsdom); trước các bản sửa phản biện là 21 file, 338 test (measured, sau phản biện) |
| web `npm run test:pact` | 2 file, 12 test: 4 của web và event-catalog, 8 của web và booking |
| `typecheck`, `lint`, `build` | exit 0; build 132 module, JS 352.66 kB (gzip 107.51 kB), CSS 1.48 kB (measured, sau phản biện) |
| Hợp đồng HTTP web và booking | pacts/ticketpool-web-booking-rest.json, 8 interaction, provider `booking-rest`; verify bằng BookingWebPactVerificationTest trên Tomcat thật (booking: 560 test trong lần chạy toàn reactor) |
| e2e `npm run e2e` (Playwright, chromium, một worker, chạy tay với stack thật) | 10 passed, ba lần chạy đầy đủ liên tiếp (19.3 s, 18.1 s, 18.1 s; measured, sau phản biện): 3 của booking.spec.ts (xác nhận kèm 504 chèn vào, từ chối, hủy) và 7 của events.spec.ts |
| Java `mvn -B test` toàn reactor | libs/messaging 62, gateway 7, event-catalog 36, seat-inventory 110, payment 97, booking 560: tổng 872, 0 lỗi, 8:24 phút |

Thử phá (đột biến có chủ ý, mỗi lần khôi phục tệp và kiểm `git diff` rỗng): mỗi task một bảng ở ADR 0011, từ Task 1 đến Task 7b. Hai đột biến của Task 5 (bỏ focus lúc đến, hiện booking cũ sau 404) ban đầu **không** làm test nào đỏ vì mã sản phẩm khác che nó (effect focus thứ hai; thứ tự các nhánh render); đã thêm test rồi chạy lại đỏ. Hai khẳng định "ghế được nhả" ở e2e 2 và 3 không có đột biến nào chứng minh chúng đỏ khi backend hỏng (không đột biến phía web nào làm backend không nhả ghế).

Ảnh chụp bởi Playwright (`page.locator('main')`, `E2E_SCREENSHOTS=1`), mỗi ảnh dưới 200 KB:

![Đặt chỗ thành công](../evidence/phase4c-confirmed.png)

![Thẻ bị từ chối: Đặt chỗ không thành công](../evidence/phase4c-declined.png)

![Đang chờ thanh toán, đếm ngược và hộp xác nhận hủy](../evidence/phase4c-payment-pending.png)

## Giới hạn trung thực

- **Chỉ tiếng Việt.** Mọi chuỗi mới là tiếng Việt, gom trong `text.ts` (D14); chưa có cơ chế đổi ngôn ngữ. Chưa ai đọc lại cách diễn đạt.
- **Không có danh sách "booking của tôi"** (D8, ADR 0008 đã hoãn). Tiếp tục một booking chỉ bằng đường dẫn của nó; booking tạo trên thiết bị khác không thấy. Nếu 202 bị mất (504 sau khi booking đã tạo), yêu cầu chưa biết kết quả nằm trong `sessionStorage` của tab, được hiện lại sau khi tải lại và chỉ có thể gửi lại bằng cùng khóa, nên phát lại đúng booking đó thay vì tạo cái thứ hai (một lần chạy e2e thật với 504 chèn vào; tải lại chỉ có test đơn vị). Booking đã tạo mà 202 về muộn khi người dùng đã rời trang được nối lại bằng liên kết trên trang sự kiện (test đơn vị, chưa chạy trên trình duyệt). Khi đóng tab hoặc dùng trình duyệt khác thì mất `sessionStorage` và không còn cách nào mở booking đó.
- **Độ lệch của header `Date`.** `Date` bị cắt về giây nên bộ đếm có thể cao hơn thật: đo được +1 giây ở cả hai lần đọc của một lần chạy và bộ đếm mở ở 2:01 (measured); cận trên khoảng 2 giây suy ra từ `Date` cắt cộng nhịp 1 giây của trang (inferred). Lệch đồng hồ giữa hai máy khác nhau chưa chạy trên trình duyệt, chỉ có test đơn vị.
- **Poll, chưa có đẩy.** Không có SSE hay WebSocket tới giai đoạn 5; một tab đang ẩn vẫn poll (không có xử lý `visibilitychange`; chưa kiểm trong trình duyệt có giao diện); bậc 3 giây và 10 giây bắt đầu ở phản hồi đầu tiên sau mốc, trễ tối đa một chu kỳ (inferred).
- **e2e chỉ chạy tay** với stack Compose thật đang lên, không chạy trong CI (D15). Mỗi lần chạy bán một ghế và `scripts/demo-inventory.sh` đặt lại tồn kho của sự kiện dev; một lần chạy đỏ giữa chừng để lại booking đang chờ mà lần đặt lại sau có thể làm hỏng (đã thấy một booking EXPIRED trong DB sau một lần như thế; nguyên nhân là inferred).
- **Chỉ Chromium**, chỉ qua `npm run dev` (Vite, có StrictMode), không thử bản build sản xuất trên trình duyệt.
- **Chưa thử với trình đọc màn hình và không có axe** (D17): "được báo" chỉ kiểm ở mức role và nội dung văn bản trong jsdom. Tới 208 điểm dừng Tab trên sơ đồ ghế (một nút mỗi ghế còn trống; roving tabindex bị hoãn).
- **Chưa có bằng chứng trên trình duyệt thật** (không được khẳng định hay ghi lại ở lần chạy nào): mọi lý do FAILED trừ CARD_DECLINED (SEAT_ALREADY_HELD, SEAT_NOT_FOUND, EVENT_NOT_OPEN, CATALOG_UNAVAILABLE, PAYMENT_VOIDED, PAYMENT_TIMEOUT, HOLD_TIMEOUT, mã lạ), màn EXPIRED, ba màn REFUNDING (e2e hủy đi qua REFUNDING với outcome CANCELLED nhưng không khẳng định màn đó; REFUNDING với PAYMENT_TIMEOUT chỉ thấy qua GET giả), câu "mất nhiều thời gian hơn bình thường", 401 trên trang booking và khi tạo hoặc hủy (401 ở trang sự kiện có e2e "a 401 from the API ends the session"), lỗi mạng thật khi tạo (e2e chèn một 504 của gateway sau khi booking đã tạo và kiểm nút gửi lại), 409 khi hủy, thông báo "ghế không còn trống" và giới hạn 8 ghế; `test_refund_fails` và `test_random` chưa chạy qua UI. Các màn này chỉ có test với dữ liệu mẫu. Đã thấy trên trình duyệt: màn tải, PENDING, CONFIRMING, CONFIRMED, FAILED với CARD_DECLINED, PAYMENT_PENDING có bộ đếm, CANCELLED và màn 404 (ADR 0011, Task 5 và Task 7). Một booking EXPIRED đã thấy trong DB, không qua UI.
- **Hết hạn thanh toán 120 giây chưa từng thấy.** `test_slow` trả tiền ở giây 15 và không token nào giữ PAYMENT_PENDING tới hạn; job quét mỗi 5 giây nên bước hết hạn có thể trễ tới khoảng 5 giây (inferred).
- **Không có cách bỏ một yêu cầu chưa biết kết quả.** Chừng nào server còn trả lỗi mạng, 5xx hoặc 408 cho lần gửi lại, trang sự kiện chỉ có nút gửi lại, không chọn được ghế khác; thoát được khi một lần gửi lại có câu trả lời dứt khoát, hoặc khi đóng tab (inferred từ mã). Các bản ghi trong `sessionStorage` không gắn với người dùng: một người khác đăng nhập trong cùng tab thấy yêu cầu hoặc liên kết của người trước trên cùng sự kiện (inferred; booking ở server thuộc về người tạo). Hai tab sao chép `sessionStorage` lúc mở và không thấy nhau sau đó: tab kia chỉ biết yêu cầu đã giải quyết khi người dùng thao tác tiếp. Yêu cầu chưa giải quyết và liên kết "Xem đơn đặt chỗ" là ảnh chụp lúc trang sự kiện mở, không cập nhật khi kho đổi.
- **Mất lựa chọn nếu gia hạn token thất bại** (D9): gia hạn thành công đã chạy một lần qua Keycloak thật (giây 241; sơ đồ ghế và focus được giữ; ADR 0011, probe G1); đường thất bại chưa chạy (inferred): đường 401 đăng xuất và lựa chọn mất; một lần tạo bị 401 đã bỏ khóa của nó, chỉ một yêu cầu tạo chưa biết kết quả còn trong `sessionStorage` của tab.
- **Không thấy `attention`:** booking kẹt ở CONFIRMING hoặc REFUNDING chỉ hiện câu 3 phút. **Không có giá trước khi tạo** (đơn giá là cấu hình server, D18). **Giao diện không được Compose phục vụ.**

## Bản đồ tới code

| Muốn hiểu | Mở |
|---|---|
| View booking có `paymentDeadline` | services/booking/src/main/java/dev/ticketpool/booking/web/BookingView.java; test BookingViewTest |
| Hợp đồng web và booking (HTTP) | web/src/api/booking.pact.test.ts, pacts/ticketpool-web-booking-rest.json; provider: services/booking/src/test/java/dev/ticketpool/booking/BookingWebPactVerificationTest.java |
| Luồng e2e và ảnh | web/e2e/booking.spec.ts, web/e2e/support.ts, web/playwright.config.ts |
| Quyết định và số đo | docs/adr/0011-phase4c-deviations.md |
