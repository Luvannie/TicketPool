# Giai đoạn 5a: ghế đổi theo thời gian thực qua SSE

Mục tiêu: người xem sơ đồ ghế thấy một ghế vừa được người khác giữ, mua hoặc nhả trong vòng khoảng một giây, thay vì chờ tới 5 giây của polling; khi luồng trực tiếp không dùng được thì sơ đồ vẫn chạy bằng polling 5 giây như trước. Service mới `realtime` đọc các "fact" ghế từ Kafka và đẩy chúng tới trình duyệt bằng Server-Sent Events (SSE). Thiết kế: [ADR 0012](../adr/0012-phase5-design.md). Mọi chỗ lệch kế hoạch và mọi số đo: [ADR 0013](../adr/0013-phase5a-deviations.md).

Các sơ đồ vẽ tay từ mã đã đọc. Chúng **chưa được render thử ở đây** (không có mermaid-cli, ổ C đầy 100% nên không cài gì); nhãn đặt trong dấu nháy như các trang trước.

## Vị trí trong hệ thống

`realtime` không có database và không có consumer group. Mỗi instance thấy mọi fact của `seat-inventory.facts`, giữ các kết nối đang mở trong bộ nhớ và chuyển từng fact cho đúng những kết nối đang xem sự kiện đó. Gateway chỉ thêm một route (`/api/realtime/**`), không filter, không timeout riêng.

```mermaid
flowchart LR
  web["Web React :5173"] -- "GET /api/realtime/events/{id}/stream, Authorization: Bearer" --> gw["Gateway :8080"]
  web -- "GET /api/inventory/events/{id}/seats (snapshot REST đã có)" --> gw
  gw -- "/api/realtime/**" --> rt["realtime :8085"]
  gw -- "/api/inventory/**" --> inv["seat-inventory :8082"]
  inv -- "outbox + relay: SeatsHeld, SeatsSold, SeatsReleased" --> kafka[("Kafka: seat-inventory.facts, 3 partition")]
  kafka -- "assign cả 3 partition, seek về cuối, không group" --> rt
  rt -. "kiểm chữ ký lần nữa" .-> kc["Keycloak :8180"]
  gw -. "kiểm chữ ký" .-> kc
```

## Hợp đồng của luồng

`GET /api/realtime/events/{eventId}/stream`, trả `Content-Type: text/event-stream`, `Cache-Control: no-store`, chunked. Mỗi frame là một khối kết thúc bằng một dòng trống, `data` là **một dòng** JSON. File chuẩn (golden) `services/realtime/src/test/resources/contract/stream-frames.txt` được test Java so từng byte và test vitest của web đọc lại bằng chính file đó; không có pact HTTP cho luồng vì pact mô tả cặp request-response, không mô tả luồng dài.

| Frame | Dữ liệu | Khi nào |
|---|---|---|
| `ready` | `{"heartbeatSeconds":15}` | ngay khi kết nối đã được đăng ký ở server; client lấy snapshot **sau** frame này |
| `seats` | `{"eventId","status":"HELD\|SOLD\|AVAILABLE","seats":["A:1:1"],"version":N,"reason":"RELEASED\|EXPIRED"}` | một fact của đúng sự kiện này; `reason` chỉ có ở AVAILABLE |
| `ping` | `{}` | 15 giây không có gì khác (mỗi frame `seats` đặt lại đồng hồ này) |
| `resync` | `{"reason":"OVERFLOW\|RESTART\|TOKEN_EXPIRED\|SHUTDOWN"}` | ngay trước khi server đóng luồng; client phải lấy snapshot mới |

Không có trường `id:` và không có `Last-Event-ID`: mỗi lần nối lại là một snapshot mới (ADR 0012 D3). Lỗi trước khi luồng bắt đầu là `application/problem+json` có `code`: 400 `INVALID_EVENT_ID`, 405 (`HEAD` và mọi phương thức khác `GET`: `Allow: GET`, không đăng ký gì), 406 (`Accept` không thỏa được, trả **trước** khi đăng ký; giới hạn ở mục 11 của phần Giới hạn), 503 `NOT_READY` (consumer Kafka chưa đặt xong vị trí) và 503 `STREAM_CAPACITY` (cả hai kèm `Retry-After: 5`); 401 và 403 có thân rỗng như các service khác.

## Luồng: mở luồng, snapshot, delta

```mermaid
sequenceDiagram
  participant W as "Web (useSeatMap)"
  participant G as "Gateway"
  participant R as "realtime (StreamHub)"
  participant K as "Kafka facts"
  W->>G: "GET stream, Authorization, Accept: text/event-stream, application/problem+json;q=0.9"
  G->>R: "chuyển nguyên header, không đệm"
  R->>R: "kiểm JWT, đăng ký Subscription (trần theo người dùng và tổng)"
  R-->>W: "event: ready"
  W->>G: "GET /api/inventory/events/{id}/seats (snapshot)"
  K-->>R: "SeatsHeld cho A:1:1"
  R-->>W: "event: seats HELD A:1:1"
  Note over W: "snapshot về: áp snapshot, rồi áp lại các delta đã nhận từ lúc lệnh GET được gửi, theo thứ tự đến, ghế nào ghi sau thắng"
  loop "mỗi 15 giây không có frame"
    R-->>W: "event: ping"
  end
  R-->>W: "event: resync TOKEN_EXPIRED (đúng lúc token hết hạn), rồi đóng"
  W->>G: "nối lại ngay với token đã được gia hạn"
```

Vì sao server đăng ký kết nối **trước** khi gửi `ready`: một thay đổi hoặc đã nằm trong snapshot đọc sau `ready` (đã commit trước lúc đăng ký), hoặc tới như một delta (được chuyển sau lúc đăng ký). Một delta cũ đặt lên snapshot mới là một trạng thái sai thoáng qua, và delta sau của cùng ghế sửa nó (các thay đổi của **một** ghế đến đúng thứ tự: khóa hàng ghế, một relay, một partition cho mỗi sự kiện).

**`version` chỉ để tham khảo.** Nó là `max(updated_seq)` của sự kiện, lấy từ một sequence toàn cục của mọi sự kiện: trên 401 fact đo được các bước nhảy từ 1 đến 417 mà không mất gì, và 7 lần giảm do reset kho ghế (ADR 0012 F3). Luật "version nhảy thì tải lại" của spec 4.7 sẽ tải lại liên tục, và "bỏ fact có version thấp hơn snapshot" sẽ làm mất thay đổi của một giao dịch còn mở lúc đọc snapshot. Nên: một khoảng hở là bất cứ điều gì làm client nghi ngờ trạng thái của mình (luồng đóng hoặc lỗi, 40 giây không có byte nào, `resync`, nối lại) và mọi khoảng hở đều dẫn tới một snapshot mới. Đây là chỗ lệch có chủ ý so với spec 4.7 (snapshot nằm trong luồng).

## Phía server

| Việc | Cách làm | Test chứng minh |
|---|---|---|
| Nhận fact | `FactConsumer`: assign cả 3 partition của `seat-inventory.facts`, seek về cuối, **không** `group.id`, không commit; bản ghi hỏng hay lạ thì log (một dòng, cắt 200 ký tự, ký tự điều khiển thành `?`) và bỏ qua; số partition được hỏi broker tối đa mỗi 30 giây (một request metadata), đổi thì đóng mọi luồng bằng `resync RESTART`, đặt `ready` về false và đọc lại từ cuối của mọi partition | `FactConsumerKafkaTest` (Kafka thật qua Testcontainers), `FactMapperTest` |
| Chuyển fact | `StreamHub.publish` chỉ đưa vào hàng đợi của các kết nối của đúng sự kiện; luồng Kafka không bao giờ chờ một client chậm | `StreamHubTest`, `StreamHubStressTest` |
| Mỗi kết nối | một `Subscription` có hàng đợi giới hạn 64; hàng đợi đầy thì gửi `resync OVERFLOW` rồi **đóng** (không bao giờ bỏ một delta lẻ); một virtual thread rút hàng đợi và ghi frame | `SubscriptionTest`, `StreamClosingTest` |
| Trần | `realtime.max-streams` (mặc định 1000) và `realtime.max-streams-per-user` (mặc định 10, theo `sub`); quá trần là 503 `STREAM_CAPACITY` và client dùng polling; trần giới hạn **chỗ trong hub**, còn luồng và kết nối của một client ngừng đọc kết thúc sau tối đa 10 giây (`server.tomcat.connection-timeout`, Tomcat áp cho mỗi lần write bị chặn; đo 10.0 giây, trước đó 60 giây) | `StreamHubTest`, `StalledClientTest`, `StreamMethodTest`, `verify-phase5a.sh` (olivia mở 10 luồng, luồng 11 bị 503) |
| Xác thực | gateway kiểm JWT, `realtime` kiểm lại (issuer, chữ ký, JWKS; mọi người đã đăng nhập, không cần role); token chỉ đi trong header, e2e khẳng định URL không có query | `StreamAuthTest` (JWKS thật, chữ ký thật), `web/e2e/realtime.spec.ts` |
| Hết hạn token | server đóng luồng đúng lúc `exp` bằng `resync TOKEN_EXPIRED`; client nối lại với token mới | `StreamClosingTest` |
| Tắt máy | `StreamShutdown` (`SmartLifecycle`, phase cao hơn pha graceful của web server) gửi `resync SHUTDOWN` cho mọi luồng trước khi web server chờ | `ShutdownTest` |
| Lỗi | `ProblemAdvice`: bảng lỗi ở trên; `Exception` còn lại log **một** dòng bị cắt, không stack trace, trả 500 không chi tiết; multipart và form không được nhận | `ProblemEdgeTest`, `WireEdgeTest`, `FailureTest` (cổng thật, không chỉ MockMvc) |
| Log | một dòng INFO khi mở và một khi đóng (`stream opened id= event= open=`, `stream closed id= event= reason= seconds= sent= open=`); không token, không `sub`, không query | `StreamLogTest`, `verify-phase5a.sh` (không có token, `eyJ` hay `Bearer` trong log) |
| Số đo | gauge `realtime.streams.open`, counter `realtime.streams.closed{reason}` và `realtime.facts.consumed{type}`; chỉ `health` được mở ra ngoài tới phase 6 | `StreamClosedLogTest` |

ArchUnit (`ArchitectureTest`) giữ ranh giới: `app` không biết Spring web, Kafka, servlet hay Jackson và không đọc đồng hồ hay số ngẫu nhiên (nhận `InstantSource`); chỉ `messaging` và `config` chạm Kafka; từ `libs/messaging` chỉ được dùng `Envelope`, `EnvelopeCodec`, `MalformedMessageException` và `Text` (không kéo outbox vào một service không có database; `NoDatabaseTest` kiểm điều đó).

## Phía web

`useSeatMap(eventId)` thay cho `usePolling(loadSeats, 5000)` ở `EventDetailPage` và trả `{ statuses, mode, error, refresh }`.

```mermaid
stateDiagram-v2
  [*] --> connecting
  connecting --> live: "ready + snapshot đầu tiên (đã gửi sau ready)"
  connecting --> polling: "luồng kết thúc hoặc bị từ chối, hoặc 4 giây chưa có ready"
  live --> live: "resync TOKEN_EXPIRED: nối lại ngay, giữ chữ trực tiếp tối đa 3 giây"
  live --> polling: "luồng đóng, lỗi, im 40 giây, resync khác"
  polling --> live: "nối lại sau backoff 1, 2, 4, 8, 16, 30 giây + tối đa 20% jitter; chữ vẫn là polling cho tới khi có ready và snapshot, không quay lại connecting"
```

- **Hai nhịp, một đường lùi.** Polling vẫn là lưới an toàn: 5 giây ở mọi pha trừ khi đang `live` (60 giây, để chặn trường hợp Kafka kẹt mà socket vẫn sống, vì heartbeat chỉ chứng minh socket). Mỗi snapshot, kể cả snapshot kiểm tra 60 giây, áp lại các delta đã nhận từ lúc lệnh GET được gửi (`seatState.ts`, hàm thuần, bộ đệm tối đa 500 delta; tràn thì xin snapshot mới).
- **Không bao giờ nối lại bằng token đã quá hạn** (`mayOpenStream`: còn hơn 5 giây tới `exp`; không dùng lại token mà `resync TOKEN_EXPIRED` vừa kết thúc), và backoff chỉ về 1 giây sau một luồng đã sống 30 giây (`afterStream`), để một luồng liên tục rớt không chiếm hết 10 chỗ của người dùng (server giữ chỗ của một client rơi khoảng hai nhịp heartbeat).
- **401, 403, 503 và 406 trên luồng là "không trực tiếp"**, không bao giờ đăng xuất: `useSessionGuard` chỉ đọc lỗi của đường polling (`streamLayer.test.ts` cấm các tệp của lớp luồng nhắc tới nó).
- **Chữ trên màn hình** (`web/src/realtime/text.ts`, vùng `role="status"` đầu tiên của trang, luôn có trong DOM, chỉ đổi chữ khi đổi chế độ): trống khi đang kết nối; "Đang cập nhật trực tiếp."; "Mất kết nối trực tiếp, đang làm mới mỗi 5 giây." Sự kiện chưa mở bán (snapshot 404) không bị coi là mất kết nối.
- Không thêm thư viện npm nào: parser SSE (`sseParser.ts`) và bộ đọc `fetch` + `ReadableStream` (`seatStream.ts`) viết trong repo vì `EventSource` không gửi được header `Authorization` và token không được nằm trên URL.
- Trang đặt chỗ (`useBookingFeed`) vẫn polling: các sự kiện của booking không phải sự kiện ghế, và chỉ `BookingConfirmed` có chủ sở hữu (ADR 0012 F21, D9).

## Chứng cứ

**Số test** (measured, cổng cuối của Task 12, 2026-12-27). `mvn -B test` toàn reactor: BUILD SUCCESS trong 10 phút 57 giây; messaging 62, gateway 12, event-catalog 36, seat-inventory 114, payment 97, booking 560, realtime 222 (tổng 1103, cộng tay); dòng log dài nhất 639 ký tự. Web: `typecheck`, `lint` và `build` exit 0; vitest 29 file, 623 test; `test:pact` 2 file, 12 test; Playwright 13 test trên stack thật trong 40.9 giây (3 test của `realtime.spec.ts`). `scripts/verify-phase5a.sh` 10 PASS (36 giây) và `scripts/verify-phase4b.sh` vẫn PASS. Mỗi quy tắc chính có "răng": một đột biến cố ý làm đúng test được nêu chuyển đỏ (ADR 0013, mục Teeth của từng Task); có chỗ kế hoạch nêu một đột biến không làm test nào đỏ (Task 1: một import thừa không để lại dấu trong class file, ArchUnit đọc class file) và ADR 0013 ghi lại điều đó thay vì coi nó là bằng chứng. Sau sửa sau phản biện: realtime 240 test (mvn -pl services/realtime -am test, BUILD SUCCESS, đo lại ở cổng cuối: 222 ở cổng đầu, 236 sau sửa Java, 240 sau vòng phản biện thứ ba; messaging 62; các module khác không đổi nên không chạy lại, tổng toàn reactor 1121 là cộng tay); web (ADR 0013 mục "Sửa sau phản biện 5a (web)"): vitest 30 file, 649 test; Playwright 14 test, ba lần chạy đầy đủ liên tiếp đều xanh.

**Độ trễ** (measured, một máy, qua gateway; không phải số liệu production). `web/e2e/realtime.spec.ts`, hai ngữ cảnh trình duyệt của cùng một người dùng, mẫu hiệu chỉnh n = 10 tính từ cú bấm của A tới lúc `data-status` đổi ở B: giữ ghế min 451, median 566, p95 587 ms; nhả ghế min 331, median 346, p95 649 ms; số GET snapshot của B trong 20 cửa sổ: 0. Đường polling 4c đo ở Task 0 là 2968, 2974 và 4968 ms từ lúc POST trả lời, nhưng ba mẫu đó bị khóa pha theo nhịp poll nên chỉ cho biết bậc độ lớn và trường hợp xấu nhất (khoảng 5 giây), không phải một phân phối. `scripts/verify-phase5a.sh` (qua gateway, token Keycloak thật): frame HELD tới sau 233 đến 700 ms kể từ lúc booking trả lời, AVAILABLE sau 235 đến 692 ms kể từ lúc hủy, `ping` sau 14.7 đến 15.3 giây kể từ frame `seats` cuối.

**Hợp đồng.** Message pact `pacts/realtime-seat-inventory-facts.json` (consumer `realtime`, provider `seat-inventory-facts`, 4 tương tác: SeatsHeld, SeatsSold, SeatsReleased RELEASED, SeatsReleased EXPIRED) do `SeatFactsPactTest` sinh ra và `SeatFactsPactVerificationTest` của seat-inventory kiểm bằng `HoldService` và `ExpirySweeper` thật qua dòng outbox thật. Tên provider riêng tránh việc các lớp verify cũ nạp nhầm pact mới (đo ở ADR 0013 Task 9).

**Bộ nhớ** (Task 12; measured, mỗi ô một mẫu `docker stats --no-stream`, một máy Windows với Docker Desktop):

| Lần | Đòn bẩy (so với lần trước) | Số luồng nhận được trên 1000 yêu cầu | realtime, mẫu lớn nhất (MiB) | gateway, mẫu lớn nhất (MiB) | Kết luận |
|---|---|---|---|---|---|
| a1 | cấu hình của Task 6: realtime `-Xmx128m`, gateway `-Xmx256m` (đã có sẵn trong compose) | 686 (314 không được trả lời) | 376.6 | 447.8 | ĐỎ: realtime hết heap ở khoảng 690 luồng; gateway 447.8 |
| a2 | realtime `-Xmx192m` | 1000 | 423.5 | 454.0 | ĐỎ: cả hai vượt 409.6 |
| a3 | ZGC `-XX:SoftMaxHeapSize` 160m cho realtime và 128m cho gateway | 1000 | 424.0 | 436.3 | ĐỎ: cả hai vượt 409.6 |
| a4 | bỏ soft max của realtime; trần `REALTIME_MAXSTREAMS=600` | 600 (+ 400 bị 503 STREAM_CAPACITY) | 419.8 | 440.0 | ĐỎ: cả hai vượt 409.6 dù chỉ nhận 600 luồng |
| a5 | trần về mặc định 1000; thêm `-Xlog:gc,gc+heap` để chẩn đoán | 1000 | 412.6 | 393.7 | ĐỎ hụt 3.0 MiB ở realtime; gateway qua |
| a6 | thử nghiệm qua file override ngoài repo: realtime `-Xmx176m` và trần 800, gateway `-Xmx176m` | 800 (+ 200 bị 503 STREAM_CAPACITY) | 399.6 | 400.3 | XANH (thử nghiệm) |
| a7 | cấu hình được commit (không `-Xlog`): realtime `-Xmx176m`, `REALTIME_MAXSTREAMS=800`; gateway `-Xmx176m` + soft max 128m | 800 (+ 200 bị 503 STREAM_CAPACITY) | 393.9 | 401.5 | XANH |

Quy tắc là mỗi container tối đa 80% của 512 MiB = 409.6 MiB trong **mọi** mẫu (0 luồng sau 75 giây, 100 luồng ở giây 30 của lần giữ, 1000 luồng yêu cầu ở giây 30 và 10 giây sau khi kết thúc). Bảng đầy đủ từng mẫu, cách đo, chi phí mỗi luồng và những gì chưa kiểm chứng: [resource-baseline.md](../runbooks/resource-baseline.md), mục "realtime and gateway under 1000 streams (phase 5a)". Cấu hình được commit giữ cả hai container dưới ngưỡng trong hai lần chạy nhưng với biên chỉ 8 đến 16 MiB, nhỏ hơn mức dao động giữa các lần chạy cùng cấu hình (gateway lệch tới khoảng 40 MiB giữa a3 và a5); một lần chạy xanh là bằng chứng cho lần chạy đó, không phải một cận. Một instance của realtime chỉ nhận 800 luồng (luồng thứ 801 nhận 503 `STREAM_CAPACITY` và web dùng polling).

## Giới hạn trung thực

1. **Bộ nhớ theo luồng.** Đo ở Task 12 (ADR 0013): với `-Xmx128m` của Task 6, `realtime` hết heap ở khoảng 690 luồng mở (đo: 6 dòng OutOfMemoryError trong log, 686 trên 1000 luồng nối được, tiến trình không bị khởi động lại; luồng nào chết, có vẻ là acceptor của Tomcat và luồng consumer, là điều tôi đọc trong log container lúc chạy và log đó không được giữ lại, nên acceptor ngừng nhận kết nối chỉ là suy ra), trong khi bộ nhớ container vẫn dưới 80%, nên chỉ quy tắc 80% không bắt được lỗi này. Cấu hình được commit (`-Xmx176m`, trần 800 luồng mỗi instance) qua quy tắc trong hai lần chạy với biên 8 đến 16 MiB, nhỏ hơn dao động giữa các lần chạy. Chi phí khoảng 118 KiB heap sống cho mỗi luồng (suy ra từ một log GC, chưa dùng profiler). Muốn 1000 luồng trong 512 MiB phải giảm chi phí mỗi luồng (sửa mã và dựng lại image) hoặc nâng giới hạn (ADR 0012 D27, 640 MiB): cả hai nằm ngoài phạm vi Task này.
2. **Gateway là container sát trần nhất.** Nó đã ở 54 đến 76% của 512 MiB trước khi có luồng nào, và bảng bộ nhớ cho thấy mỗi luồng thêm vào đó nhiều hơn mỗi luồng của `realtime`. Phase 5c thêm Redis vào đúng container này.
3. **Giới hạn kết nối của trình duyệt** (đo, sửa sau phản biện, ADR 0013 mục "Sửa sau phản biện 5a (web)"): một origin HTTP/1.1 chỉ có khoảng 6 kết nối đồng thời, và trước sửa mỗi tab giữ một luồng nên tab thứ sáu của một profile làm đói các request thường (reviewer A đo; ở đây đo thêm rằng một tab mở ở nền trên mã cũ vẫn giữ luồng). Nay một tab chỉ giữ luồng khi `document.visibilityState` là `visible`: tab ẩn không mở luồng, không hiện chữ và lấy snapshot mỗi 60 giây; khi hiện lại thì lấy snapshot ngay rồi mở một luồng. e2e đo: 8 trang của một profile giữ 1 luồng, đỉnh 2 luồng lúc chuyển tab, một đặt chỗ thật được trả lời trong 5 giây. Headless Chromium không ẩn được trang (đo), nên e2e ghi đè `visibilityState`; chưa thử với Chrome thật. **Còn lại, chưa giảm nhẹ:** hơn khoảng 5 cửa sổ của một profile cùng HIỆN vẫn dùng hết 6 kết nối (một front HTTP/2 không có giới hạn này: suy ra, chưa chạy); và chuyển tab nhanh có thể chạm trần 10 luồng theo người dùng vì chỗ của một luồng bị hủy chỉ được trả sau khoảng 30 giây khi không có fact (mục 10), khi đó tab nhận 503 `STREAM_CAPACITY` và dùng polling tới lần nối lại kế tiếp (suy ra từ hook, chưa chạy trên trình duyệt).
4. **Trạng thái sai thoáng qua** có thể xảy ra giữa một delta cũ và delta kế tiếp của chính ghế đó; bị chặn bởi độ trễ relay (p99 303 ms, ADR 0012 F5) cộng thời gian consumer, và trong trường hợp xấu nhất bởi snapshot kiểm tra 60 giây.
5. **SQL trực tiếp không sinh fact** (`scripts/demo-inventory.sh`, runbook reset): một trang đang mở không thấy các thay đổi đó cho tới snapshot kế tiếp (nối lại hoặc 60 giây). Ảnh hưởng demo và các luồng Playwright reset kho ghế, không ảnh hưởng hành vi production.
6. **Heartbeat chứng minh socket, không chứng minh Kafka.** Nếu consumer kẹt, các luồng vẫn mở và im lặng về ghế; chặn trên là snapshot kiểm tra 60 giây. Readiness và lag của consumer thuộc phase 6.
7. **Version lùi sau một lần reset kho ghế** là vô hại vì không có gì dùng version để sắp xếp (ADR 0012 D3).
8. **Client chậm bị đóng luồng** khi tràn và nối lại bằng snapshot mới; một client không theo kịp sẽ nối lại liên tục, được giới hạn bởi backoff 1 đến 30 giây và trần theo người dùng.
9. **Hai instance sau một gateway** được hỗ trợ theo thiết kế (không trạng thái chung, không group) nhưng ở đây chỉ chạy và thử một instance.
10. Bổ sung từ phase này (ADR 0013): một client rơi giữ chỗ của nó khoảng hai nhịp heartbeat (khoảng 30 giây với heartbeat 15 giây; đo 21.5 đến 30 giây; khi không có fact chảy qua, mọi dòng `stream closed` của 22 lần chạy e2e liên tiếp ghi `seconds=30`, còn trong bộ e2e đầy đủ, nơi đặt chỗ sinh fact, luồng đóng sau 1 đến 15 giây, trừ một luồng mỗi lần chạy đóng đúng ở 30 giây); xóa topic `seat-inventory.facts` dưới một consumer đang chạy làm kafka-clients ghi hàng trăm dòng WARN mỗi giây (517 dòng trong 346 ms khi đo), và phục hồi sau khi broker khởi động lại chưa được thử; `GET` snapshot vẫn là điểm lỗi duy nhất của đường trực tiếp (không có snapshot thì không có `live`); trên cổng công bố 18085 (đi thẳng, không qua gateway) một client rơi giữ chỗ 74 đến 75 giây trong 10 trên 10 lần đo, còn qua gateway là 30 giây trong 12 trên 12 lần (nguyên nhân suy ra: proxy cổng của Docker, chưa kiểm); workflow `realtime.yml` đã chạy xanh trên Linux ở PR 7 (test, build Docker, quét Trivy).
11. **`Accept` có `q=0` vẫn được phục vụ** (sửa sau phản biện, ADR 0013): `Accept: text/event-stream;q=0`, `*/*;q=0` và `text/*;q=0, application/json` nhận luồng 200 (`produces` của Spring bỏ qua `q=0`), và một `q` hỏng (`q=abc`, `q=2`) cho 406 không thân. Câu "406 cho `Accept` mà endpoint không thỏa được" của ADR 0012 D12 đúng với các kiểu media endpoint không tạo ra (sáu giá trị đã đo ở Task 5) và không đúng với `q=0`. Không sửa: client của repo không gửi `q=0`, và luồng mở nhầm vẫn bị mọi giới hạn khác ràng buộc.
12. **Hai thứ chỉ thấy trên cổng của service (127.0.0.1:18085), không qua gateway** (đo): `GET /error` có token trả 500 `{"status":999,"error":"None"}` (mặc định của Boot; booking giống hệt), còn qua gateway là 404; và một header `Host` giả được lặp lại trong `resource_metadata` của `WWW-Authenticate` của 401 do chính `realtime` sinh ra. Gateway tự trả 401 trước khi chuyển bất cứ gì, với `WWW-Authenticate: Bearer` (không token) hoặc `Bearer error="invalid_token", ...` (token hỏng) mà **không có** `resource_metadata`, nên header Host giả không tới được phản hồi nào qua cổng; `X-Forwarded-Host` giả cũng không. Host mà gateway chuyển cho `realtime` không đo được từ ngoài (một request hợp lệ không sinh 401 nào để đọc): route không có filter nào (đã đọc) nên là mặc định của Spring Cloud Gateway, suy ra là host của `REALTIME_URI`. Không sửa: cả hai chỉ có trên cổng nội bộ của service, và `booking` có cùng hành vi.
13. **Timeout ghi 10 giây tính cho mỗi lần write bị chặn**, không phải tổng: một client đọc nhỏ giọt, mỗi lần đủ để write tiếp tục, có thể giữ luồng lâu hơn; và trong tối đa 10 giây sau khi hub trả chỗ, luồng và kết nối của client ngừng đọc vẫn còn, nên số luồng tức thời có thể vượt trần theo người dùng một lúc ngắn (mỗi vòng 2 luồng với trần 2 trong test; 3 vòng cho 6 luồng, đều hết sau 10.0 giây).
14. **Partition thêm vào topic sau khi consumer chạy** được phát hiện trong tối đa 30 giây (lần kiểm kế tiếp) cộng tối đa 5 giây của lần hỏi metadata; fact trên partition mới trong khoảng đó không được đọc, và các luồng đang mở bị đóng bằng `resync RESTART` ngay khi phát hiện nên client lấy snapshot mới (ADR 0012 D3: mọi đường mất mát đều đóng luồng).
15. **`OPTIONS` vẫn quảng cáo `HEAD`** (`Allow: GET,HEAD,OPTIONS`, Spring thêm HEAD cho mọi mapping GET), trong khi `HEAD` trả 405 `Allow: GET`. Không sửa: không có cách rẻ để bỏ HEAD khỏi câu trả lời của OPTIONS, và câu trả lời thật của HEAD là 405.
16. **Một lần bước kết nối của e2e thất bại chưa tìm ra nguyên nhân** (đo, ADR 0013 mục "Sửa sau phản biện 5a (web)"): test đầu của `realtime.spec.ts` rớt trong một trong hai lần chạy đầy đủ của reviewer và không tái hiện trong 50 lần chạy bước kết nối (22 lần cách nhau 36 giây, 12 với Vite lạnh, 10 chạy lúc đang đốt CPU, trong đó 3 lần thực sự bị tải, và 6 có đặt chỗ) cùng một bộ đầy đủ. Trạng thái trống rồi chữ polling ở giây thứ 4 là cách trang xử lý một request luồng không được trả lời (đo bằng cách giữ request); nay bước kết nối báo số request, status và cách chúng kết thúc để lần sau gọi tên được nguyên nhân.
17. **Thông báo "không còn trống" cho ghế của chính người dùng sau khi POST được chấp nhận** đã được chặn (hook giữ `pruningSuspended` tới khi rời trang). Tái hiện được trong test trang với route đặt chỗ nạp chậm; lần reviewer thấy một lần trong 5 đặt chỗ thật là suy ra cùng cơ chế (race giữa commit của chuyển trang và lần prune), chưa tái hiện trên trình duyệt.

## Bản đồ tới code

| Muốn hiểu | Mở |
|---|---|
| Khung SSE và file chuẩn | services/realtime/.../web/SseFrames.java, services/realtime/src/test/resources/contract/stream-frames.txt, web/src/realtime/sseParser.ts |
| Fact thành thay đổi ghế | services/realtime/.../messaging/FactMapper.java, FactConsumer.java |
| Kết nối, hàng đợi, trần, đóng | services/realtime/.../app/StreamHub.java, Subscription.java, StreamEvent.java |
| Endpoint, lỗi, tắt máy | services/realtime/.../web/StreamController.java, ProblemAdvice.java, config/StreamShutdown.java, SecurityConfig.java |
| Route ở cổng | services/gateway/src/main/resources/application.yaml (route `realtime`), RealtimeStreamingTest.java |
| Bộ đọc luồng, nối lại, trạng thái ghế | web/src/realtime/seatStream.ts, reconnect.ts, seatState.ts, useSeatStream.ts, useSeatMap.ts, text.ts; web/src/pages/EventDetailPage.tsx |
| Hợp đồng Kafka | pacts/realtime-seat-inventory-facts.json, services/realtime/.../pact/SeatFactsPactTest.java, services/seat-inventory/.../SeatFactsPactVerificationTest.java |
| Kiểm chứng trên stack thật | scripts/verify-phase5a.sh, scripts/sse-connections.mjs, web/e2e/realtime.spec.ts, docs/evidence/phase5a-live.png |
| Bộ nhớ và cách đo | docs/runbooks/resource-baseline.md (mục realtime và gateway, phase 5a) |
