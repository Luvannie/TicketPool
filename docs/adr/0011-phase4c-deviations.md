# ADR 0011 – Phase 4c deviations and measured results

Trạng thái: Task 0 đến 8 và Task 7b xong trên nhánh `feat/phase4c-ui`, chờ review của người điều phối; chưa có lần chạy CI nào cho nhánh (2026-12-27). Ghi theo từng task của kế hoạch `docs/superpowers/plans/2026-12-27-phase4c-ui.md` (HEAD 15bca16). Mỗi mục: kết quả đo thật, lệch so với kế hoạch, lý do. Nhãn: measured (đã chạy trong cây làm việc này và thấy kết quả trong output lệnh), inferred (suy ra từ mã), guess (chưa kiểm), plan (not re-run here) (chép từ kế hoạch; người viết kế hoạch đo trong bản sao tạm `/tmp/tp-4c/web`, chưa chạy lại trong cây này).

## Baseline (Task 0, 2026-12-27, nhánh feat/phase4c-ui, HEAD 15bca16)

### Môi trường (measured)

- node v24.24.0, npm 11.21.3, vitest v5.1.2, vite v8.4.4, Playwright 1.66.1 (đọc từ output `node --version`, `npm --version`, `vitest run`, `vite build`, `npx playwright --version`).
- `git status --short` rỗng trước khi chạy; nhánh `feat/phase4c-ui` (measured).
- Stack Compose đang chạy; e2e đi qua Vite proxy tới gateway nên năm test xanh là bằng chứng gián tiếp (inferred, không chạy `docker ps` ở task này).

### Lệnh trong `web/` (measured)

| Lệnh | Exit | Kết quả | Thời gian (đồng hồ tường, gồm khởi động npm) |
|---|---|---|---|
| `npm run typecheck` | 0 | không in lỗi | 1.5 s |
| `npm run lint` (oxlint) | 0 | không in tóm tắt, chỉ dòng banner của npm | 1.3 s |
| `npm test` | 0 | **8 files, 32 tests** passed; vitest Duration 1.98 s | 3.6 s |
| `npm run test:pact` | 0 | **1 file, 4 tests** passed; vitest Duration 655 ms | 2.2 s |
| `npm run build` | 0 | `tsc -b` rồi vite: 114 modules; JS 332.29 kB (gzip 100.97 kB), CSS 0.35 kB; built in 205 ms | 1.9 s |
| `npx playwright test --grep-invert "treating an expired hold"` | 0 | **5 passed (7.2 s)**, "Running 5 tests using 1 worker" | 9.4 s |

- Sau `test:pact`: `git status --porcelain -- pacts` rỗng và `git status --porcelain` của cả cây rỗng (measured): các pact tái sinh giống từng byte. `pacts/ticketpool-web-event-catalog.json` dài 9280 byte (measured, `wc -c`).
- Trước e2e không có tiến trình nào lắng nghe cổng 5173; sau e2e chỉ còn socket TIME_WAIT, không có LISTENING (measured, `netstat -ano`). Playwright tự dựng `npm run dev` rồi tự dừng (inferred từ hai lần `netstat`).
- Test thứ sáu ("treating an expired hold") không chạy, theo D15: nó chạy `scripts/demo-inventory.sh` và đặt lại tồn kho dev. Vì vậy "6 trên 6" không được khẳng định; 5 trên 6 xanh (measured).
- Output đầy đủ của từng lệnh nằm ngoài repo (thư mục scratchpad của phiên), không commit.

### Lệch so với kế hoạch (Task 0)

- Không lệch về số liệu: 8 files và 32 tests, 1 file và 4 tests, pact 9280 byte, 5 e2e xanh đều bằng F1 và F2 của kế hoạch (measured). Thời gian e2e 7.2 s so với 8.8 s của kế hoạch: chênh do máy, không phải hành vi.
- Kế hoạch (step 4) yêu cầu "empty `## Task N` headings": các mục `## Task 1` đến `## Task 8` bên dưới được tạo trống; mỗi task điền vào mục của mình, trước mục cuối "Not verified".

## Decisions

Chép nguyên văn từ kế hoạch ở HEAD 15bca16 (tiếng Anh, không sửa chữ). D14 (ngôn ngữ) và D16 (ảnh bằng chứng) là hai chỗ người điều phối ghi đè bản nháp đầu; kế hoạch nhờ người điều phối kiểm lại D4, D7, D8, D14, D16. Chỗ nào task sau lệch khỏi một quyết định thì ghi ở mục `## Task N` của task đó, không sửa bảng này.

**Cập nhật (Task 7b, 2026-12-27): D4 và D7 trong bảng dưới đã bị thay thế.** Bộ đếm đếm tới `paymentDeadline` (hạn thanh toán thật, `deadline_at` ở PAYMENT_PENDING), không còn tới `holdExpiresAt`; view không còn `holdExpiresAt`; `HoldCountdown` đã thành `PaymentCountdown`. Chữ gốc của hai dòng giữ nguyên bên dưới làm lịch sử; quyết định hiện hành nằm ở mục `## Task 7b`.

| # | Decision | Alternatives | Why |
|---|---|---|---|
| D1 | The booking lives at **`/bookings/:id`** (`BookingPage`); the POST handler navigates there with the id from the 202 body (not parsed from `Location`). | State only in React; `/events/:id/booking`; `?booking=` query. | A reload or a pasted link resumes: the server is the source of truth (F13: sign-in returns to the same path). The id is in the body already (F7). |
| D2 | **Idempotency-Key** = one UUID (`crypto.randomUUID()`, 36 characters, inside the server's 1 to 100) per *draft*, persisted in `sessionStorage` (`tp.idem.v1`): fingerprint = eventId, sorted seats, token (the same inputs as the server hash, ADR 0008 E10). Same draft gives the same key across double clicks, network errors and 5xx. `useCreateBooking` **freezes the submitted body**; `retry()` resends that frozen body and key, so a retry cannot drift from the first request, and the page suspends seat pruning (D5) while a submit runs or a kept-key failure is outstanding. A reload while the seats are still free reuses the key; a reload after a lost 202 does not (limit). Key is **forgotten** (a) when `BookingPage` sees a terminal state, (b) when a create answers 202 with a body already FAILED, EXPIRED or CANCELLED (a fresh create is PENDING, F7, so this is a replay of a dead booking: rotate the key and resend once), (c) on 400 or 422. A draft with a new fingerprint gets a new key. | New key per click (double charge risk); key in memory only (lost on reload mid-request); `localStorage` (leaks across tabs and sign-outs). | Same key plus same body replays the same booking (F10, ADR 0008); same key plus another body is 422, which a fingerprint-derived key cannot produce. After a decline the user must be able to retry the same seats: that needs a **new** key, else the replay would return the old FAILED booking. |
| D3 | **Polling now, push in phase 5.** `useBookingFeed(id)` is the only place that knows how updates arrive; it returns `{booking, error, skewMs, refresh}`. It uses `usePolling` (new `stopWhen` option, true at a terminal state or a 404): 1 s for the first 60 s, 3 s until 10 min, 10 s after, via the pure `pollIntervalMs(ageMs)`. | SSE or WebSocket now (no server endpoint; phase 5); a second hand-written poll loop. | The saga settles in about 1.6 s for `test_ok` and up to 15 s for `test_slow` (F7, F8); 1 s polling costs at most ~60 requests per booking. Replacing the hook body in phase 5 touches no component. |
| D4 | **Countdown is display only**: `HoldCountdown` shows time left to `holdExpiresAt` in PAYMENT_PENDING. Clock skew is estimated from the response `Date` header (F3, F7: same-origin, readable, 1 s resolution): `skew = serverDate - clientNowAtResponse`, latest sample wins; `secondsLeft = max(0, ceil((expires - (clientNow + skew)) / 1000))`. The countdown sits **outside** any live region. At 0 it shows `0:00` and the sentence "Hold time is up. Waiting for the server to confirm the result." and **keeps polling**; the UI never moves a booking to a state by itself. The label says "Seats held for" (upper bound): the real payment limit is shorter (120 s, F6) and the server enforces it. | Show the payment deadline (not in the view; `deadline_at` also means "resend time" in CONFIRMING); no countdown, only elapsed time; client-side expiry. | The brief asks for a countdown; the field it relies on does not exist (F5): D7. Skew cannot be zero on a dev machine whose clock drifts. The server decides (ADR 0008 section 5). |
| D5 | **Seat selection**: `SeatMap` seats become native `<button type="button" aria-pressed>` (accessible name unchanged: "Ghế A:1:1"); available seats operable by Tab, Space and Enter; held, sold, unknown are `disabled`. Max 8 (`MAX_SEATS` = server limit, ADR 0008). A ninth click is refused with a polite message. Each snapshot poll **prunes** selected seats that are no longer available and announces them (suspended while a submit is running or failed with a kept key: D2). Counter and notices are in one visually hidden `role="status"` region. | Custom `role="grid"` with roving tabindex (large, error-prone); click handlers on spans. | Native buttons give keyboard and screen-reader behaviour for free. 208 Tab stops is a known cost (limits list); roving tabindex is deferred. |
| D6 | **Payment token = "test mode" radio group** (fieldset legend "Payment test mode", text "Test mode: no real card is used or stored."): the five tokens `test_ok` (default), `test_declined`, `test_slow`, `test_refund_fails`, `test_random`. The body always carries `paymentToken` explicitly. No card form, no card data anywhere. | Omit the token for the default (two code paths; the server hashes absent and explicit differently, E10); a fake card form. | It is a demo with no processor (README). Showing the switch is honest and lets the e2e drive declined and slow. |
| D7 | **Add `holdExpiresAt` (ISO instant or null) to `BookingView`** (Task 1, Java, additive). The UI types treat it as `string \| null`, so the countdown simply does not render if the field is missing. | Drop the countdown and Task 1; expose `deadline_at`; compute from `createdAt` plus a hard-coded TTL. | One record component and one test change; the domain already holds it (F5). The controller can veto: then delete Task 1, `HoldCountdown` and the `holdExpiresAt` lines in Task 6, nothing else moves. Rebuilding the booking image is needed before the e2e (controller's action). |
| D8 | **No list endpoint** and no "my bookings" page in 4c. Resumption = the URL. | `GET /api/bookings?mine` (Java, paging, index, Pact, ADR); a local list of recent ids. | The flow works without it: the id comes with the 202. The cost: a user who loses the URL cannot find an old booking, and a booking made on another device is invisible (limits list). ADR 0008 defers the list; 4c does not need it to be correct. |
| D9 | **Session expiry**: any 401 from the booking calls goes through `useSessionGuard` (existing): local sign-out, the existing prompt, sign-in returns to the same path. `oidc-client-ts` defaults to `automaticSilentRenew = true` and the app does not turn it off (F13), so the 300 s token is probably renewed by refresh token (**not run**, inferred). A renewal replaces `user`, which changes `load` in `EventDetailPage` and makes it return its loading state for a moment. Therefore **selection, test mode and the create hook live in `EventDetailPage` above its early returns**, and `BookingPanel` is controlled. If renewal fails the 401 path above applies, the selection is lost (limit) and the key survives. | Persist the selection in storage. | Reuse; a red test pins that a token refresh keeps the selection (Task 3). |
| D10 | **Unauthenticated**: nothing new; `Protected` already covers `/bookings/:id` and sends no request. A test pins that. | A second guard. | Subtract before add. |
| D11 | **Seat taken between snapshot and click** is a normal path, not an error: POST gives 202, the booking becomes `FAILED/SEAT_ALREADY_HELD` in about 0.3 s (F9); the page says so and links "Choose other seats". Before the click, `prune` (D5) handles it. | Treat as HTTP error (it is not one). | Measured behaviour. |
| D12 | **Double submit**: a synchronous `inFlight` ref blocks a second call in the same tick; the button is `disabled` and `aria-busy` while submitting; D2 makes a bypass harmless. | Disable only (state updates are async, two fast clicks both pass). | Cheapest strong guard, test-first (Task 4 teeth). |
| D13 | **Cancel confirmation** is inline (no `window.confirm`, no `<dialog>`: jsdom support is thin): "Cancel booking" opens a group "Cancel this booking? Your seats will be released." with "Keep booking" (**default focus**) and "Yes, cancel booking". Offered only in PENDING and PAYMENT_PENDING (CONFIRMING and CONFIRMED give 409, F8). A 409 refreshes the feed and shows the real state. | Cancel without asking. | Irreversible-looking action; the server already blocks the unsafe states. |
| D14 | **Language (controller override of the first draft): every new user-visible string is VIETNAMESE**, like every existing string of the app ("Đăng nhập", "Đang giữ", "Ghế A:1:1"), and lives in `web/src/booking/text.ts` (one module, so a later i18n pass touches one file). The English strings in the two UI-contract tables below are the MEANING: the implementer writes natural Vietnamese for each (keep codes such as `SEAT_ALREADY_HELD`, ids, seat keys, token names and money format untranslated; tests and e2e assert the Vietnamese strings by importing them from `text.ts` where possible, never by duplicating literals). Existing strings and tests stay untouched. | English strings (first draft; makes a mixed-language UI); translate the old strings now (rewrites 6 files of tests). | One language per screen: the app is Vietnamese; the user who owns it is Vietnamese. Cost: recruiters who do not read Vietnamese see Vietnamese labels; the README and the screenshots captions carry the English explanation. |
| D15 | **e2e runs only by hand against the live stack** (no stack in CI; `web.yml` stays as is); `workers: 1`; the spec's `beforeAll` runs `../scripts/demo-inventory.sh` like `events.spec.ts` (it resets that event's seats, and also un-sells the seat each happy-path run sells); seats are chosen as the **last available seat in the DOM** (never A:1:1 to A:1:4). | Run in CI (needs Compose); unique seats forever (inventory runs out). | F2, F12. |
| D16 | **Evidence images (controller override): exactly 3 PNGs in the EXISTING `docs/evidence/`** (next to `phase2-event-detail.png` and `phase3-seat-status.png`), named `phase4c-*.png`, each under 200 KB, written only when `E2E_SCREENSHOTS=1` so normal runs do not dirty tracked files. | A new `docs/evidence/` directory (first draft). | One place for evidence images. |
| D17 | **No new dependency** (no axe-core, zod, react-query): `web/package.json` and the lock file must not change (gate in Task 8). Accessibility proof = Testing Library role queries and keyboard tests, which is weaker than axe: stated in the limits. | Add `jest-axe` (disk is 99 % full, new transitive packages). | Constraint from the brief. |
| D18 | **Money** is shown from the server only (`amountMinor` and `currency` after creation via `Intl.NumberFormat("en-US", {style:"currency"})`). Before creation the panel shows no price (the unit price is server config, not exposed). | Hard-code 25.00. | One source of truth. |

## Task 1 – Lộ `holdExpiresAt` trong view booking (2026-12-27, JDK 25.0.5.1, nhánh feat/phase4c-ui)

Lệnh Maven chạy qua `bash /tmp/tp-4b2/bg.sh <tên> ...` (nền, `ctx_execute` với `background: true`), log ở `/tmp/tp-4b2/<tên>.log`.

### Test đỏ trước (measured, `t4c1-red`)

`-pl services/booking -am test -Dtest=CreateBookingTest,AccessTest,BookingViewTest -Dsurefire.failIfNoSpecifiedTests=false` ra `exit=1`, `Tests run: 17, Failures: 3, Errors: 0` (AccessTest 9, BookingViewTest 1, CreateBookingTest 7). Ba lỗi đều vì view chưa có khóa:

- `CreateBookingTest.createReturns202WithLocationAndAPendingView:46`: tập khóa có `holdExpiresAt` nhưng view chỉ có mười khóa.
- `AccessTest.theOwnerReadsHerBooking:33`: cùng lý do (xem "Lệch" mục 1).
- `BookingViewTest.holdExpiresAtIsNullInPendingAndCarriesTheStoredInstantAfterTheHold:23` ([the key is present even before the hold]): đỏ ở `has("holdExpiresAt")`, tức khóa vắng, không phải NPE.

### Xanh (measured, `t4c1-green`)

Sau khi thêm `Instant holdExpiresAt` sau `failureCode` và truyền `b.holdExpiresAt()` trong `of`: cùng lệnh ra `exit=0`, `Tests run: 17, Failures: 0` (AccessTest 9, BookingViewTest 1, CreateBookingTest 7), BUILD SUCCESS.

### Teeth (measured)

Mutation: truyền `null` thay cho `b.holdExpiresAt()` trong `BookingView.of` (bản xanh đã `git add` trước, để `git diff` so với index).

- Lần 1 (`t4c1-teeth`): `BookingViewTest` đỏ nhưng là **Error**, không phải Failure: `DateTimeParseException: Text '' could not be parsed at index 0` ở `Instant.parse` (`BookingViewTest.java:31`). Lý do: `asString()` của `NullNode` trả chuỗi rỗng ở Jackson 3. Đỏ đúng chỗ nhưng thông báo không nói gì về nguyên nhân.
- Sửa test: thêm `assertThat(paying.get("holdExpiresAt").isNull()).as("the stored instant is not hidden").isFalse()` trước `Instant.parse`. Lần 2 (`t4c1-teeth2`, cùng mutation): `Tests run: 1, Failures: 1, Errors: 0`, `AssertionFailedError [the stored instant is not hidden] Expecting value to be false but was true` ở `BookingViewTest.java:31`.
- Khôi phục `BookingView.java`; `git diff -- services/booking/src/main/java/dev/ticketpool/booking/web/BookingView.java` rỗng (measured). Bản test đã sửa chạy xanh trong lần `verify` đầy đủ dưới đây.

### Số đo toàn module (measured, `bash /tmp/tp-4b2/bg.sh t4c1 -pl services/booking -am verify`)

```
exit=0
Tests run: 62, Failures: 0, Errors: 0, Skipped: 0    libs/messaging
Tests run: 546, Failures: 0, Errors: 0, Skipped: 0   booking
BUILD SUCCESS
```

- booking 546 = 545 của README (read-in-repo, không chạy trước khi sửa trong cây này) cộng một phương thức `BookingViewTest` (inferred từ số học; không có lần chạy nền trước thay đổi để đối chiếu). messaging 62 như kỳ vọng.
- `Total time:  03:05 min` (messaging 01:21, booking 01:44); log 209299 byte. Dòng log dài nhất (`awk`): `t4c1` 639, `t4c1-red` 312, `t4c1-green` 310, `t4c1-teeth` 341, `t4c1-teeth2` 341 ký tự; giới hạn 100000.
- Sau `verify`, `git status` hiện `pacts/booking-payment.json` và `pacts/booking-seat-inventory.json` bị sửa: `git diff --stat -- pacts` rỗng (không đổi nội dung), `git ls-files --eol` ghi `w/mixed` (CRLF lẫn LF, do pact-jvm ghi trên Windows; `.gitattributes` ép `eol=lf`). Đã `git checkout --` hai tệp đó; không đưa vào commit. Hai lệnh `mvn ... verify` của các task sau (Task 6, 8) sẽ lặp lại hiện tượng này trên máy Windows; kiểm `git status --porcelain -- pacts` của CI chạy Linux không thấy nó (inferred).

### Lệch so với kế hoạch (Task 1)

1. **Khóa thứ hai cần sửa.** Kế hoạch chỉ nêu `CreateBookingTest`, nhưng `AccessTest.theOwnerReadsHerBooking` (dòng 33) cũng ghim đúng mười khóa của view (measured: `grep -rn '"amountMinor"'` trong `services/booking/src` ra hai danh sách khóa, ở `AccessTest` dòng 33 và `CreateBookingTest` dòng 46; đỏ ở lần chạy `t4c1-red`). Không sửa thì `verify` của module đỏ. Thêm `"holdExpiresAt"` sau `"failureCode"` ở cả hai (cùng vị trí với record component).
2. **`BookingViewTest` mở rộng `BookingRestTest`**, không phải `BookingIntegrationTest` kèm bản sao helper như kế hoạch viết. `BookingRestTest` đã có MockMvc, bộ token alice/bob/olivia/admin và `read`, `json`; `AccessTest` và `CreateBookingTest` cũng kế thừa nó. Sao chép helper sẽ nhân đôi mã, và có thể tạo thêm một context Spring khi cấu hình test khác nhau (inferred; không đo), trong khi lớp cha chung giữ một context cho các lớp con (comment ở `BookingRestTest`, read-in-repo). Hiện chín lớp test kế thừa `BookingRestTest` (measured, `grep -ln "extends BookingRestTest"`, kể cả `BookingViewTest`).
3. **Lệnh có `-am`.** Kế hoạch viết `mvn -B -pl services/booking test -Dtest=...` (không `-am`), nên booking sẽ phụ thuộc vào `libs/messaging` có sẵn trong `~/.m2`. Task 1 của ADR 0010 chạy `-pl services/booking -am test` (đọc ADR 0010); Task 0 của ADR 0010 liệt kê module tường minh, không `-am`. Ở đây dùng `-am` để không phụ thuộc bản `libs/messaging` đã cài trong `~/.m2` (inferred; không đo thử bản không `-am`). Lệnh thứ hai của kế hoạch (`-am test`) được thay bằng `-am verify` theo chỉ thị của người điều phối.
4. **Test mạnh hơn bản kế hoạch mô tả**: thêm khẳng định `isNull()` là false trước khi parse (xem Teeth, lần 1). Seed PENDING và PAYMENT_PENDING đều có `deadline(SOON)` như `CancelTest`.

### Lỗi và chỗ lệch của kế hoạch, chỉ báo cáo (không sửa kế hoạch)

- Kế hoạch dòng 259 và 272 (Task 7, Task 8) kiểm `docs/images`; D16 đặt ảnh ở `docs/evidence`. Cổng ở Task 8 như đã viết sẽ nhìn nhầm thư mục.
- Kế hoạch dòng 124: "11 fields of F5 plus `holdExpiresAt`" đọc được là mười hai; F5 có mười khóa, cộng `holdExpiresAt` là mười một.
- Hai chỗ nói về hiện tại đã cũ sau Task 1: `README.md` dòng 68 (booking 545, tổng 857; booking giờ có 546, measured) và `docs/architecture/phase-4b2-booking.md` dòng 30 (danh sách mười khóa của view). Task 8 sửa `README.md` nhưng không nêu `phase-4b2-booking.md` trong danh sách tệp (kế hoạch dòng 144 và 265), nên **không task nào sở hữu dòng 30**; người điều phối cần giao. Dòng 135 của `phase-4b2-booking.md` (booking 545, tổng 857) ghi kết quả chạy cuối của phase 4b-2, đúng với thời điểm đó, không phải lỗi.
- Cổng cuối của Task 8 (kế hoạch dòng 270) ghi `mvn -B -pl services/booking -am test`; Task 6 cũng đổi Java (kế hoạch nói thế), nên số test booking của Task 8 phải đối chiếu với 546 cộng phần của Task 6.

### Chưa kiểm và ghi chú cho task sau (Task 1)

- **Stack đang chạy chưa phản ánh thay đổi:** container `booking` vẫn chạy image cũ, nên `holdExpiresAt` mới chỉ thấy qua MockMvc (measured trong `BookingViewTest`), chưa qua gateway. Người điều phối dựng lại image trước e2e của Task 7 (D7).
- **Không có số đo trước thay đổi** cho booking: 545 lấy từ README, nên "546 = 545 + 1" là inferred.
- **Cho Task 2 và Task 6 (inferred từ `Saga.java` và `coalesce` trong `BookingRepository.apply`, đọc mã, không chạy):** `hold_expires_at` giữ nguyên sau khi giữ ghế xong, kể cả ở REFUNDING, CONFIRMED, CANCELLED; nên fixture của các trạng thái đó mang một instant, và `null` chỉ khi việc giữ ghế chưa từng thành công (PENDING, hoặc FAILED vì HOLD_TIMEOUT, SEAT_ALREADY_HELD...). Fixture đo ở F7 đến F9 của kế hoạch không có khóa này vì chụp trước Task 1.
- **Cho Task 6 và 8:** trên Windows, `mvn verify` để lại `pacts/booking-payment.json` và `pacts/booking-seat-inventory.json` ở trạng thái modified (chỉ khác kết thúc dòng); khôi phục bằng `git checkout --` trước khi commit.


## Task 2 – Client API, kiểu dữ liệu wire, ánh xạ lỗi (2026-12-27, nhánh feat/phase4c-ui)

Lệnh chạy trong `web/`; log nằm ngoài repo (thư mục scratchpad của phiên).

### Đỏ trước (measured, `npx vitest run src/api src/booking`)

`exit=1`, `Test Files 2 failed | 1 passed (3)`, `Tests 2 passed (2)`. Hai tệp đỏ vì **import không phân giải được** (`./bookingErrors`, `../booking/text`, `../booking/paymentModes`, `./booking` chưa có), không vì khẳng định sai; tệp xanh duy nhất là `errors.test.ts` có sẵn (2 test). Đúng như kế hoạch: module thiếu là một lỗi import đỏ.

### Xanh (measured)

- `npx vitest run src/api src/booking`: `exit=0`, 3 files, **39 tests** (`errors.test.ts` 2, `booking.test.ts` 16, `bookingErrors.test.ts` 21).
- `npm run typecheck`, `npm run lint`: exit 0. `npm test`: exit 0, **10 files, 69 tests** (32 cũ + 37 mới; tám tệp test cũ không sửa). `npm run test:pact`: exit 0, 1 file, 4 tests; `git status --porcelain -- pacts` rỗng sau đó. `npm run build`: exit 0, 114 modules, JS 332.63 kB (gzip 101.10 kB), tăng 0.34 kB so với baseline 332.29 kB; số module không đổi vì chưa có component nào import module mới.
- `git status`: không có thay đổi ở `web/package.json`, `web/package-lock.json`, `pacts/` (measured).

### Teeth (measured)

Các tệp xanh đã `git add` trước, nên `git diff` so với index có nghĩa.

1. Bỏ header `Idempotency-Key` trong `booking.ts` (`create`): `booking.test.ts` ra `1 failed | 15 passed`; test đỏ là "sends POST /api/bookings with Authorization, Content-Type, the Idempotency-Key and exactly the body", `toEqual` thiếu khóa `Idempotency-Key`. Khôi phục bằng `git checkout --`; `git diff` của tệp rỗng.
2. `keepKey: false` cho 5xx trong `bookingErrors.ts`: `bookingErrors.test.ts` ra `7 failed | 14 passed` (sáu dòng bảng 500, 502, 503 x3, 504 và "keeps the key for every outcome in which the server may have seen the request"). Khôi phục; `git diff` rỗng.

Cả hai mutation làm đỏ đúng test mà kế hoạch nêu.

### Lệch so với kế hoạch (Task 2)

1. **`text.ts` có thêm nhãn chế độ thanh toán.** Kế hoạch ghi "problem texts only" cho Task 2, nhưng `paymentModes.ts` cần năm nhãn và D14 bắt mọi chuỗi đi qua `text.ts`. Năm nhãn (`paymentModeLabels`) nằm trong `text.ts` ngay từ Task 2; `paymentModes.ts` chỉ ghép token với nhãn. Chuỗi còn lại của bảng "Panel and control strings" thuộc các task sau.
2. **Ánh xạ lỗi theo mã trạng thái, không xét `code`.** Bảng HTTP của kế hoạch ghi mã nghiệp vụ (`INVALID_BOOKING_REQUEST`, `BOOKING_NOT_FOUND`, `BOOKING_NOT_CANCELLABLE`, `IDEMPOTENCY_KEY_REUSED`); `toBookingProblem` chỉ nhìn `status` (400, 404, 409, 422, 401, 403, 5xx). Lý do: theo F10 mỗi mã trạng thái của booking đi với đúng một mã nghiệp vụ, và một 404 từ gateway (không có body) vẫn là "không tìm thấy" trên đường load. Test truyền cả `code` thật (inferred: chưa có test nào cho một mã lạ đi cùng status quen).
3. **`keepKey` ở các dòng "n/a" (404, 409) là `true`**, vì kiểu `BookingProblem.keepKey` là boolean và không đổi khóa là lựa chọn không bao giờ tạo thêm một booking. 401 cũng `true` theo bảng.
4. **Mâu thuẫn trong kế hoạch, đã theo bảng HTTP.** D2(c) chỉ xoay khóa khi 400 hoặc 422; bảng HTTP còn xoay khóa ở 415 và mọi 4xx khác. `toBookingProblem` theo bảng (400, 415, 422 và 4xx khác đều `keepKey: false`). Task 4 (`useCreateBooking`) nên đọc `keepKey` chứ không đoán lại từ D2.
5. **Mọi lỗi không phải `ApiError` đều là `network` với `keepKey: true`**, không riêng `TypeError`: một 202 mà body không parse được (`SyntaxError`) vẫn là kết quả không rõ.
6. **Fixture.** Các dòng wire F7, F8, F10 được chép nguyên, thêm khóa `holdExpiresAt` bằng tay theo ghi chú của người điều phối: `null` ở PENDING, một thời điểm ISO ở PAYMENT_PENDING và REFUNDING. Giá trị `2026-12-27T04:08:19.612345Z` do tôi đặt (khoảng `createdAt` + 10 phút), **inferred, không đo trên dây**; thứ tự khóa theo record Java. Body 400 do tôi ghép từ mô tả F10 (`detail`, `status`, `title`, `code`), không chép từ một lần đo.
7. **Test thêm ngoài danh sách của kế hoạch** (cùng các tệp được phép): body gửi đi chỉ có ba trường dù đối số có thêm trường; `Date` thiếu hoặc không đọc được cho `serverTimeMs: null`; `receivedAtMs` bằng đồng hồ client lúc nhận; `baseUrl`; 5xx với body HTML cho `body: null`; `PAYMENT_TEST_MODES` đúng năm token theo thứ tự, `test_ok` mặc định (tên token đối chiếu với `PaymentDecision.java`, read-in-repo). Không có tệp test mới ngoài hai tệp kế hoạch nêu.
8. `apiRequest` gửi `method: 'GET'` và `body: undefined` cho GET; header giữ nguyên `Authorization` và `Accept`. Pact consumer của event-catalog vẫn xanh và sinh lại tệp pact giống từng byte (measured, `git status` rỗng).

### Chưa kiểm (Task 2)

- Mọi thứ ở trên chạy với `fetch` giả. Việc `Date` đọc được qua proxy Vite là F3 của kế hoạch (measured ở đó), tôi không đo lại.
- Nhãn tiếng Việt do tôi viết; chưa ai đọc lại.

## Task 3 – Chọn ghế: reducer, SeatMap thao tác được bằng bàn phím, SelectionSummary (2026-12-27, nhánh feat/phase4c-ui)

Lệnh chạy trong `web/`; log nằm ngoài repo (thư mục scratchpad của phiên).

### Đỏ trước (measured)

Các chuỗi `selectionText` được thêm vào `text.ts` **trước** hai lần chạy đỏ (chỉ là dữ liệu, không có hành vi), để test đỏ vì lý do nêu trong kế hoạch chứ không vì import `undefined`.

1. `npx vitest run src/booking/seatSelection.test.ts src/booking/SelectionSummary.test.tsx src/components/SeatMap.test.tsx`: `exit=1`, `Test Files 3 failed (3)`, `Tests 6 failed | 6 passed (12)`. `seatSelection.test.ts` và `SelectionSummary.test.tsx` đỏ vì **import `./seatSelection` không phân giải được** (module thiếu). `SeatMap.test.tsx`: 6 trong 7 case mới đỏ vì ghế vẫn là `span` (không có role button). Case thứ bảy, "without onToggle no seat is a button", **xanh ngay từ đầu**: nó là chốt chặn hồi quy chứ không phải test đỏ-trước. Năm test cũ của tệp (4 `SeatMap` + 1 `seatKey`) vẫn xanh; cộng chốt chặn mới kể trên là sáu test xanh.
2. `npx vitest run src/pages/EventDetailPage.test.tsx`: `Tests 5 failed | 7 passed (12)`. Cả năm case mới đỏ vì `Unable to find an accessible element with the role "button" and name "Ghế A:1:1"` (trang chưa có trạng thái chọn, ghế là span).

### Xanh (measured)

- Lần chạy đầu sau khi cài đặt, **chưa có** effect xóa lựa chọn khi đổi `id` (`t4c3-green1`): `Tests 2 failed | 69 passed (71)`. (a) `does not carry the selection over to another event` đỏ đúng như dự kiến (`aria-pressed` vẫn `true` ở sự kiện `e2`): đây là bằng chứng test này có răng. (b) Test ngẫu nhiên `200 seeded random toggles…` đỏ ở `refusals > 0` (0 lần từ chối): bước đi ngẫu nhiên đều trên 10 ghế chỉ chạm 8 ghế mà không có lần từ chối nào. Lỗi nằm ở test, không ở reducer; đã sửa test (75 phần trăm bước chọn ghế chưa chọn, nhóm 12 ghế; mô phỏng trong REPL trước khi sửa cho 8 ghế tối đa và 126 lần từ chối, và test khẳng định `mostSeats === 8` và `refusals > 0`).
- Sau khi thêm effect `dispatch({ type: 'clear' })` theo `[id]`: `npx vitest run src/booking src/components src/pages`: 9 files, **71 tests** xanh.
- `npm run typecheck` và `npm run lint`: exit 0. `npm test`: exit 0, **12 files, 96 tests** (69 sau Task 2 cộng 27 mới: `seatSelection` 9, `SelectionSummary` 6, `SeatMap` 7, `EventDetailPage` 5). Các test cũ không bị sửa; ở `EventDetailPage.test.tsx` và `SeatMap.test.tsx` chỉ thêm import và một khối `describe` ở cuối.
- `npm run build`: exit 0, JS 334.40 kB (gzip 101.74 kB), CSS 0.96 kB. `npm run test:pact`: 1 file, 4 tests xanh. `git status`: không đổi `web/package.json`, `web/package-lock.json`, `pacts/`.

### Teeth (measured)

Các tệp xanh đã `git add` trước; sau mỗi mutation `git checkout --` tệp và `git diff` của nó rỗng.

| Mutation | Kết quả | Test đỏ |
|---|---|---|
| `MAX_SEATS = 9` (`seatSelection.ts`), chạy `src/booking src/pages` | `8 failed, 46 passed (54)` | có "the ninth seat is refused with a limit notice and nothing else changes"; còn "a successful toggle…", "200 seeded random toggles…", hai test `SelectionSummary` và ba test của trang (vì `counter(2, 8)` khác "2/9") |
| bỏ `disabled` cho ghế sold (`SeatMap.tsx`) | `1 failed, 34 passed (35)` | đúng "held, sold and unknown seats are disabled and never call onToggle" |
| xóa dòng `dispatch({ type: 'prune', … })` (`EventDetailPage.tsx`) | `2 failed, 16 passed (18)` | "a selected seat that turns held in the next poll is removed and announced" và "keeps the lost notice through the next poll that changes nothing" |
| (thêm) xóa effect `clear` theo `[id]` | `1 failed, 17 passed (18)` | "does not carry the selection over to another event" |
| (thêm) effect `clear` theo `[id, token]` (mô phỏng mất lựa chọn khi làm mới token) | `1 failed, 17 passed (18)` | "a token refresh while 2 seats are selected keeps the selection" |

Cả ba mutation của kế hoạch làm đỏ đúng test được nêu. Hai mutation thêm là để chứng minh hai test không có trong danh sách teeth cũng có răng. Test token refresh được kiểm bằng mutation "xóa theo token", **không** bằng mutation mà kế hoạch mô tả ("đặt state vào phần mà nhánh loading thay thế"): mutation đó cần tách thành component con, tôi không làm.

### Kiểm tra trên trình duyệt thật (measured, không commit)

Một spec Playwright tạm (`web/e2e/tmp-task3-check.spec.ts`, đã xóa; `git status` sạch) chạy hai lần với stack đang chạy, đăng nhập alice, chỉ đọc (không chạy script nào, không gửi booking nào; task này chưa có POST nào). Đo được: 208 `[data-seat]`; số nút ghế trống là 207 và **chỉ một** ghế không trống tồn tại (C:4:13, sold, nút `disabled`), không có ghế held, nên kiểm "held và sold đều `disabled`" ở trình duyệt chỉ chạm một ghế sold; held và unknown chỉ được test jsdom kiểm; ghế đo 18x18 px ở ghế trống đầu tiên (chưa chọn) và ở ghế trống cuối cùng (đã chọn), hai ghế khác nhau, nên nút không phình ra khi chọn (inferred từ hai phép đo, không phải cùng một ghế); Space chọn, Enter bỏ chọn, Space chọn lại, với focus đặt bằng `element.focus()` rồi gửi phím (Tab chưa được thử ở trình duyệt, chỉ ở jsdom); sau đó `:focus-visible` đúng và viền `solid 3px`; vùng `role=status` ẩn đo được 1x1 px; "2/8" xuất hiện trong đúng một `role=status`. Ảnh chụp `main` tôi xem (nằm ngoài repo, không commit): hai ghế chọn xanh đậm có dấu tích, bộ đếm hiển thị "Đã chọn 2/8 ghế" và danh sách "C:4:16 C:4:15" theo thứ tự bấm. Lần chạy đầu gộp với 5 test e2e có sẵn của `events.spec.ts` (trừ "treating an expired hold"): `6 passed (7.3 s)`, kể cả spec tạm.


### Lệch so với kế hoạch (Task 3)

1. **Xóa lựa chọn khi đổi sự kiện (thêm, không có trong kế hoạch).** `EventDetailPage` không unmount khi `/events/e1` đổi sang `/events/e2` và hai sự kiện đều có ghế `A:1:1`; không xóa thì lựa chọn của e1 sang e2, và Task 5 sẽ gửi `eventId` của e2 với ghế của e1. Thêm effect `clear` theo `id` (chỉ `id`, không theo token hay `load`) cùng một test đỏ-trước (xem "Xanh").
2. **`SelectionSummary` có thêm bản sao nhìn thấy được.** Kế hoạch ghi bộ đếm và thông báo chỉ nằm trong vùng `role="status"` ẩn bằng `.visually-hidden` cộng danh sách ghế nhìn thấy. Như vậy người sáng mắt không thấy gì khi bấm ghế thứ chín hoặc khi một ghế bị loại. Tôi thêm một `<p aria-hidden="true">` cùng nội dung (kiểm bằng test). Hệ quả: chuỗi đếm có **hai** nơi trong DOM nên mọi truy vấn phải qua `getByRole('status')` (Testing Library) hoặc `getByRole` tương đương ở Playwright; `getByText` sẽ khớp hai phần tử và vi phạm strict mode. Task 5 và Task 7 cần biết điều này; nếu Task 5 hiển thị bộ đếm trong panel thì nên gộp lại thành một nơi.
3. **Cách hiểu của reducer** (kế hoạch không nói): một lần bấm thành công xóa thông báo; bấm ghế thứ chín khi đã có thông báo `limit` trả về cùng đối tượng; `prune` không loại ghế nào trả về cùng đối tượng **kể cả thông báo `lost` cũ** (nếu không, lần poll 5 s kế tiếp xóa mất thông báo); một `prune` loại thêm ghế thay thông báo cũ.
4. **Ghế không trống là `disabled` kể cả đang được chọn**, nên trong khoảnh khắc giữa snapshot mới và effect prune người dùng không bỏ chọn được; prune chạy ngay sau lần commit đó (inferred; test chỉ kiểm kết quả cuối).
5. `aria-pressed` có trên mọi nút ghế, kể cả nút `disabled` (`false`); kế hoạch chỉ nói ghế trống.
6. `text.ts`: các chuỗi có tham số (`counter`, `limit`, `lost`) là hàm trả về template literal, nên "không có logic" chỉ đúng tới mức nối chuỗi. Tiếng Việt không có số nhiều nên chỉ có một chuỗi `lost` (nối danh sách ghế bằng dấu phẩy ở `SelectionSummary`).
7. Test token refresh lấy callback bằng `vi.mocked(userManager.events.addUserLoaded).mock.calls.at(-1)`; mock của tệp không đổi. Test giữ một phản hồi event/layout lơ lửng để khẳng định thấy "Đang tải…" trước khi nhả (nếu không test có thể xanh mà không đi qua nhánh loading của D9).
8. Phần "tạm dừng prune khi đang gửi" (D5, D2) chưa làm: trạng thái đó thuộc Task 4 và 5.
9. Kế hoạch ghi Task 3 sửa `index.css`: tôi thêm `.visually-hidden`, kiểu ghế `button`, ghế chọn (nền xanh, viền trong và dấu tích để không chỉ dựa vào màu), `:focus-visible`, `.selection-list`.

### Chưa kiểm (Task 3)

- Không dùng trình đọc màn hình: việc "announced" chỉ được kiểm ở mức nội dung văn bản của phần tử `role=status` trong jsdom.
- 207 điểm dừng Tab (D5 đã ghi); không đo chi phí hay thử trình đọc màn hình.
- Phông của dấu tích U+2713 trên nền tảng khác Chromium trên Windows (guess); độ tương phản vòng focus không đo.
- Làm mới token thật qua `oidc-client-ts` (D9): test mô phỏng sự kiện `userLoaded` bằng mock, không chạy gia hạn thật.

## Task 4 – Logic luồng đặt chỗ: presenter, kho khóa idempotency, đếm ngược, hook polling (2026-12-27, nhánh feat/phase4c-ui)

Lệnh chạy trong `web/`; log nằm ngoài repo (thư mục scratchpad của phiên). Không chạy Maven, Docker hay script nào; không đụng `pacts/`, `web/package.json`, `web/package-lock.json` (measured: `git status --porcelain` rỗng cho ba đường dẫn này sau `npm run test:pact`).

### Đỏ trước (measured)

Các chuỗi mới của `text.ts` và `fixtures.ts` (chỉ là dữ liệu) được viết **trước** các lần chạy đỏ, như ở Task 3, để test đỏ vì module thiếu chứ không vì `undefined`.

1. Bốn module thuần (`npx vitest run src/booking`): `Test Files 4 failed | 3 passed (7)`, `Tests 36 passed`. Bốn tệp đỏ vì **import không phân giải được** (`./presentBooking`, `./pollInterval`, `./countdown`, `./idempotencyKeys`); ba tệp xanh là các tệp cũ của Task 2 và 3 (36 test).
2. `usePolling` (`npx vitest run src/hooks`): `Tests 8 failed | 8 passed (16)`. Đỏ vì đúng lý do kế hoạch nêu: `stopWhen` bị bỏ qua (hai test nhận `'after'` thay vì `'done'`/`'one'`), `result.current.refresh is not a function` (bốn test), và đổi `intervalMs` còn tải ngay (2 lần gọi thay vì 1; 9 lần thay vì 1 ở test "after a stop"). Test thứ chín mới, "a new key resumes polling after a stop", **xanh ngay từ đầu**: chốt chặn hồi quy chứ không phải test đỏ-trước. Bảy test cũ không sửa.
3. Ba hook: `useBookingFeed.test.tsx`, `useCreateBooking.test.tsx`, `useCancelBooking.test.tsx` đỏ vì import module thiếu (`Test Files 3 failed (3)`, `Tests no tests`).

4. Sửa `reset()` (sau khi người rà soát chỉ ra lỗ hổng): năm test mới thay test "is ignored while a request is running". Lần chạy đỏ đầu cả năm treo 5 s vì hàm trợ giúp của test trả về chính promise đang chờ (`await` trên nó đợi yêu cầu xong); sau khi sửa hàm trợ giúp: `Tests 6 failed | 34 passed (40)` với các lý do `expected { status: 'submitting' } to deeply equal { status: 'idle' }`, `expected '/bookings/late' to be '/'`, `expected { status: 'failed', … } to deeply equal { status: 'idle' }`, một test treo vì POST thứ hai không bao giờ kết thúc, và test "does not navigate away…" cũ đỏ theo (collateral của `act` còn treo, inferred; xanh lại sau khi cài đặt). Sau khi cài đặt: `Tests 40 passed (40)`.

### Xanh (measured)

- Module thuần: lần chạy đầu `1 failed | 135 passed (136)`: lỗi nằm ở **test** (`counter()` của kho thứ hai lại phát `key-1` nên "khóa mới" trùng khóa cũ); sửa test để kho thứ hai phát `'drawn-after-reload'`; sau đó `7 files, 136 tests` xanh.
- `usePolling` sau khi tách hai effect: `src/hooks src/pages`: 4 files, 34 tests xanh.
- Ba hook, lần chạy đầu: `6 failed | 207 passed (213)`, toàn lỗi ở **test**: (a) năm test của `useCancelBooking` đỏ vì `beforeEach(() => cancelCall.mockReset())` trả về chính hàm mock, mà vitest coi giá trị trả về của `beforeEach` là hàm dọn dẹp và gọi nó sau test (kết quả: lỗi bị từ chối của mock hiện ra như lỗi của test, và một test treo 10 s ở `HookTimeoutError`); sửa bằng thân hàm có ngoặc nhọn. (b) một test `pruningSuspended` có một `mockImplementationOnce` thừa trong hàng đợi. Cùng lần đó oxlint cảnh báo `react(purity)` vì `Date.now()` trong render của `useBookingFeed`; sửa mã (xem Lệch 4).
- Cuối: `npm test` **19 files, 270 tests** (từ 12 files, 96 tests: thêm 7 tệp, 174 test). Theo tệp (measured, JSON reporter của lần chạy trước khi sửa `reset()`; `useCreateBooking` đo lại sau đó): `presentBooking` 61, `useCreateBooking` 40, `idempotencyKeys` 23, `useBookingFeed` 18, `countdown` 14, `useCancelBooking` 7, `pollInterval` 2, `usePolling` 16 (từ 7), `api/booking` 16 (không đổi). `npm run typecheck` và `npm run lint` exit 0, oxlint không in cảnh báo. `npm run build`: 117 modules, JS 334.60 kB (gzip 101.81 kB; Task 3 là 334.40 kB), CSS 0.96 kB. `npm run test:pact`: 1 file, 4 tests.
- Log và cảnh báo: lần đầu tôi grep log của reporter JSON và viết "0 cảnh báo": phép đo đó **vô nghĩa**, vì vitest 5 ẩn console của test xanh ở chế độ mặc định (một test thăm dò `console.error('PROBE_CONSOLE_ERROR')` không in gì khi chạy mặc định, và in `stderr | src/booking/tmpprobe.test.ts > probe` kèm dòng đó khi chạy `--silent=false`; đã xóa test thăm dò). Đo lại bằng `npx vitest run --silent=false` (toàn bộ): 19 files, 270 tests, exit 0; **0 khối `stdout |`/`stderr |`**, 0 dòng khớp `stderr`, `stdout`, `console.`, `act(`, `not wrapped in act`, `warning:`, `unhandled` hay `Error:` (measured); dòng dài nhất của log đó **131** ký tự (giới hạn 100000; không chạy Maven nên không có số Java).

### Teeth (measured)

Các tệp xanh đã `git add` trước. Mỗi mutation: sửa một dòng, chạy các tệp test nêu, `git checkout -- <tệp>`, `git diff -- <tệp>` rỗng (đã kiểm sau từng mutation). **Mọi mutation đều làm đỏ test có tên** (hàng 24 và 25 làm đỏ `tsc`, không phải vitest); không có mutation nào xanh. Tổng: 29 hàng (1 đến 22, 23a đến 23e, 24, 25).

| # | Mutation | Test đỏ |
|---|---|---|
| 1 | bỏ `if (inFlight.current) return` ở `useCreateBooking` (kế hoạch) | "two clicks in the same tick send one POST" (1 đỏ) |
| 2 | `forgetBooking` không làm gì (kế hoạch) | "forgetBooking(id) rotates the key of the draft that produced it" và 5 test khác (6 đỏ) |
| 3 | `canCancel: true` cho CONFIRMING (kế hoạch) | hàng "CONFIRMING" của bảng và "canCancel is true only for PENDING and PAYMENT_PENDING" (2 đỏ) |
| 4 | `usePolling` bỏ qua `stopWhen` (kế hoạch) | "polls every second and stops after CONFIRMED (no further fetch)" và 10 test khác (11 đỏ) |
| 5 | effect khóa phụ thuộc cả `intervalMs` (bản sao ngây thơ của một effect) | "a changed interval after a stop causes no fetch", "does not fetch twice when it opens a booking that is old and already terminal" và 4 test khác (6 đỏ) |
| 6 | kiểm tra "booking chết khi tạo" thêm CONFIRMED | "a replayed CONFIRMED is shown, not bought again" (1 đỏ) |
| 7 | `pruningSuspended` luôn false | test cờ và "forgets the failure and the frozen body" (2 đỏ) |
| 8 | tuổi booking của feed bỏ qua skew | "measures the age on the server clock…" (1 đỏ) |
| 9 | `delayed` tính từ `updatedAt` | "counts from createdAt, whatever updatedAt says" và "is false when createdAt cannot be read" (2 đỏ) |
| 10 | không xoay khóa khi `keepKey` false | "a 400/415/422/429 rotates the key" (4 đỏ) |
| 11 | không gửi lại khi 202 đã FAILED/EXPIRED/CANCELLED | ba test "a 202 that is already …", "resends at most once…", "remembers which booking the new key made…", "lets a click through again after a failed resend" (6 đỏ) |
| 12 | `setItem` ném lỗi mà không nhớ vào bộ nhớ | "keeps a stable key when only setItem throws (quota)" (1 đỏ) |
| 13 | bỏ `attach` | "after the booking ended FAILED and was forgotten, the same seats and token send a new key", "remembers which booking the new key made…", "does not navigate away from where the user went…" (3 đỏ) |
| 14 | cancel 409 không gọi `onDone` | "409 refreshes the feed and reports not-cancellable" (1 đỏ) |
| 15 | bỏ `inFlight` ở `useCancelBooking` | "posts cancel once, even for two calls in the same tick…" (1 đỏ) |
| 16 | điều hướng cả khi trang đã rời | "does not navigate away from where the user went, but still remembers the booking" (1 đỏ) |
| 17 | `pollIntervalMs` dùng `>` thay cho `>=` ở 60 s | "is 1000 until 60 s, 3000 until 600 s, then 10000" (1 đỏ) |
| 18 | `secondsLeft` bỏ qua skew | "uses the server clock…" và "is never negative and is 0 at expiry" (2 đỏ) |
| 19 | feed không gọi `useSessionGuard` | "a 401 drops the session" (1 đỏ) |
| 20 | `draftFingerprint` không sắp xếp ghế | "ignores the order of the seats…", "draws one key per draft", "seat order does not matter" (3 đỏ) |
| 21 | `useCreateBooking` không gọi `useSessionGuard` | "a 401 signs the session out and keeps the key" (1 đỏ) |
| 22 | `useCancelBooking` không gọi `useSessionGuard` | "a 401 signs the session out and carries the raw cause" (1 đỏ) |
| 23a | `finally` luôn nhả `inFlight` (bỏ `generation.current === mine`) | "a new submit goes out, and the old request settling does not release the guard of the new one" (+ "does not navigate away…", đỏ theo, inferred do `act` còn treo) (2 đỏ) |
| 23b | `current()` chỉ xét `mounted`, bỏ qua thế hệ | "a late 202 does not navigate…", "a late failure leaves the state idle…", "a late dead 202 sends no second POST", "a new submit goes out…", "does not navigate away…" (5 đỏ) |
| 23c | `reset()` không nhả `inFlight` | "a new submit goes out…" (1 đỏ) |
| 23d | gửi lại cả khi `reset()` đã chạy | "a late dead 202 sends no second POST" (+2 test sau, đỏ theo) (3 đỏ) |
| 23e | `reset()` giữ body đã đóng băng | "forgets the failure and the frozen body" (1 đỏ) |
| 24 | thêm trạng thái thứ chín `'EXPIRING'` vào `BookingState` (`npm run typecheck`, không phải vitest) | 3 lỗi TS: `presentBooking.test.ts(67,7)` (TS2741: bảng `Record<BookingState, Row[]>` thiếu `EXPIRING`), `presentBooking.ts(36,26)` (`isTerminal`, TS2345 `never`), `presentBooking.ts(119,26)` (`presentState`, TS2345 `never`) |
| 25 | thêm kết cục thứ tư `'REJECTED'` vào `BookingOutcome` (`npm run typecheck`) | 1 lỗi TS: `presentBooking.ts(68,26)` (`refunding`, TS2345 `never`) |

Mutation 23 gốc ("`reset()` không bỏ qua khi đang gửi") đã bị thay: nó ghim đúng hành vi sai (xem Lệch 1). Mutation 24 và 25 sửa `web/src/api/types.ts`, khôi phục bằng `git checkout`, `git diff` rỗng.

Số "đỏ" là số test thấy `×` trong output của lệnh vitest chỉ chạy các tệp liên quan, không phải toàn bộ bộ test.

### Lệch so với kế hoạch (Task 4)

1. **Cờ tạm dừng prune và `reset()` (bàn giao 2 của người điều phối).** `useCreateBooking` trả thêm `pruningSuspended` (true khi đang gửi, hoặc đã lỗi mà `keepKey` true; false khi rảnh, lỗi đã xoay khóa, hoặc thành công; có test cho cả năm trạng thái) và `reset()`. `reset()` không có trong kế hoạch: `EventDetailPage` không unmount giữa hai sự kiện (Task 3, lệch 1), nên một lần gửi lỗi của e1 sẽ ở lại e2, `retry()` gửi ghế của e1 và prune bị tạm dừng mãi. **`reset()` hủy hiệu lực của yêu cầu đang bay** thay vì bỏ qua nó (bản đầu của tôi bỏ qua `reset()` khi đang gửi: sai, vì một 202 muộn sẽ kéo người dùng từ e2 sang `/bookings/{id}`, một lỗi mạng muộn sẽ để e2 ở trạng thái `failed` với body của e1, và không ai gọi `reset()` lần nữa). Cách làm: mỗi lần gửi lấy một thế hệ (`generation`); `reset()` tăng thế hệ, nhả `inFlight`, xóa body đóng băng và về `idle`; kết quả muộn vẫn `attach` hoặc `forget` khóa nhưng chỉ `setState` và `navigate` khi còn là thế hệ hiện tại và hook còn mounted; một 202 "chết" muộn không kích hoạt POST thứ hai; `finally` của yêu cầu cũ không nhả `inFlight` của yêu cầu mới. Năm test thay test "bỏ qua" cũ (mutation 23a đến 23e). **Task 5 phải gọi `reset()` khi `id` đổi** (cùng chỗ với effect `clear`) và đưa cờ vào deps của effect prune: `useEffect(() => { if (available && !pruningSuspended) dispatch({ type: 'prune', available }); }, [available, pruningSuspended])`, để prune chạy với snapshot mới nhất ngay khi hết tạm dừng. Task 4 không sửa `EventDetailPage` nên chưa nối dây (kế hoạch cấm).
2. **`keepKey` đọc từ `toBookingProblem` (bàn giao 1).** Bảng HTTP xoay khóa ở 400, 415, 422, mọi 4xx khác; giữ khóa ở mạng, 5xx, 401, 403. Test dùng `it.each` cho 400, 415, 422, 429 (xoay) và 500, 502, 503, 504 (giữ). D2(c) chỉ nêu 400 và 422; theo bảng như Task 2 lệch 4. Thêm trường hợp thứ ba theo D2(b): 202 mà body đã FAILED, EXPIRED hoặc CANCELLED.
3. **Quy tắc "booking chết" chỉ gồm FAILED, EXPIRED, CANCELLED, không dùng `isTerminal`.** Dùng `isTerminal` sẽ gồm CONFIRMED: một lần phát lại booking đã CONFIRMED sẽ xoay khóa và mua lần hai (mutation 6 chứng minh test bắt được). Phát lại PENDING, PAYMENT_PENDING, CONFIRMING, REFUNDING, CONFIRMED thì điều hướng tới booking đó, không gửi lại (`it.each`). Gửi lại tối đa một lần: nếu câu trả lời thứ hai cũng chết thì điều hướng tới nó. `inFlight` bao cả hai POST và nhả trong `finally`. `attach` chạy trước `navigate`.
4. **`useBookingFeed` tính chu kỳ từ tuổi lúc nhận phản hồi, không từ `Date.now()` lúc render.** Bản đầu tính `Date.now() + skew - createdAt` trong render; oxlint cảnh báo `react(purity)`. Bản cuối dùng `receivedAtMs + skewMs - createdAt` của phản hồi mới nhất, giữ trong state `intervalMs` bằng cập nhật state ngay trong render (cùng component; cấp phép bởi React). Hệ quả (inferred): bậc 3 s và 10 s bắt đầu ở phản hồi đầu tiên sau mốc, trễ tối đa một chu kỳ. Chu kỳ ổn định vì tuổi chỉ phụ thuộc dữ liệu đã nhận; không có lỗi "Too many re-renders" trong 18 test của feed (measured).
5. **`usePolling` tách thành hai effect.** Kế hoạch chỉ nêu thêm `stopWhen` và `refresh`. Nếu chỉ thêm vào effect cũ `[intervalMs, key]`, mỗi lần chu kỳ đổi (1 s, 3 s, 10 s khi booking già đi) sẽ hủy request đang bay, tải lại ngay và **khởi động lại polling sau khi đã dừng ở trạng thái cuối**: mở một booking CONFIRMED cũ sẽ fetch hai lần. Bản cuối: effect `[key]` giữ controller, bộ đếm thứ tự và lần tải đầu; effect hẹn giờ `[intervalMs, key, stopped]` chỉ chạy `setInterval`; `stopped` suy ra mỗi lần render từ `stopWhen` trên kết quả hiện tại (dữ liệu kèm lỗi mới nhất). **Đổi hành vi:** đổi `intervalMs` không còn tải ngay (chỉ hẹn lại); không caller nào hiện có đổi chu kỳ (`EventDetailPage` cố định 5000). `refresh` có định danh ổn định, dùng chung bộ đếm thứ tự (một phản hồi cũ của refresh không đè dữ liệu mới hơn; có test), hoạt động sau khi dừng, và nếu kết quả mới không còn "dừng" thì polling chạy lại (có test). Mutation 5 chứng minh các test chốt điều này.
6. **`useSessionGuard` nằm trong cả ba hook**, không ở trang. Kế hoạch ghi test "a 401 drops the session" cho `useBookingFeed` nhưng bảng file đặt `useSessionGuard` ở `BookingPage`; Task 5 cũng ghi "the raw cause reaches useSessionGuard" cho create và cancel. Ở đây feed, create và cancel tự truyền lỗi thô vào guard (mutation 19, 21, 22 chứng minh), và vẫn trả `error`/`cause`. **Task 5 không cần (và không nên) gọi `useSessionGuard` lần nữa cho ba hook này.**
7. **Kho khóa.** `createIdempotencyStore` đọc `sessionStorage` ở mỗi lời gọi và chỉ chuyển sang bộ nhớ riêng của instance khi một lời gọi storage ném lỗi (`getItem` hoặc `setItem`, kể cả `window.sessionStorage` ném khi truy cập: kho mặc định bọc truy cập trong `getItem`/`setItem` để lỗi bị bắt). Giá trị hỏng (không phải JSON, không phải object, mục sai kiểu) bị bỏ qua và bị ghi đè ở lần ghi sau. `attach` cho bản nháp chưa có khóa không làm gì. `forgetBooking(cũ)` không xóa khóa mới của cùng bản nháp (test). Dấu vân tay là `JSON.stringify([eventId, ghế sắp xếp (bản sao), paymentToken])`; server cũng băm ghế đã sắp xếp (ADR 0008 E10, read-in-repo), nên cùng tập ghế khác thứ tự là cùng một yêu cầu. Server ràng buộc `unique (owner, idempotency_key)` (`V1__booking.sql` dòng 22, read-in-repo): hai người dùng cùng một tab với cùng bản nháp không đụng nhau dù `signOutLocally` không xóa `tp.idem.v1` (inferred từ ràng buộc đó).
8. **Hook tạo không hủy POST khi trang bị rời hoặc khi `reset()`**: kết quả muộn chỉ `attach`/`forget` khóa, không điều hướng và không cập nhật state (cùng cơ chế thế hệ ở lệch 1; test dùng router thật với hai route cho trường hợp rời trang). Kế hoạch không nói; không có nó người dùng bấm sang chỗ khác sẽ bị kéo sang `/bookings/{id}`.
9. **`useCancelBooking` giữ state theo `id`** (`stored.id === id`): lỗi của booking A không hiện ở booking B khi cùng component đổi tham số (test). `onDone` gọi khi thành công và khi 409; không gọi khi lỗi mạng (feed vẫn tự poll; inferred).
10. **Quyết định của presenter mà kế hoạch không nêu:** `tone` của CANCELLED là `'failure'` (chỉ có ba giá trị; đổi nếu muốn trung tính); REFUNDING với `outcome` null được coi như FAILED; FAILED hoặc REFUNDING với `failureCode` null hiện `failureFallback.withoutCode` (không bao giờ in "null"); mã lạ hiện "Mã lỗi: {code}" (kế hoạch ghi "Reference: {code}"; tôi tránh nhầm với "Mã tham chiếu" là id booking); `Object.hasOwn` chặn tra cứu `toString`, `__proto__`; `isTerminal` và `presentBooking` đều là `switch` có nhánh `never` (trạng thái thứ chín làm `typecheck` đỏ ở cả mã lẫn bảng test `Record<BookingState, Row[]>`; ở runtime một trạng thái lạ từ server ném lỗi, tức rơi vào `ErrorBoundary`: guess, không thử); `formatMoney` chia theo số chữ số thập phân của tiền tệ (JPY: `¥500`) và trả `"{amount} {currency}"` khi mã tiền tệ không hợp lệ; thông báo chậm được nối vào `detail` sau một dấu cách; `delayed` chặt chẽ lớn hơn 180000 ms.
11. **`text.ts` nhận mọi chuỗi còn lại ngay bây giờ** (trạng thái, mã lỗi, nhãn hành động tiếp theo, tiêu đề 404, panel, hủy, đếm ngược), vì danh sách tệp của Task 5 không có `text.ts`. Chuỗi panel, hủy và đếm ngược chưa có mã nào dùng; chưa ai đọc lại cách diễn đạt tiếng Việt. Task 5 dùng `panelText`, `cancelText`, `countdownText`, `nextText`, `stateText.notFound`; chuỗi bộ đếm ghế và thông báo ghế vẫn ở `selectionText` (Task 3).
12. **Tệp dùng chung và tệp ngoài danh sách.** `web/src/booking/fixtures.ts` (bàn giao 3): các dòng wire F7 đến F10 của kế hoạch, thêm `holdExpiresAt` bằng tay (null ở PENDING và FAILED/SEAT_ALREADY_HELD; một thời điểm ở PAYMENT_PENDING, REFUNDING, CONFIRMED, CANCELLED theo ghi chú Task 1; thời điểm `2026-12-27T04:08:17.042113Z` của CONFIRMED do tôi đặt, **inferred, không đo trên dây**), `bookingView(overrides)`, `timed(...)`, các hằng id và `CREATE_BODY`. `web/src/booking/testing.tsx` (không có trong kế hoạch): `createSession()` trả `Wrapper` (`AuthContext.Provider` giả cùng `MemoryRouter`) và `signOutLocally` giả, `currentPath()`; dùng `AuthContext` trực tiếp nên không cần giả `userManager`. `web/src/api/booking.test.ts` (Task 2, ngoài danh sách của Task 4) được chuyển sang import từ `fixtures.ts` và bỏ bản sao cục bộ, 16 test không đổi và xanh (measured), vì bàn giao 3 đòi một module duy nhất. Chỉ các tệp `*.test.*` import `fixtures` và `testing` (measured, `rg`). Kiểm "bundle không chứa fixture": `rg` trên `dist/assets/*.js` tìm id fixture, `tp.idem`, `draftFingerprint`, `createSession` không có kết quả, **nhưng phép kiểm này đang rỗng nghĩa**: chưa có gì trong chuỗi import từ `main.tsx` dùng các module mới (hook, kho khóa), nên nó chưa thể đỏ trước Task 5. Task 8 nên chạy lại sau khi trang đã import hook.
13. **Hook test dùng `vi.mock('../api/booking')`**, không mock `fetch`: kiểm đối số `create(token, body, key)` và `get(token, id, signal)`. Header và body trên dây đã có test ở Task 2; sự kết hợp hook + client trên dây chỉ được chứng minh ở Task 5 (test trang) và Task 7 (e2e).
14. Các fixture `createdAt` là 03:58Z hôm nay nên mọi test feed gọi `vi.useFakeTimers({ now })` quanh mốc đó; không có mốc thì tuổi booking trên 10 phút và chu kỳ là 10 s (kế hoạch không nói).

### Chưa kiểm (Task 4)

- Chưa có component hay trang nào dùng các hook: không có bằng chứng trên trình duyệt, không có e2e. `useCreateBooking` + `EventDetailPage` (giữ lựa chọn khi lỗi mạng, `reset()` khi đổi sự kiện, cờ prune) là việc của Task 5.
- `React.StrictMode` bật ở `main.tsx` (dev chạy effect hai lần): các test không bật StrictMode. Effect khóa của `usePolling` sẽ tải hai lần lúc mount ở dev (hành vi cũ), ref `mounted` được đặt lại true trong effect (inferred, không chạy).
- `Date.parse` cho thời điểm ISO có sáu chữ số thập phân (`.612345Z`) chỉ được kiểm trong Node/V8 của vitest (measured: test "reads the microsecond instants the server sends" xanh); Firefox và Safari là guess.
- Sai số của đồng hồ đếm ngược (inferred, không đo): `Date` có độ phân giải 1 s và bị cắt xuống, lại đến sau độ trễ mạng, nên `skew = Date − receivedAt` thấp hơn skew thật 0 đến 1 s cộng độ trễ; bộ đếm hiển thị cao hơn thật tới khoảng đó. Nhãn "còn được giữ trong" là cận trên theo D4.
- `sessionStorage` thật sau khi tải lại trang: test dùng kho giả trong bộ nhớ và `sessionStorage` của jsdom với một instance kho mới trên cùng storage, không phải một lần reload của trình duyệt. `crypto.randomUUID` trong jsdom/vitest hoạt động (measured: test của kho mặc định khớp regex UUID); trên trình duyệt thật cần ngữ cảnh an toàn (localhost: inferred).
- `retry()` gửi lại **body đã đóng băng** dù người dùng đã đổi lựa chọn ghế sau lỗi; nút "Thử lại" ở Task 5 nên nói rõ gửi lại yêu cầu cũ (rủi ro giao diện, chưa có UI).
- Cách diễn đạt tiếng Việt của mọi chuỗi mới chưa được người bản ngữ đọc lại.

## Task 5 – Trang đặt chỗ, panel chế độ thanh toán, xác nhận hủy, route (2026-12-27, nhánh feat/phase4c-ui)

Lệnh chạy trong `web/`; log nằm ngoài repo (thư mục tạm của phiên). Không chạy Maven, Docker hay script nào; không đụng `pacts/`, `web/package.json`, `web/package-lock.json` (measured: `git status --porcelain` rỗng cho ba đường dẫn này sau `npm run test:pact`).

### Đỏ trước (measured)

1. `SelectionSummary`: viết test mới trước, chạy với bản cũ (lấy từ `git show HEAD:`): `2 failed | 5 passed (7)` (hai test mới: một nơi duy nhất cho bộ đếm, thông báo phụ nằm trong cùng vùng status). Sau khi cài bản mới: `7 passed`.
2. `BookingPanel.test.tsx` và `BookingPage.test.tsx`: đỏ vì **import không phân giải được** (`./BookingPanel`, `./BookingPage`; `Test Files 1 failed, no tests`). Đúng như kế hoạch: module thiếu là một lỗi import đỏ. Sau khi cài đặt cả hai tệp xanh ngay ở lần chạy đầu (17 và 38 test): tôi không thấy từng test đỏ riêng lẻ; bằng chứng răng nằm ở bảng teeth.
3. `EventDetailPage.test.tsx` (khối mới): `8 failed | 12 passed (20)`. Sáu test đỏ vì không tìm thấy nút "Giữ ghế" hoặc radio (chưa gắn panel), hai test đỏ vì `getAllByRole('status')` ra 2 phần tử (bộ đếm và thông báo ghế riêng). Sau khi gắn panel: `20 passed`.

### Xanh (measured)

- `npm test` (`--silent=false`): exit 0, **21 files, 337 tests** (từ 19 files, 270 tests: +67 = `SelectionSummary` +1, `BookingPanel` 17, `BookingPage` 41, `EventDetailPage` +8). Không có khối `stdout |`/`stderr |`, không có `not wrapped in act` hay `Warning` trong log; dòng dài nhất của log **131** ký tự (giới hạn 100000; không chạy Maven nên không có số Java).
- `npm run typecheck`, `npx oxlint`: exit 0, oxlint không in gì. `npm run test:pact`: 1 file, 4 tests. `npm run build`: exit 0, **132 modules** (từ 117), JS 350.32 kB (gzip 106.90 kB; trước đó 334.60 kB), CSS 1.43 kB (sau khi thêm `width: fit-content` cho h1; bản dựng trước đó 1.39 kB).
- Chiến lược kiểm tra bằng trình duyệt thật: xem mục riêng bên dưới.

### Teeth (measured)

Các tệp xanh đã `git add` trước mỗi mutation; sau mỗi mutation `git checkout --` tệp và `git diff` của nó rỗng (đã kiểm sau cả 19 lần chạy mutation, gồm lần chạy lại mutation 3 sau khi tách bảng "cancel control" thành hai bảng; lần chạy lại đỏ ở "has no cancel control in CONFIRMING"). Số "đỏ" là số test thấy FAIL trong output của lệnh vitest chỉ chạy tệp test nêu.

| # | Mutation | Kết quả |
|---|---|---|
| 1 | bọc `HoldCountdown` trong `role="status"` (kế hoạch: đặt trong vùng live) | đỏ 2: "is not inside a live region and reaches 0:00…" và "says it could not confirm a cancel…" (hai vùng status) |
| 2 | bỏ bước hỏi (nút "Hủy đặt chỗ" gọi thẳng `onConfirm`) (kế hoạch) | đỏ 8: "asks first, focuses…" và 7 test hủy khác |
| 3 | `canCancel: true` cho CONFIRMING (kế hoạch) | đỏ 3: "has no cancel control in CONFIRMING" và hai test hủy phụ thuộc |
| 4 | StrictMode: xóa `mounted.current = true` trong effect của `useCreateBooking` | đỏ 1: "under StrictMode one click sends one POST and opens the booking" (không điều hướng) |
| 5 | bỏ `resetCreate()` khỏi effect `clear` | đỏ 1: "forgets a failed request of one event when the user moves to another event" |
| 6 | bỏ `pruningSuspended` khỏi deps của effect prune | đỏ 1: "resumes pruning with the newest snapshot…" |
| 7 | bỏ điều kiện `!pruningSuspended` | đỏ 2: "a network failure keeps the selection, and the retry…" và "resumes pruning…" |
| 8 | bỏ `forgetBooking` khi terminal | đỏ 2: "forgets the idempotency key… once" và "really rotates the key…" |
| 9a | `HoldCountdown` nhận `skewMs={0}` | đỏ 1: test đếm ngược theo đồng hồ server |
| 9b | `presentBooking(current, nowMs)` không cộng skew | đỏ 1: "measures the delay notice on the server clock" |
| 10 | bỏ effect focus-lúc-đến (lần đầu) | **XANH (không đỏ)**: effect thứ hai (`canCancel` false và `activeElement === body`) cũng focus h1 lúc mount nên che effect đầu. Thêm test "takes focus from whatever had it before the page opened" (một nút `autoFocus` đứng trước); chạy lại: đỏ 1 |
| 11 | `hidden = false` (booking cũ vẫn được trình bày sau 404) | **XANH (không đỏ)** với test "a 404 after the booking was shown…" (thứ tự nhánh render đã che nó). Thêm test "moves focus to the heading when a 404 replaces the booking under an open confirmation"; chạy lại: đỏ 1 |
| 12 | `canRetry = problem !== null` | đỏ 3: "has no retry button after a 400/422/403" |
| 13 | bỏ `aria-busy` | đỏ 1 |
| 14 | StrictMode: "chạy một lần" bằng ref trong effect đầu của `usePolling` (tệp của Task 4, chỉ để thử) | đỏ 4: "a confirmed cancel under double effects…" (BookingPage), "under StrictMode one click…" (EventDetailPage) và hai test đổi `id` (khóa đổi cũng bị chặn: phụ, đúng như dự kiến) |

Lần chạy đầu của mutation 14 viết sai (`started` chưa khai báo, `ReferenceError` làm đỏ mọi test): tôi bỏ kết quả đó và chạy lại với ref được khai báo; chỉ số liệu của lần sau được ghi ở trên.

**Giới hạn của hai test StrictMode (measured):** khẳng định "một POST" và "một lần hủy" không có răng riêng: `inFlight` che mọi lần gửi đôi, và `submit`/`cancel` chỉ được gọi từ trình xử lý bấm nút, không từ effect, nên không có mutation hợp lý nào làm StrictMode gửi hai lần. Thứ hai test thật sự bắt là mutation 4 (cờ `mounted` không phục hồi) và 14 (effect "chạy một lần"). Các khẳng định đếm vẫn giữ để chặn hồi quy nếu sau này ai đó đưa lệnh gửi vào effect.

### Kiểm tra trên trình duyệt thật (measured, không commit)

Một spec Playwright tạm (`web/e2e/tmp-task5.spec.ts`, đã xóa; `git status` sạch) chạy một lần với stack đang chạy (`npm run dev` do Playwright dựng, đăng nhập alice). Ghế đã bán: **C:4:16** (ghế trống cuối cùng trong DOM; một lần duy nhất, `test_ok`). Đo được:

- `/bookings/00000000-0000-4000-8000-000000000000`: tiêu đề "Không tìm thấy đơn đặt chỗ" có focus (`H1`), 1 vùng status và 1 alert, link "Về danh sách sự kiện".
- Trang sự kiện: 207 ghế trống (C:4:13 đã bán từ trước), bấm ghế cuối: một vùng status "Đã chọn 1/8 ghế", danh sách ghế, panel dưới bản đồ ghế.
- Bấm "Giữ ghế": đúng một `POST http://localhost:5173/api/bookings` (mọi POST còn lại là của Keycloak); URL `/bookings/024f7a76-3c52-449d-9648-968fcab713cd`; tiêu đề lần lượt "Đang tải đơn đặt chỗ…", "Đang giữ ghế cho bạn", "Đang xác nhận đặt chỗ", "Đặt chỗ thành công" (PAYMENT_PENDING trôi qua giữa hai lần poll, như F7); focus ở `H1 tabindex=-1`; 1 status, 0 alert; "Ghế C:4:16. Tổng cộng $25.00. Mã tham chiếu 024f7a76-…".
- Lỗi console duy nhất: một "404 (Not Found)" của GET booking không tồn tại ở bước đầu (mong đợi).
- Stack vẫn phục vụ view cũ mười khóa: **không có `holdExpiresAt`**, nên bộ đếm ngược chưa hiện trên trình duyệt (chỉ có test với fixture). Chưa chạy trên trình duyệt: hủy, FAILED, test_slow, test_declined (Task 7).
- Việc F15 (token có role `customer`) hết là suy luận: POST trả thành công cho alice (measured, `POST /api/bookings` ra booking CONFIRMED).

### Bundle sản xuất (bàn giao 6, measured, `grep -F` trên `dist/assets/index-*.js`)

Có (đối chứng dương): `tp.idem.v1`, `/api/bookings`, `Idempotency-Key`, `SEAT_ALREADY_HELD`, `bookings/`, `paymentToken`, `test_declined`, và chuỗi UTF-8 "Giữ ghế". Không có (0 dòng khớp): `a04a11f9`, `ee6949e5`, `3aedf436`, `5b0f4d1e`, id sự kiện `e0000000-0000-4000-8000-000000000001`, `createSession`, `testing-library`, `vitest`, `data-testid`, `PENDING_WIRE`, `CONFIRMED_WIRE`, `bookingView`, `04:08:17`, `03:58:16`, `jest-dom`, `vi.fn`. Chạy trên `index-B9ikdNGz.js`, bản dựng cuối của cây được commit (một lần chạy trước đó trên bản dựng trước khi thêm CSS `fit-content` cho cùng kết quả). Phép kiểm ở Task 4 rỗng nghĩa; lần này có ý nghĩa vì `tp.idem.v1` đã nằm trong bundle (`rg` không có trong Git Bash của máy này, nên dùng `grep -F`).

### Lệch so với kế hoạch (Task 5)

1. **`text.ts` đổi (không có trong danh sách tệp).** `panelText.retry` từ "Thử lại" thành "Gửi lại đúng yêu cầu vừa rồi" (bàn giao 4: nút gửi lại yêu cầu đóng băng, cùng khóa); thêm `bookingPageText.loading` và `sessionText` (tiêu đề và chi tiết cho màn 401). Nút "Giữ đặt chỗ" giữ nguyên chữ của Task 4; lời dặn của người điều phối ghi "Giữ booking".
2. **`SelectionSummary` đổi (bàn giao 5).** Một `<div role="status">` nhìn thấy được, chứa một `<p>` (bộ đếm và thông báo) và `<p>` phụ `extraNotice`; bỏ bản sao `aria-hidden` và `.visually-hidden` (không còn ai dùng, xóa khỏi `index.css`). Test cũ "hides the live region…" được thay bằng hai test (một nơi duy nhất; thông báo phụ cùng vùng). Panel render `SelectionSummary`; `EventDetailPage` không render nó riêng nữa.
3. **Thông báo ghế gộp vào cùng một vùng status.** Trước: `<p role="status">` riêng cho "Không cập nhật được trạng thái ghế." đứng cạnh vùng của bộ đếm (hai vùng polite cùng lúc). Nay: khi làm mới ghế lỗi, câu đó là phần tử con của vùng status của panel (`extraNotice`); khi sự kiện chưa mở bán thì **không render panel** và "Chưa mở bán." là vùng status duy nhất. Chuỗi cũ giữ nguyên chữ; các test cũ dùng `findByText` nên không đổi.
4. **`BookingPanel` nhận `eventId` và `onSubmit(body)`** (kế hoạch ghi "controlled, props: selection, token, submit state"), để test cấp panel kiểm được thân yêu cầu thật. Thêm `extraNotice`. Panel nằm **sau** bản đồ ghế để thứ tự Tab đi từ ghế tới panel.
5. **Nút gửi lại chỉ cho `network` và `server`** (mọi lỗi mà server có thể đã thấy yêu cầu); 400, 403, 422 không có nút. Có `type="button"`.
6. **`BookingStatus` render các mảnh đã chọn, không render `Presentation`** (cùng component phải vẽ màn tải, 404 và 401 không phải `Presentation`). Hình dạng: một `<div role="status">` luôn mounted chứa `<h1 tabIndex=-1>` và chi tiết khi `live === 'status'`; một `<p role="alert" key>` anh em chứa chi tiết khi `live === 'alert'`. `h1` là một nút DOM suốt từ tải tới mọi trạng thái (test: vẫn là phần tử có focus sau PENDING sang FAILED). Hệ quả (inferred): mỗi lần đổi trạng thái, trình đọc màn hình đọc cả tiêu đề lẫn chi tiết.
7. **Một khe alert, thứ tự ưu tiên:** 404 hoặc trạng thái thất bại, rồi lỗi hủy, rồi lỗi tải; không bao giờ render alert với chuỗi rỗng (401 cho `''`). Lỗi hủy "không chắc chắn" (mạng, 5xx) chỉ hiện khi booking còn hủy được; lỗi 409 vẫn hiện sau khi làm mới làm nút hủy biến mất.
8. **`BookingPage` = `useParams` + `<BookingScreen key={id}>`** nên focus, trạng thái hỏi hủy và lỗi đặt lại khi đổi id. `useCancelBooking` được gọi ở trang (không ở `CancelControl`) để thông báo 409 sống sau khi nút biến mất. Đồng hồ trang: một `setInterval` 1 s, dừng khi booking terminal (`ended`; trên màn 404 và 401 `ended` là false nên nhịp 1 s vẫn chạy dù polling đã dừng ở 404, vô hại); `serverNowMs = nowMs + skewMs` cho `presentBooking` và bộ đếm (`HoldCountdown` thuần; vì `Date.now()` trong render bị oxlint cảnh báo). Bộ đếm chỉ hiện khi PAYMENT_PENDING và `holdExpiresAt` truthy (test cho view cũ không có khóa).
9. **Focus:** h1 nhận focus lúc đến (vô điều kiện, kể cả khi đang tải); "Giữ đặt chỗ" đóng và trả focus về nút "Hủy đặt chỗ"; trả lời "Có, hủy" đưa focus về h1; nếu điều khiển biến mất dưới tay người dùng (`canCancel` đổi sang false) và focus rơi về `body` thì h1 nhận focus.
10. **Màn 401 và 404 riêng.** 404: tiêu đề "Không tìm thấy đơn đặt chỗ", một alert, link về danh sách; kiểm 404 trước dữ liệu cũ. 401: tiêu đề "Phiên đăng nhập đã hết hạn" trong vùng status, không alert; `useSessionGuard` (đã nằm trong hook) đăng xuất, rồi `Protected` thay trang bằng lời nhắc đăng nhập có sẵn. Màn 401 vì thế chỉ hiện giữa lúc nhận 401 và lúc đăng xuất xong (inferred); test dùng `signOutLocally` giả không xóa người dùng để thấy được màn đó.
11. **Test trang không dùng `createSession` của `testing.tsx`**: `Where` của nó render `<output>` có role status ngầm định, làm "đúng một vùng status" sai. Test trang dùng `AuthContext.Provider` trực tiếp (`signOutLocally` giả); hai test dùng `App` thì dùng `vi.mock('../auth/userManager')` sao từ `EventDetailPage.test.tsx`. `sessionStorage.clear()` trong `beforeEach` (kho khóa là singleton).
12. **Tệp ngoài danh sách của kế hoạch:** `text.ts`, `SelectionSummary.tsx`, `SelectionSummary.test.tsx` (mục 1 và 2). Không đụng `auth/*`, `api/*` hay hook của Task 4 (mutation 4 và 14 chỉ tạm thời, đã khôi phục).

### Bàn giao từ Task 4 (trạng thái)

1. `reset()` khi đổi `id`: **xong** (cùng effect `clear`, deps `[id, resetCreate]`; mutation 5). 2. `pruningSuspended` trong deps của effect prune: **xong** (mutation 6, 7). 3. `useSessionGuard`: không gọi lại ở trang; test 401 cho create, cancel và load đều xanh. 4. Nhãn nút gửi lại: **xong** (mục 1 và 5). 5. Bộ đếm hai lần trong DOM: **xong** (mục 2). 6. Bundle: **xong** (mục trên). 7. StrictMode: **xong** (hai test, hai mutation; giới hạn nêu ở trên).

### Chưa kiểm (Task 5)

- Không dùng trình đọc màn hình: "announced" chỉ được kiểm ở mức nội dung và role trong jsdom; thứ tự và độ ồn của thông báo (tiêu đề trong vùng status cộng alert) là guess.
- Chưa có trình duyệt thật cho: hủy (xác nhận, 409), FAILED/CARD_DECLINED, test_slow, bộ đếm ngược với `holdExpiresAt` thật (stack chưa có trường này), 401 giữa phiên, StrictMode trong `npm run dev` (trình duyệt thật chạy dev có StrictMode: đã dùng cho lần chạy trên, không thấy POST thứ hai, nhưng đó là một lần chạy, không phải bằng chứng đầy đủ).
- Sau khi hủy thành công nút "Hủy đặt chỗ" xuất hiện lại trong khoảng thời gian của một lần làm mới (inferred từ mã); bấm lại sẽ gửi một POST cancel nữa (server trả 200 idempotent theo F8).
- `pruningSuspended` giữ true sau lỗi 403 (`keepKey` true) cho tới lần gửi hoặc `reset()` kế tiếp (inferred từ `useCreateBooking`, không có test).
- Vòng focus ở `h1`: `:focus-visible` hiện khi vào trang bằng điều hướng bằng script (ảnh 404) và không hiện sau cú nhấp chuột (ảnh "Đặt chỗ thành công"), theo heuristic của trình duyệt (measured bằng hai ảnh, chỉ Chromium). Cả hai ảnh chụp **trước** khi thêm `width: fit-content` cho h1: ở ảnh 404 vòng focus trải hết bề ngang; việc nó nay chỉ bao quanh chữ là inferred từ CSS, chưa xem lại trên trình duyệt.
- Chữ tiếng Việt mới ("Gửi lại đúng yêu cầu vừa rồi", "Phiên đăng nhập đã hết hạn", "Đang tải đơn đặt chỗ…") chưa được người bản ngữ đọc lại.
- Chưa có ảnh bằng chứng trong `docs/evidence/` (việc của Task 7, D16).

## Task 6 – Pact: consumer web và provider `booking-rest` (2026-12-27, nhánh feat/phase4c-ui)

Lệnh Maven chạy qua `bash /tmp/tp-4b2/bg.sh <tên> ...` (nền, `ctx_execute`), log ở `/tmp/tp-4b2/<tên>.log`; lệnh web chạy trong `web/`.

### Đo trước: hai bài kiểm cùng tên provider "booking" (measured, `t4c6-coex`)

Mục "NOT verified" của kế hoạch: `BookingCommandPactVerificationTest` (`MessageTestTarget`) và bài HTTP có bỏ qua tương tác của nhau khi cùng `@PactFolder("../../pacts")` và cùng provider `booking` không. Cách đo: viết consumer test trước (provider `booking`, sinh `pacts/ticketpool-web-booking.json`, 8 tương tác), rồi chạy **nguyên trạng** `BookingCommandPactVerificationTest`: `-pl services/booking -am test -Dtest=BookingCommandPactVerificationTest -Dsurefire.failIfNoSpecifiedTests=false`.

- Kết quả: `exit=1`, `Tests run: 14, Failures: 7, Errors: 1`. Trước đó lớp này chạy 6 ca (báo cáo `surefire-reports` có sẵn trong `services/booking/target` trước phép đo: `Tests run: 6`, `testcase` [1] đến [6]); nay có 6 ca tin nhắn xanh cộng **8 tương tác HTTP đỏ**: 7 ca có state lỗi `MissingStateChangeMethod: Did not find a test class method annotated with @State("booking ...")`, 1 ca không có state (create) lỗi `UnsupportedOperationException: No test target has been configured for SynchronousHttp interactions`.
- Kết luận (measured): `MessageTestTarget` **không** bỏ qua tương tác HTTP trong cùng thư mục và cùng provider. `supportsInteraction` có trong jar (F14, javap) nhưng không đủ ở đây. Cơ chế là inferred, chưa đọc mã pact-jvm: target được đặt trong `@BeforeEach`, sau khi các lần gọi của `@TestTemplate` đã được liệt kê.
- Hướng ngược (bài HTTP thấy 6 tương tác tin nhắn) **không đo**: sau khi đổi tên provider nó không còn áp dụng.
- Áp dụng phương án dự phòng của kế hoạch: consumer `provider: 'booking-rest'`, provider test `@Provider("booking-rest")`, tệp `pacts/ticketpool-web-booking-rest.json`. Tệp `ticketpool-web-booking.json` (chưa từng git add) bị xóa. `BookingCommandPactVerificationTest` và bốn pact tin nhắn không bị sửa; sau đổi tên bài đó lại 6 ca xanh (xem dưới).
- **Task 8 phải đổi tên tệp trong cổng của nó**: kế hoạch dòng 143 (bảng tệp) và dòng 269 (`git diff --name-only main -- pacts` chỉ liệt kê `pacts/ticketpool-web-booking.json`) nay là `pacts/ticketpool-web-booking-rest.json`. Không sửa kế hoạch.

### Consumer (measured, `npm run test:pact`)

- `web/src/api/booking.pact.test.ts` gọi mã client THẬT: `createBookingApi(mockServer.url)` rồi `create`, `get`, `cancel`; không có `fetch` viết tay. Id, khóa idempotency, thân tạo và các instant mẫu import từ `web/src/booking/fixtures.ts` (giá trị F7 đến F10 của kế hoạch).
- Tám tương tác (đã sắp theo mô tả trong tệp pact, kiểm `grep -c '"description"'` = 8): 202 tạo; GET PAYMENT_PENDING có `holdExpiresAt`; GET CONFIRMED; GET FAILED `failureCode` `like("SEAT_ALREADY_HELD")`; GET 404 `BOOKING_NOT_FOUND`; hủy PAYMENT_PENDING 200 REFUNDING/CANCELLED; hủy CONFIRMED 409 `BOOKING_NOT_CANCELLABLE`; tạo với khóa dùng lại và ghế khác 422 `IDEMPOTENCY_KEY_REUSED`.
- Header yêu cầu liệt kê `Authorization: Bearer alice` và `Accept: application/json` (và `Idempotency-Key` ở hai lần tạo). Mock server chỉ so header được liệt kê: `events.pact.test.ts` chỉ liệt kê `Authorization` trong khi client luôn gửi thêm `Accept` và `Content-Type`, và bốn test đó xanh (measured: `test:pact` 4 test ở Task 0). Hệ quả (inferred): một header bị client bỏ sẽ không đỏ nếu thiếu dòng liệt kê. `alice` là **bí danh** của `BookingRestTest.Tokens` ở provider, không phải JWT hay bí mật.
- Matcher: `regex` cho id, eventId, instant (`^\d{4}-...T...(\.\d+)?Z$`: phần thập phân không cố định độ dài; lý do là Java in 0, 3, 6 hoặc 9 chữ số tùy giá trị, inferred, chưa đọc mã `Instant`) và `Location` (`^/api/bookings/<uuid>$`); `integer` cho `amountMinor`; `string` cho `currency` và từng ghế (`eachLike`); `like` cho `failureCode` của ca GET FAILED. `state`, `outcome` và `code` của lỗi là **literal đúng chữ**: với `like` trên `state`, teeth #1 (chỉ đổi state, giữ `failureCode`) sẽ vẫn xanh vì `like` chỉ đòi một chuỗi (inferred, không thử). Seed của provider ghi eventId ngẫu nhiên, `amount_minor` 5000 và hai ghế `A:1:1,A:1:2`, nên các trường đó không được là literal.
- Không đỏ tự nhiên (đúng kế hoạch): lần chạy đầu xanh ngay, `Test Files 2 passed (2)`, `Tests 12 passed (12)` (4 cũ cộng 8 mới). Bằng chứng nó có răng là hàng teeth thứ hai.
- Ổn định từng byte (measured): A = xóa tệp rồi chạy; B = chạy lại đè lên A; C = xóa rồi chạy. `cmp` A=B và A=C đều trùng. Bản thân commit đầu (còn `updatedAt`): md5 `c5bc61dbb40fdf9c9761d0bc570b7cf6`, 21198 byte, 0 byte CR. Bản sau thu gọn (lệch 7, bản được commit): md5 `a2022cd76947b777ebd822ce8aa8b655`, 19538 byte, 0 byte CR, `cmp` A2=B2 và A2=C2 trùng. `git diff --exit-code` không dùng được cho tệp chưa tracked, nên dùng `cmp`; sau khi `git add`, `git diff --exit-code -- pacts` thoát 0.
- Nội dung tệp (measured, `grep` trên `ticketpool-web-booking-rest.json` sau lần thu gọn ở lệch 7): `grep -c eyJ` 0, `grep -c @` 0 (không email); chuỗi `Bearer alice` xuất hiện ở cả tám tương tác (bí danh test, xem trên; `grep -c` ra 8 dòng); không instant nào đổi theo lần chạy (tất cả là ví dụ cố định của `fixtures.ts`). Ví dụ `holdExpiresAt` (`2026-12-27T04:08:19.612345Z`) là giá trị Task 4 tự đặt, **không** đo trên dây (Task 4, lệch 12).

### Provider (measured)

`BookingWebPactVerificationTest`: cùng chú thích lớp như `WireEdgeTest` (`@SpringBootTest(RANDOM_PORT, booking.deadline.enabled=false)`, `@Import(BookingRestTest.Tokens.class)`, `extends BookingIntegrationTest`) nên dùng lại context Spring (inferred từ cùng khóa cấu hình; không đo số context). `HttpTestTarget("localhost", port)`. State: đặt hàng bằng `seed(new Seed()...)` rồi `update booking set id = ?` sang id cố định của pact; tương tác 8 gửi trước một POST thật (`java.net.http`, `Bearer alice`, cùng khóa, ghế `C:4:13`) và khẳng định 202.

| Lần chạy | Lệnh | Kết quả |
|---|---|---|
| Đỏ 1, chưa có `@State` (`t4c6-red`) | `-pl services/booking -am test -Dtest=BookingWebPactVerificationTest` | `Tests run: 8, Failures: 7`: cả 7 ca có state lỗi `MissingStateChangeMethod`; ca tạo (không state) xanh. **Khác kế hoạch**: kế hoạch dự đoán 404 hoặc thân rỗng cho tương tác 2 đến 8. |
| Đỏ 2, `@State` rỗng, không seed (`t4c6-red2`) | như trên | `Tests run: 8, Failures: 6`: ca [2] đến [5] (bốn ca GET và hủy PAYMENT_PENDING, mong 200) `status: expected 200 but was 404` kèm lệch `Content-Type`; ca [6] hủy CONFIRMED `expected 409 but was 404` (`$.code` `BOOKING_NOT_FOUND`); ca [8] khóa dùng lại `expected 422 but was 202`. Hai ca xanh hợp lệ: [1] id không tồn tại (404 đúng) và [7] tạo. |
| Xanh (`t4c6-green`) | `-Dtest=BookingWebPactVerificationTest,BookingCommandPactVerificationTest` | `Tests run: 14, Failures: 0` (8 + 6). |

Tên state do tôi đặt (kế hoạch không ghi chuỗi nào): `booking <id> is PAYMENT_PENDING`, `booking <id> is CONFIRMED`, `booking <id> is FAILED with SEAT_ALREADY_HELD`, `booking <id> does not exist`, `Idempotency-Key <key> was used to book seat C:4:13`. Id và khóa nằm trong tên state nên TS và Java không lệch âm thầm (lệch thì `MissingStateChangeMethod`, đã thấy ở đỏ 1). Tương tác tạo không có state. State "không tồn tại" khẳng định bảng `booking` rỗng (`BookingIntegrationTest` cắt bảng trước mỗi ca).

Số trong dấu ngoặc vuông là thứ tự ca trong báo cáo surefire = thứ tự mô tả trong tệp pact (sắp chữ cái): [1] id không tồn tại, [2] GET PAYMENT_PENDING, [3] GET CONFIRMED, [4] GET FAILED, [5] hủy PAYMENT_PENDING, [6] hủy CONFIRMED, [7] tạo, [8] khóa dùng lại. Số trong dấu ngoặc tròn là số của kế hoạch ((1) tạo, (2) PAYMENT_PENDING, (3) CONFIRMED, (4) FAILED, (5) 404, (6) hủy PAYMENT_PENDING, (7) hủy CONFIRMED, (8) khóa dùng lại).

### Teeth (measured)

| # | Đột biến | Kết quả |
|---|---|---|
| 1 | `BookingWebPactVerificationTest`: seed ca GET FAILED (ca [4] trong báo cáo surefire; tương tác (4) của kế hoạch) là `state("CONFIRMED")`, giữ `failureCode` | `Tests run: 8, Failures: 1`, chỉ ca [4] đỏ, lệch duy nhất `body: $.state Expected 'CONFIRMED' (String) to be equal to 'FAILED' (String)`. Khôi phục; `git diff --exit-code` trên tệp (đã `git add` trước, nên so với index) thoát 0. |
| 2 | `web/src/api/booking.ts`: bỏ `paymentToken` khỏi thân của `create` | `Tests 2 failed | 10 passed (12)`: tương tác tạo **và** tương tác khóa dùng lại đều đỏ (`$: Expected a Map with keys [eventId, paymentToken, seats] but received one with keys [eventId, seats]`, client nhận 500 của mock). Kế hoạch chỉ nói tương tác (1). Khôi phục; `git diff --exit-code -- web/src/api/booking.ts` thoát 0; sau lần chạy đỏ tệp pact vẫn trùng A (`cmp`). |

### Cổng (measured)

- Web: `typecheck`, `lint`, `build` thoát 0 (build: 132 modules, JS 350.32 kB); `npm test` **21 files, 337 tests** (không đổi so với trước Task 6); `npm run test:pact` **2 files, 12 tests**. `web/package.json` và `web/package-lock.json` không đổi (`git diff --stat` rỗng).
- Java: `bash /tmp/tp-4b2/bg.sh t4c6 -pl services/booking -am verify`: `exit=0`, libs/messaging `Tests run: 62`, booking `Tests run: 554, Failures: 0, Errors: 0`, BUILD SUCCESS, Total time 03:09 min. 554 = 546 (sau Task 1) + 8 ca của `BookingWebPactVerificationTest` (surefire: `BookingWebPactVerificationTest` 8, `BookingCommandPactVerificationTest` 6, `Skipped: 0` ở cả hai). Những gì đã THẤY về từng ca: ở "Đỏ 2" sáu trong tám ca HTTP đỏ vì lệch hợp đồng, nên chúng có răng; ca tạo và ca id không tồn tại chưa lần nào đỏ vì lệch hợp đồng ở phía provider (chỉ thấy xanh; ca tạo đỏ ở phía consumer khi bỏ `paymentToken`); sáu ca tin nhắn chỉ thấy xanh (và đỏ khi gặp pact HTTP lạ ở phép đo cùng tên). `Skipped: 0` không chứng minh một ca có kiểm gì.
- **Thứ tự: lần chạy `verify` đầy đủ, `npm test`, `build` và hai teeth chạy TRƯỚC lần thu gọn `updatedAt` (lệch 7).** Sau thu gọn chỉ chạy lại: xóa-tạo-lại pact và `cmp` (A2=B2=C2, md5 `a2022cd76947b777ebd822ce8aa8b655`, 19538 byte, 0 byte CR, 0 dòng `updatedAt`, 8 tương tác, 8 dòng `Bearer alice`, `grep -c eyJ` và `grep -c @` đều 0 trên `ticketpool-web-booking-rest.json`), `npm run test:pact` (2 files, 12 tests), `npm run typecheck` và `npm run lint` (không in lỗi) và `-Dtest=BookingWebPactVerificationTest,BookingCommandPactVerificationTest` (`t4c6-trim`: `Tests run: 14, Failures: 0, Errors: 0, Skipped: 0`, dòng log dài nhất 330). Hai teeth không chạy lại: lần thu gọn không đổi thân yêu cầu hay seed (inferred).
- Dòng log dài nhất (`awk`): `t4c6` 639; các lần chạy lẻ 328 đến 330 ký tự; giới hạn 100000.
- Sau `verify`, `pacts/booking-payment.json` và `pacts/booking-seat-inventory.json` lại hiện modified (`w/mixed`); `git diff --exit-code -- pacts` thoát 0 (nội dung không đổi); đã `git checkout --` hai tệp đó. `pacts/seat-inventory-event-catalog.json` cũng `w/mixed` nhưng git không báo modified (không phải do task này).

### Lệch so với kế hoạch (Task 6)

1. **Tên provider `booking-rest`** (phương án dự phòng, xem "Đo trước") và tệp `pacts/ticketpool-web-booking-rest.json`.
2. **Đỏ của provider khác dự đoán**: `MissingStateChangeMethod` khi chưa có `@State`, 404 chỉ khi `@State` rỗng.
3. **Teeth `paymentToken` đỏ hai ca (1 và 8)**, không chỉ ca (1).
4. **Tên state tự đặt**; `Accept` có trong header yêu cầu; `state`, `outcome`, `code` là literal; `holdExpiresAt: null` được ghim ở tương tác tạo (Task 1 đã ghim ở `BookingViewTest`).
5. **Lệnh có `-am`** (như Task 1) và chạy qua `bg.sh`; kế hoạch viết `mvn -B -pl services/booking test ...` không `-am`.
6. **Không dùng `like("BOOKING_NOT_FOUND")`** như mẫu event-catalog: mã lỗi nghiệp vụ là thứ client ánh xạ ra chữ, nên so đúng chữ.
7. **Thu gọn sau khi commit lần đầu: `updatedAt` không nằm trong pact.** Kế hoạch: matcher chỉ trên những gì client đọc. `grep -rn updatedAt web/src` (bỏ `*.test.*`) chỉ thấy `api/types.ts:69` (khai báo kiểu) và `booking/fixtures.ts`; không mã sản phẩm nào đọc nó (measured). `createdAt` thì có người đọc (`presentBooking.ts` và `useBookingFeed.ts`) nên vẫn nằm trong pact. Tham số `createdAt?` của hàm dựng thân trong test cũng bị xóa (không ai truyền).

### Chưa kiểm (Task 6)

- Hợp đồng được kiểm trực tiếp trên booking (Tomcat thật, chuỗi bảo mật thật, bộ giải mã test), **không** qua gateway và **không** với Keycloak: header `Date` qua gateway, 401 thân rỗng, vai `customer` của token `ticketpool-web` (F15) chỉ e2e (Task 7) mới chạm tới.
- Pact không ghim đường đi của `Date` (client đọc nó để tính độ lệch đồng hồ); `serverTimeMs` chỉ có test đơn vị.
- Biểu thức instant `(\.\d+)?` được provider thử với các instant `now()` của hai lần chạy xanh (`t4c6-green`, `t4c6`) và các lần chạy teeth: không đủ để nói gì về mọi độ dài phần thập phân (inferred từ cách Java bỏ nhóm số 0 cuối).
- Hướng ngược của phép đo cùng tên provider (bài HTTP với pact tin nhắn) không đo.
- Cơ chế vì sao `MessageTestTarget` không bỏ qua tương tác HTTP là inferred.

## Task 7 – Luồng Playwright (xác nhận, từ chối, hủy) và ba ảnh bằng chứng (2026-12-27, nhánh feat/phase4c-ui)

Lệnh chạy trong `web/` từ Git Bash, sau `source /tmp/tp-4b2/env.sh`; log nằm ngoài repo (thư mục scratchpad của phiên). Stack đang chạy; container booking do người điều phối dựng lại (health 200 trên `http://localhost:18084/actuator/health`, measured trước khi bắt đầu). Tôi không dựng lại hay tạo lại container nào, không chạy script nào ngoài `scripts/demo-inventory.sh` (qua `beforeAll` của spec, đúng như `events.spec.ts`; người điều phối đã cho phép). Không đụng `web/package.json`, `web/package-lock.json`, `pacts/` (measured: `git status --porcelain` rỗng cho ba đường dẫn này sau các lần chạy).

### Đỏ trước (measured)

Không có đỏ tự nhiên (đúng kế hoạch: e2e viết sau UI). Lần chạy đầu của `booking.spec.ts` xanh ngay: **3 passed (15.0 s)**, từng test 4.4 s, 2.6 s, 4.3 s. Bằng chứng răng nằm ở bảng teeth.

### Xanh (measured)

- **Ba lần chạy liên tiếp toàn bộ bộ e2e** (`npx playwright test`, không biến môi trường nào, không `--grep-invert`, 1 worker): mỗi lần **9 passed**, 0 failed, 0 flaky, 0 skipped; tổng thời gian do Playwright báo 17.9 s, 18.6 s, 17.3 s. Test thứ sáu cũ ("treating an expired hold", chạy `demo-inventory.sh`) lần này đã chạy và xanh cả ba lần (2.0 s, 2.1 s, 2.0 s), nên "6 trên 6" của `events.spec.ts` nay là measured.
- Thời gian từng test (ms; ba lần chạy):

| Test | Lần 1 | Lần 2 | Lần 3 |
|---|---|---|---|
| booking: xác nhận | 2774 | 3595 | 2569 |
| booking: từ chối thẻ | 2442 | 2467 | 2424 |
| booking: hủy khi chờ thanh toán | 4103 | 4047 | 4089 |
| events: anonymous | 238 | 275 | 250 |
| events: browses | 807 | 855 | 774 |
| events: 401 | 857 | 753 | 803 |
| events: signing out | 787 | 764 | 718 |
| events: expired hold | 1963 | 2065 | 2016 |
| events: not open | 740 | 756 | 839 |

  Kế hoạch đoán "khoảng 30 s" cho ba test mới (guess); đo được 2.4 đến 4.1 s mỗi test ba test mới (một phần lớn là đăng nhập Keycloak; `test_ok` tự nó xong sau khoảng 1.2 s, F7).
- `npm run typecheck`, `npm run lint` (oxlint, không in cảnh báo), `npm run build` (132 modules, JS 350.32 kB, CSS 1.43 kB: không đổi so với Task 5 và 6, vì `e2e/` không nằm trong bundle) exit 0. `npm test`: **21 files, 337 tests** (không đổi: `vite.config.ts` đặt `include: ['src/**/*.test.{ts,tsx}']` và `exclude` có `e2e/**`, đọc tệp). `npm run test:pact`: **2 files, 12 tests**.
- `npm run typecheck` **không phủ `e2e/`** (`tsconfig.app.json` chỉ gồm `src`, `tsconfig.node.json` chỉ gồm `vite.config.ts`; measured, đọc tệp). Kiểm tra một lần bằng `npx tsc --noEmit --ignoreConfig --strict --module esnext --moduleResolution bundler --target es2023 --lib es2023,dom --skipLibCheck --types node --verbatimModuleSyntax --erasableSyntaxOnly --noUnusedLocals --noUnusedParameters e2e/support.ts e2e/booking.spec.ts e2e/events.spec.ts`: exit 0, không in gì. Phép kiểm này có răng: một tệp thử có `return 'not a number'` ở hàm `Promise<number>` làm nó in `TS2322` (đã xóa tệp thử). Không đổi tsconfig. oxlint có phủ `e2e/` (chạy ở thư mục `web/` không đối số).
- Dòng dài nhất của log (`awk`, giới hạn 100000): vitest 131, test:pact 161, Playwright (cả bốn log) 153. Không chạy Maven.
- Ảnh: `docs/evidence/phase4c-*.png` có đúng 3 tệp: `phase4c-confirmed.png` 8578 byte, `phase4c-declined.png` 8679 byte, `phase4c-payment-pending.png` 11214 byte; `find docs/evidence -name 'phase4c-*.png' -size +200k` không in gì (measured). Các lần chạy không đặt `E2E_SCREENSHOTS=1` không đổi ảnh (`sha256sum` trước và sau ba lần chạy đầy đủ trùng nhau).
- `web/test-results/` và `web/playwright-report/` nằm trong `.gitignore` gốc (`git check-ignore -v` in dòng 8); `git ls-files web/test-results web/playwright-report` rỗng; không có gì của Playwright được stage.

### Hành vi thật của trình duyệt (measured; lần đầu các đường này chạy trên stack thật)

- POST đi qua proxy Vite (cổng 5173) và gateway trả 202 trong cả ba journey, trình duyệt điều hướng tới `/bookings/<uuid>` (mục "Chưa kiểm" 6 của kế hoạch nay đo được cho đường 202; F15 đã hết là suy luận ở Task 5 và các test này lặp lại nó).
- Khóa Idempotency-Key: POST thành công trong Chromium trên `http://localhost:5173` (chỉ suy ra được rằng `crypto.randomUUID` chạy trong ngữ cảnh an toàn của localhost, inferred từ việc POST có header hợp lệ; không đọc giá trị khóa).
- Tải lại `/bookings/:id` giữ phiên (token nằm trong `sessionStorage` của tab: read-in-repo, `userManager.ts` dòng 11 `userStore: new WebStorageStateStore({ store: window.sessionStorage })`; việc phiên sống sót qua tải lại là measured bởi test 3) và màn hình trở lại đúng trạng thái và đúng bộ đếm (test 3: `page.goto(bookingUrl)` rồi `page.reload()`). **Không** đo: đăng nhập lại từ trạng thái đã đăng xuất rồi quay về `/bookings/:id` (D1, F13: chỉ đọc mã).
- Hủy: "Giữ đặt chỗ" có focus khi hộp xác nhận mở (`toBeFocused` xanh, D13); bấm "Có, hủy đặt chỗ" đi tới "Đã hủy đặt chỗ" trong cửa sổ test_slow và ghế quay lại `available` trong snapshot. Việc nút "Hủy đặt chỗ" hiện lại thoáng chốc sau khi hủy (bàn giao Task 5) tôi **không** quan sát lại; test chờ tiêu đề MỚI, không chờ nút biến mất.
- Ghế trong snapshot (hiệu ứng ở backend): test 1 thấy `sold`; test 3 thấy `held` **trong lúc chờ thanh toán** (đi sang trang sự kiện rồi quay lại), rồi `available` sau khi hủy; test 2 thấy `available` sau khi bị từ chối. **Ở test 2 không quan sát được `held`** (lời từ chối đến rất nhanh sau khi tạo: test 2 cả đăng nhập kéo dài 2.4 s, và F7 cho `test_ok` xong sau 1.2 s; không đo riêng thời gian giữ của `test_declined`, inferred; quá ngắn để điều hướng tới trang sự kiện đáng tin), nên khẳng định "ghế được nhả" của test 2 một mình có thể xanh cả khi ghế chưa bao giờ bị giữ; việc booking thật sự giữ ghế được chứng minh bởi test 1 (`sold`) và test 3 (`held`), không phải bởi test 2.
- Cửa sổ hủy (measured, một lần chạy có đo, đã bỏ mã đo): từ lúc tiêu đề "Đang chờ thanh toán" và bộ đếm hiện, qua trang sự kiện (`held`), trang booking, tải lại, mở hộp xác nhận, kiểm tra focus, tới khi bấm "Có, hủy đặt chỗ": **357 ms**. `test_slow` trả tiền sau 15 s (F6) nên còn dư khoảng 14.6 s (15 s − 0.36 s); thêm ảnh chụp (`E2E_SCREENSHOTS=1`) cộng khoảng 0.3 s (inferred). Nếu bấm hủy quá muộn, server trả 409 và test đỏ ở tiêu đề "Đã hủy đặt chỗ": hành vi đó là mutation 4 bên dưới (cùng triệu chứng).

### Bộ đếm ngược so với hạn thanh toán thật (measured, một lần chạy thăm dò; tệp thăm dò đã xóa)

Các truy vấn DB dưới đây chạy bằng `docker compose exec postgres psql` từ shell của REPL (không qua `ctx_execute`; hook không chặn; chỉ đọc, không chọn `contact_email`). Một spec tạm đặt `test_slow`, chờ PAYMENT_PENDING, đọc bộ đếm bốn lần cách nhau 1 s, ghi các phản hồi GET (header `Date`, `holdExpiresAt`) và chạy **một** truy vấn đọc (`select state, created_at, hold_expires_at, deadline_at, now(), attempts, attention from booking where id = …`; không chọn `contact_email`) trên DB `booking`:

| Số đo | Giá trị |
|---|---|
| Bộ đếm hiển thị (cách nhau khoảng 1.02 s) | `10:00`, `9:59`, `9:58`, `9:57` |
| `createdAt` / PAYMENT_PENDING `updatedAt` | 06:03:30.240552Z / 06:03:30.673453Z (PAYMENT_PENDING sau 0.43 s) |
| `holdExpiresAt` − `createdAt` | 600.206 s (TTL giữ ghế 10 phút, F6) |
| `deadline_at` − `updated_at` (DB) | **120.000 s** (`payment-timeout: PT120S`; trong đời thật là LEAST(120 s, hold − 30 s), ở đây hold còn rất dài) |
| Header `Date` của 6 phản hồi GET | luôn là giây tròn (độ phân giải 1 s), ví dụ `Sun, 27 Dec 2026 06:03:31 GMT` |
| Khóa JSON của GET | 11 khóa, có `holdExpiresAt` (container mới đã phục vụ trường này) |

Kết luận:

- Bộ đếm trên stack thật hoạt động và đếm xuống 1 s mỗi giây (measured). Giá trị đầu `10:00` được đọc lúc 06:03:31.588, tức +1.35 s sau `createdAt` và +1.14 s sau thời điểm bắt đầu giữ ghế (`holdExpiresAt` − 600 s): đúng theo đồng hồ server còn 598.86 s, `ceil` ra `9:59`, nên bộ đếm **cao hơn 1 s** so với sự thật (measured từ các số trong bảng). Hai nguồn sai số cùng chiều (inferred từ mã, không đo riêng): `Date` bị cắt về giây làm độ lệch ước tính sai tới 1 s (ở đây khoảng −0.30 s), và `nowMs` của `BookingPage` chỉ cập nhật mỗi 1 s nên có thể cũ tới 1 s; cận sai số vì thế khoảng 2 s, không phải 1 s. Đồng hồ trình duyệt và server cùng một máy nên độ lệch thật xấp xỉ 0; hiệu chỉnh lệch đồng hồ giữa hai máy **chưa** chạy trên trình duyệt (chỉ có test đơn vị).
- **Bộ đếm là cận trên rất lỏng.** Nó trừ từ 10:00 (hạn giữ ghế) trong khi hạn thanh toán thật chỉ 120 s kể từ khi vào PAYMENT_PENDING: ở thời điểm đo hạn thanh toán còn khoảng 2 phút, bộ đếm còn 10 phút, tức **hiển thị gấp khoảng 5 lần hạn thật** (600 s so với 120 s). Một booking không bao giờ được trả tiền sẽ thất bại với PAYMENT_TIMEOUT khi bộ đếm còn khoảng 8 phút. Chữ hiện tại ("Ghế còn được giữ trong m:ss") đúng với hạn giữ ghế nhưng dễ bị đọc là hạn thanh toán. Đây là điều D4 đã nói ("upper bound"), nay có số đo; **quyết định sản phẩm của người điều phối**: đổi chữ, hoặc bỏ bộ đếm, hoặc lộ `deadline_at` (view không có, và `deadline_at` còn là thời điểm gửi lại ở CONFIRMING, F17). Tôi không đổi gì ở mã sản phẩm.
- Việc hết hạn 120 s **không** được quan sát: `test_slow` trả tiền sau 15 s, và không có token nào giữ PAYMENT_PENDING đến hết hạn trong thời gian cho phép của test. Con số 120 s ở trên là giá trị `deadline_at` trong DB và cấu hình (measured), không phải một lần thấy booking hết hạn (PAYMENT_TIMEOUT vẫn chưa từng xảy ra; một booking đã kết thúc ở trạng thái EXPIRED vì một lý do khác, xem mục ảnh hưởng lên stack dev).

### Ảnh bằng chứng (measured; đã mở từng ảnh bằng công cụ Read)

Mỗi ảnh là `page.locator('main')` (`main` không chứa header nên ảnh không có tên người dùng; không có token hay email trong ảnh, đã mở và đọc từng ảnh). Chụp mới sau khi thêm `width: fit-content` cho h1. Ba ảnh nhỏ, nền trắng, chữ serif mặc định của trình duyệt (app chưa có kiểu chữ riêng); kích thước điểm ảnh (`file`, measured) 1264×111, 1264×111 và 1264×170:

1. `phase4c-confirmed.png`: tiêu đề "Đặt chỗ thành công"; dòng "Ghế C:4:16. Tổng cộng $25.00. Mã tham chiếu 0cc3bddc-dc12-4f71-b661-03b1adabc303."; liên kết "Về danh sách sự kiện".
2. `phase4c-declined.png`: tiêu đề "Đặt chỗ không thành công"; dòng chữ đỏ "Thẻ bị từ chối. Ghế của bạn đã được nhả. Bạn có thể thử lại." (vai trò alert); liên kết "Chọn ghế khác".
3. `phase4c-payment-pending.png`: tiêu đề "Đang chờ thanh toán"; "Ghế của bạn đã được giữ. Khoản thanh toán đang được xử lý (chế độ thử nghiệm)."; "Ghế còn được giữ trong 10:00"; hộp xác nhận hủy "Hủy đặt chỗ này? Ghế của bạn sẽ được nhả." với hai nút "Giữ đặt chỗ" và "Có, hủy đặt chỗ".

Vòng focus của h1 **không** hiện ở ảnh 1 và 2 (focus vào h1 là theo mã, sau một cú nhấp chuột của người dùng; trình duyệt không bật `:focus-visible`; measured bằng hai ảnh, chỉ Chromium). Nút "Giữ đặt chỗ" có focus theo test (`toBeFocused`) nhưng vòng focus cũng không hiện ở ảnh 3 vì cùng lý do. Mã đã có quy tắc `:focus-visible`; ảnh không chứng minh nó.

### Teeth (measured)

Các tệp xanh đã `git add` trước. Mỗi mutation: sửa một chỗ, chạy `npx playwright test e2e/booking.spec.ts -g "<tên>"`, `git checkout --` tệp, `git diff -- <tệp>` rỗng (0 byte, đã kiểm sau từng mutation). **Cả bốn mutation đều làm đỏ test có tên, đúng chỗ.**

| # | Mutation | Kết quả |
|---|---|---|
| 1 | `paymentModes.ts`: mục "Thẻ bị từ chối" mang token `test_ok` (kế hoạch) | test 2 đỏ sau 31.7 s: `getByRole('heading', { name: 'Đặt chỗ không thành công' })` không thấy; ngữ cảnh lỗi (`error-context.md`) cho thấy trang đang hiện tiêu đề "Đặt chỗ thành công" của ghế C:4:16. Tức booking đã thật sự được xác nhận, không phải đỏ vì không bấm được radio. |
| 2 | `useBookingFeed.ts`: `stopPolling` dừng ngay khi có dữ liệu đầu (`data !== undefined \|\| 404`) (kế hoạch) | test 1 đỏ sau 31.3 s: tiêu đề "Đặt chỗ thành công" không thấy; trang kẹt ở "Đang giữ ghế cho bạn" (PENDING, trạng thái chưa kết thúc). |
| 3 | `HoldCountdown.tsx`: trả `null` (thêm; chứng minh khẳng định "bộ đếm hiện" của test 3) | test 3 đỏ sau 7.7 s ở `getByText(/^Ghế còn được giữ trong \d+:\d{2}$/)` (timeout 5000 ms). |
| 4 | `CancelControl.tsx`: "Có, hủy đặt chỗ" không gọi `onConfirm` (thêm) | test 3 đỏ sau 33.0 s ở tiêu đề "Đã hủy đặt chỗ"; trang hiện "Đặt chỗ thành công" (booking được trả tiền sau 15 s). |

**Không có răng** cho các khẳng định ghế "được nhả" (test 2 và 3): không có mutation nào ở phía web làm backend không nhả ghế. Chúng bắt được lỗi "không nhả" (ghế sẽ còn `held` và test đỏ), và test 3 đã chứng minh ghế từng `held`; nhưng tôi **không** thử làm hỏng backend. Mutation 1, 2 và 4 mỗi lần để lại một booking CONFIRMED và một ghế `sold` trên stack dev, được dọn bởi lần `demo-inventory.sh` kế tiếp.

### Lệch so với kế hoạch (Task 7)

1. **Ảnh thứ ba tên `phase4c-payment-pending.png`, không phải `phase4c-cancelled.png`.** Lời dặn của người điều phối yêu cầu bộ đếm hiện trong ảnh PAYMENT_PENDING và đúng ba ảnh. Ảnh chụp lúc hộp xác nhận hủy đang mở ở PAYMENT_PENDING (bộ đếm và luồng hủy trong một ảnh); màn "Đã hủy đặt chỗ" chỉ là một tiêu đề và một dòng, và hiệu ứng ở backend của nó được khẳng định bằng test, không cần ảnh. **Task 8 (README, `docs/architecture/phase-4c-ui.md`) phải dùng ba tên: `phase4c-confirmed.png`, `phase4c-declined.png`, `phase4c-payment-pending.png`.**
2. **Lỗi kế hoạch: cổng ở Task 7 và Task 8 chạy `find ../docs/images` và `find docs/images`**, nhưng D16 đặt ảnh ở `docs/evidence/`; `docs/images` không tồn tại (measured: `ls` báo no such file), nên `find` chỉ in lỗi ra stderr và không in gì ra stdout: phép kiểm kích thước ở Task 7 không kiểm gì, và phép đếm ở Task 8 sẽ ra 0 thay vì 3. Tôi dùng `find docs/evidence -name 'phase4c-*.png' -size +200k` (rỗng) và đếm `phase4c-*.png` (3). Task 8 nên sửa hai lệnh đó.
   Cùng loại lỗi, **nặng hơn ở Task 8: ba cổng dùng ref `main`** (`git diff --stat main -- web/package.json web/package-lock.json`, `git diff --name-only main -- pacts`, `git diff main | grep -iE "password|secret|token="`). Repo không có nhánh cục bộ `main` (có `master`; `git branch -a`) nên `git diff main` in `fatal: bad revision 'main'` (measured, lần tôi chạy cổng này); `| wc -l` ra 0 và `| grep` không có đầu vào, tức cả ba cổng xanh mà không kiểm gì. Ref dùng được là `origin/main` (`git rev-parse --verify origin/main` = 39ec04a, đúng HEAD mà kế hoạch ghi). Đo với `origin/main` sau commit Task 7 (measured): `git diff --stat origin/main -- web/package.json web/package-lock.json` rỗng; `git diff --name-only origin/main -- pacts` chỉ có `pacts/ticketpool-web-booking-rest.json` (tên đã khác kế hoạch từ Task 6); quét `password|secret|token=` trên dòng thêm vào (bỏ `graphify-out` và ảnh) chỉ trúng tham số `password` của `loginAs` chuyển từ `events.spec.ts`, định danh `paymentToken` và chữ của chính kế hoạch (không có bí mật thật). Thêm: trong cổng Task 8 "8 passed (5 + 3)" nay là **9 passed** (bộ đầy đủ, gồm test "treating an expired hold"; không còn `--grep-invert`).
3. **Test 3 dài hơn kế hoạch** (mỗi bước thêm đều nằm trong cửa sổ 357 ms): kiểm ghế `held` ở trang sự kiện trong lúc chờ thanh toán (để "ghế `available` lúc cuối" không rỗng nghĩa), `page.goto(bookingUrl)` **và** `page.reload()` (kế hoạch chỉ có `reload`), kiểm "Giữ đặt chỗ" có focus, và ảnh chụp lúc hộp xác nhận mở. Cả ba test kết thúc bằng một khẳng định về ghế, nên không còn ghi muộn nào của saga có thể đua với lần reset kho của `events.spec.ts`.
4. **`pickLastAvailableSeat` đọc `data-seat` của ghế cuối trước rồi bấm đúng ghế đó theo `data-seat` và khẳng định `aria-pressed="true"`**, thay vì giữ locator `.last()` (locator đó được tính lại mỗi lần và có thể trỏ sang ghế khác sau khi snapshot đổi). Hàm trả đúng khóa ghế đã bấm.
5. **Test 1 đi từ "Về danh sách sự kiện" qua danh sách rồi mới vào sự kiện** (hành động tiếp theo của CONFIRMED là `/`, không phải `/events/:id`). Kế hoạch ghi "back on the event".
6. **Chuỗi lấy từ `text.ts` (D14)**, tên role có `exact: true` ("Hủy đặt chỗ" là chuỗi con không phân biệt hoa thường của "Có, hủy đặt chỗ"); bộ đếm khớp bằng regex dựng từ `countdownText.remaining` (không chép chữ). Chuỗi cố định trong spec chỉ còn `'$25.00'`, tên sự kiện, `alice` và các mã dịch vụ (`Hòa nhạc Mùa Xuân`, `alice-dev` là dữ liệu dev công khai, đã có sẵn ở `events.spec.ts`).
7. **Không thêm `retries`** (retry sẽ che một test flaky); `workers: 1` như D15.
8. **Cổng chuyển thành thủ công cho e2e**: `npm run typecheck` không phủ `e2e/` (xem trên).

### Ảnh hưởng lên stack dev (measured trừ khi ghi khác)

- Mỗi lần `beforeAll` (và test "treating an expired hold") chạy `demo-inventory.sh`: đặt lại mọi ghế của sự kiện `e0000000-0000-4000-8000-000000000001`. **Hai ghế C:4:13 và C:4:16 trước đó SOLD (do các spike) nay là AVAILABLE, trong khi các booking đã bán chúng vẫn là CONFIRMED** trong DB booking (inferred: script chỉ ghi bảng `seat` của inventory; không kiểm DB booking sau đó). Booking và kho ghế vì thế không còn khớp cho hai ghế đó; việc dọn là quyết định của người điều phối.
- Số booking tôi tạo trên stack dev: **20** (đếm bằng một truy vấn đọc DB `booking`, `created_at > 06:00Z`, nhóm theo trạng thái; khớp với số test đã chạy: 3 lần chạy đầu + 1 thăm dò + 4 teeth + 3 chạy ảnh + 9 ba lần chạy đầy đủ). Theo trạng thái cuối (measured, truy vấn lúc 06:11Z): CONFIRMED `test_ok` 7, CANCELLED `test_slow` 6, FAILED `CARD_DECLINED` 5 (`test_declined`), CONFIRMED `test_slow` 1, **EXPIRED `test_slow` 1**. Không còn booking nào ở trạng thái chưa kết thúc.
- **Booking EXPIRED duy nhất** (id bắt đầu bằng `53abda37`): tạo 06:06:00.1, `updated_at` 06:06:16.8 (tức khoảng 16.7 s sau khi tạo, ngay sau khi `test_slow` trả tiền ở giây thứ 15), `hold_expires_at` danh nghĩa 06:16:00 và hạn thanh toán 06:08:00: **không phải hết hạn do đồng hồ**. Nguồn gốc (inferred từ thời điểm, không truy vết saga): đây là booking của lần chạy mutation 3 (bộ đếm trả `null`), bị bỏ dở ở PAYMENT_PENDING khi test đỏ ở giây thứ 7.7; lần chạy mutation 4 ngay sau đó chạy `demo-inventory.sh` trong `beforeAll`, xóa hold của ghế trong bảng `seat`, và khi tiền đến thì xác nhận không còn giữ được ghế, nên booking kết thúc EXPIRED. Hệ quả thực hành: **một lần chạy e2e đỏ giữa chừng để lại một booking đang chờ, và lần reset kho của lần chạy kế tiếp làm hỏng nó**; cũng là một lần EXPIRED được thấy ở DB (không qua UI, không qua hạn thời gian). Tôi không kiểm khoản thanh toán của booking này đã được hoàn hay chưa (không truy vấn DB payment).
- Trạng thái kho cuối cùng: lần chạy đầy đủ thứ ba kết thúc bằng test "treating an expired hold" rồi một test chỉ đọc, nên kho đang ở **trạng thái demo** (A:1:1 và A:1:2 HELD 1 giờ kể từ lần reset đó, A:1:3 SOLD, A:1:4 hết hạn giữ, mọi ghế khác AVAILABLE); inferred từ thứ tự test (không truy vấn lại kho).

### Chưa kiểm (Task 7)

- Chỉ Chromium (một dự án), chỉ trên trình duyệt headless qua `npm run dev` của Vite (có StrictMode), không có build sản xuất, không có CI (D15). Không có trình đọc màn hình: "announced" vẫn chỉ được kiểm ở mức role và nội dung.
- Không chạy: `test_refund_fails`, `test_random`, màn hình EXPIRED (booking EXPIRED của mục trên chỉ được thấy trong DB, không qua UI), HOLD_TIMEOUT, PAYMENT_TIMEOUT, `attention`, 401 giữa phiên, đăng nhập lại rồi quay về `/bookings/:id`, hai tab, mất mạng giữa POST (kho khóa Idempotency-Key và nút "Gửi lại đúng yêu cầu vừa rồi" chỉ có test đơn vị).
- Hiệu chỉnh lệch đồng hồ giữa trình duyệt và server khác máy; hạn thanh toán 120 s hết hạn thật (xem trên).
- Cửa sổ hủy 357 ms đo một lần (mã đo đã gỡ), tức độ ổn định về thời gian dựa trên 5 lần chạy xanh của `booking.spec.ts` (1 đầu, 1 có ảnh, 3 đầy đủ; chưa tính các lần chạy teeth đỏ có chủ ý và lần thăm dò) và không có lần nào flaky; không phải bằng chứng cho tải nặng hơn hay máy chậm hơn.
- Không đo dung lượng ảnh trên màn hình độ phân giải khác (ảnh rộng 1264 px, `deviceScaleFactor` 1).

## Task 7b – Đếm ngược theo hạn thanh toán thật (2026-12-27)

Task này không có trong kế hoạch. Người điều phối thêm sau số đo của Task 7: bộ đếm hiện 10:00 ("Ghế còn được giữ trong") trong khi server cho booking chưa trả tiền thất bại sau khoảng 2:00. Bộ đếm dài gấp năm lần hạn thật là lỗi người dùng thấy được, nên bộ đếm phải đếm tới hạn thanh toán thật. Một commit duy nhất (Java, web, pact, e2e, ADR) vì pact và kiểu dữ liệu phải đổi cùng lúc. Lệnh Maven chạy qua `bash /tmp/tp-4b2/bg.sh t4c7b* ...` (nền), lệnh web trong `web/`; log nằm ngoài repo.

### Quyết định cũ bị thay thế (kế hoạch không sửa; mục Task 1 và Task 7 phía trên giữ nguyên làm lịch sử)

| Cũ | Mới |
|---|---|
| D7: view lộ `holdExpiresAt` (hạn giữ ghế) cho bộ đếm | **Bỏ** `holdExpiresAt` khỏi view (không còn ai dùng; trừ trước, cộng sau). Thêm `paymentDeadline` = `deadline_at`, **chỉ** khi `state = PAYMENT_PENDING`, các trạng thái khác `null`. |
| D4: bộ đếm là cận trên, nhãn "Ghế còn được giữ trong", dòng hết giờ nói "hết thời gian giữ ghế" | Bộ đếm đếm tới `paymentDeadline`; nhãn "Thời gian còn lại để hoàn tất thanh toán: m:ss"; dòng hết giờ "Đã hết thời gian thanh toán. Đang chờ máy chủ xác nhận kết quả." Phần còn lại của D4 giữ nguyên: chỉ hiển thị, bù lệch đồng hồ theo header `Date`, nằm ngoài vùng live, ở 0 vẫn poll tiếp, UI không tự đổi trạng thái. |

### Hạn thanh toán: `deadline_at` có đúng là lúc Deadline làm hỏng khoản thanh toán không

Đã đọc (read-in-repo, không phải suy đoán):

- `Saga.paymentPending`: đầu vào `Deadline` đi tới `startRefund(FAILED, PAYMENT_TIMEOUT, ReleaseSeats)`; `PaymentSucceeded` đi tới CONFIRMING, `PaymentFailed` tới FAILED, `Cancel` tới REFUNDING. Đầu vào khác là `Transition.ignored`, mang `DeadlineRule.UNCHANGED` (`Transition` ép điều đó).
- `SeatsHeld` ở PENDING vào PAYMENT_PENDING với `PAYMENT_WINDOW`; `BookingRepository.apply` ghi `deadline_at = LEAST(now() + payment-timeout, hold_expires_at − payment-margin)` bằng đồng hồ Postgres. Cột chỉ đổi khi rời trạng thái hoặc qua `postpone` (xem dưới), nên trong PAYMENT_PENDING nó là hạn đó.
- `DeadlineService.expire` chỉ chạy `Deadline` khi `booking.due() && !booking.attention()`; `due` = `deadline_at <= now()` do SQL tính. `attention` chỉ đặt trong `Saga.resend` (CONFIRMING và REFUNDING), không bao giờ ở PAYMENT_PENDING. Ở CONFIRMING và REFUNDING `deadline_at` là hạn trả lời hoặc giờ gửi lại: người dùng không làm được gì trước nó, nên view giấu (`BookingViewTest` ghim).

Đo trên booking thật (measured, probe Playwright tạm, đã xóa; `test_slow`, một booking PAYMENT_PENDING còn sống, truy vấn `docker compose exec postgres psql` chỉ đọc, không chọn `contact_email`): `extract(epoch from deadline_at − updated_at)` = **120** ở cả hai lần truy vấn (+0 s và +10 s); JSON GET có đúng 11 khóa (`id, eventId, seats, state, outcome, failureCode, paymentDeadline, amountMinor, currency, createdAt, updatedAt`, không có `holdExpiresAt`) và `paymentDeadline` = `2026-12-27T06:34:00.627393Z`, **bằng từng ký tự** với `deadline_at` trong DB; `updatedAt` = `06:32:00.627393Z`.

Ngoại lệ của "đúng lúc đó" (inferred từ mã, không đo): (1) job quét mỗi `booking.deadline.interval` = PT5S, nên bước `Deadline` chạy ở nhịp đầu tiên sau hạn, trễ tối đa khoảng 5 s; (2) bước đó đưa booking sang REFUNDING(FAILED) trước, FAILED chỉ sau khi hoàn tiền xong; (3) `PaymentSucceeded` đến trước nhịp đó thắng (CONFIRMING); (4) nếu bước `Deadline` ném lỗi, `postpone` đẩy `deadline_at` thêm `retry-delay`, khi đó `paymentDeadline` đã qua và sẽ nhảy sang giờ thử lại (hiếm, không có test). **Không đo**: một booking thật sự hết hạn ở giây 120 (`test_slow` trả tiền ở giây 15 và không có token nào giữ PAYMENT_PENDING đến hết hạn; PAYMENT_TIMEOUT vẫn chưa từng thấy trên stack thật).

### Java (services/booking)

- `Booking` có thêm `Instant deadlineAt` (sau `holdExpiresAt`). Ba chỗ `new Booking(` (grep): `BookingRepository.toBooking` và hai chỗ trong `SagaSamples` (`booking` và `applied`, truyền `null`: saga không đọc nó); `COLUMNS` thêm `BOOKING.DEADLINE_AT`.
- `BookingView`: bỏ `holdExpiresAt`, thêm `paymentDeadline` = `state == PAYMENT_PENDING ? deadlineAt : null`.
- Test sửa: `CreateBookingTest` và `AccessTest` (tập khóa), `BookingViewTest` viết lại (6 ca: có hạn ở PAYMENT_PENDING và bằng cột; null ở PENDING, CONFIRMING, REFUNDING **dù `deadline_at` có giá trị** (test khẳng định seed có hạn nên null là quyết định của view); null sau khi kết thúc; không còn `holdExpiresAt`); `BookingRepositoryTest` thêm ba khẳng định `deadlineAt` (insert, apply, tham số `PAYMENT_WINDOW`) và một test `findCarriesTheDeadlineColumnAndNullWhereTheRowHasNone`. `BookingWebPactVerificationTest` **không đổi**: state PAYMENT_PENDING đã seed `.hold(LATER).deadline(SOON)` từ Task 6 (răng ở dưới).

| Lần chạy | Kết quả (measured) |
|---|---|
| Đỏ 1, `t4c7b-red` (`-Dtest=CreateBookingTest,AccessTest,BookingViewTest`) | `Tests run: 22, Failures: 8`: `AccessTest.theOwnerReadsHerBooking:33` và `CreateBookingTest.createReturns202WithLocationAndAPendingView:46` (tập khóa: `holdExpiresAt` thừa, `paymentDeadline` thiếu); sáu ca `BookingViewTest` đều đỏ ("the key is present" false, và "the seat hold ..." tức `holdExpiresAt` vẫn còn). Đỏ vì thiếu khóa, không phải NPE. |
| Đỏ 2, `t4c7b-red2` (`BookingRepositoryTest`) | Lỗi biên dịch: 4 chỗ `cannot find symbol: method deadlineAt()` (dòng 108, 126, 127, 275). |
| Xanh, `t4c7b-green` (`CreateBookingTest, AccessTest, BookingViewTest, BookingRepositoryTest, Saga*Test`) | `Tests run: 209, Failures: 0`, BUILD SUCCESS. |

Răng (measured; bản xanh đã `git add` trước; sau mỗi lần `git checkout --` và `git diff` của tệp = 0 byte):

| # | Đột biến | Kết quả |
|---|---|---|
| A | `BookingView.of`: lộ `deadlineAt` cả ở CONFIRMING (`PAYMENT_PENDING \|\| CONFIRMING`) | `BookingViewTest`: 6 chạy, **1 đỏ**: ca tham số `[2]` (CONFIRMING), thông báo "a resend or reply deadline is not a payment deadline". |
| B | `BookingView.of`: luôn truyền `b.deadlineAt()` | 6 chạy, **3 đỏ**: `[1]` PENDING, `[2]` CONFIRMING, `[3]` REFUNDING. |

Cổng đầy đủ (measured, `bash /tmp/tp-4b2/bg.sh t4c7b -pl services/booking -am verify`): `exit=0`, libs/messaging `Tests run: 62`, booking `Tests run: 560, Failures: 0, Errors: 0, Skipped: 0`, BUILD SUCCESS, Total time 03:11 min. 560 = 554 (sau Task 6) − 1 (`BookingViewTest` cũ) + 6 (`BookingViewTest` mới) + 1 (`BookingRepositoryTest`). Dòng log dài nhất (`awk`): 639 ký tự (giới hạn 100000). Sau `verify`, `pacts/booking-payment.json` và `pacts/booking-seat-inventory.json` lại hiện sửa (`git ls-files --eol`: `w/mixed`, CRLF do pact-jvm trên Windows; `git diff --stat` rỗng nội dung); đã `git checkout --` hai tệp đó, `git diff --exit-code -- pacts` thoát 0 sau đó.

### Web

- `types.ts`: `paymentDeadline: string | null` thay `holdExpiresAt`. `fixtures.ts`: bỏ hai hằng `*_HOLD_EXPIRES_AT`, thêm `SLOW_PAYMENT_DEADLINE` (`2026-12-27T04:00:19.751640Z` = `updatedAt` của dòng PAYMENT_PENDING + 120 s, đặt tay theo số đo 120 s ở trên); mọi dòng dây khác `paymentDeadline` là `null` (kể cả REFUNDING và CANCELLED, nơi `deadline_at` có giá trị).
- `HoldCountdown.tsx` đổi tên thành `PaymentCountdown.tsx` (prop `deadline`, lớp CSS `payment-countdown`), `secondsLeft(deadlineIso, ...)`; logic lệch đồng hồ theo `Date` không đổi. `text.ts`: `countdownText.remaining` = `Thời gian còn lại để hoàn tất thanh toán: ${clock}`; `countdownText.timeUp` = "Đã hết thời gian thanh toán. ..." (xem lệch 2).
- `BookingPage.test.tsx`: bộ chọn nhãn lấy từ `countdownText.remaining('')` (bản cũ chép chữ `/^Ghế còn được giữ trong /`: sau khi đổi nhãn, hai test "không có bộ đếm" sẽ xanh rỗng nghĩa); thêm một test PAYMENT_PENDING với `paymentDeadline: null`.

Đỏ (measured, `t4c7b-web-red.log`): `npm run typecheck` 10 lỗi (`TS2305` thiếu `SLOW_HOLD_EXPIRES_AT` hoặc `TS2339`/`TS2353` thiếu `paymentDeadline`); vitest `Tests 1 failed | 337 passed (338)`: "is not inside a live region and reaches 0:00 plus the time-is-up sentence on the server clock" (trang vẫn đọc `holdExpiresAt`, không dựng bộ đếm). Các test khẳng định "không có bộ đếm" xanh ngay từ đầu (khẳng định vắng mặt không đỏ tự nhiên); răng của chúng ở M1 và M3. Xanh: typecheck, lint, vitest **21 files, 338 tests** (337 cũ + 1 mới).

Răng web (measured, `BookingPage.test.tsx`, 42 test; `git checkout --` sau mỗi lần, diff 0):

| # | Đột biến | Kết quả |
|---|---|---|
| M1 | `BookingPage`: bỏ điều kiện `state === 'PAYMENT_PENDING'` | 1 đỏ: "renders no countdown outside PAYMENT_PENDING" |
| M2 | `secondsLeft`: bỏ `skewMs` | 1 đỏ: test 0:00 trên đồng hồ server |
| M3 | bộ đếm đếm tới `createdAt` thay `paymentDeadline` | 3 đỏ: test 0:00 và hai test "không có bộ đếm" |

### Pact

`booking.pact.test.ts`: mọi thân booking có `paymentDeadline`: matcher instant cho GET PAYMENT_PENDING, `null` đúng chữ cho tạo (PENDING), CONFIRMED, FAILED và hủy (REFUNDING: ở đó `deadline_at` có giá trị trong DB, nên `null` là điểm ghim thật). Tệp `pacts/ticketpool-web-booking-rest.json` xóa rồi sinh lại.

- Ổn định từng byte (measured): A = xóa rồi `test:pact`; B = chạy lại đè lên A; C = xóa rồi chạy; `cmp` A=B, A=C trùng; lần `test:pact` của cổng cuối và lần `verify` Maven cũng không đổi tệp (`cmp` với A). 19655 byte, md5 `48582c15a1a6169f37a06606a2ce8839`, 0 byte CR, `grep -c holdExpiresAt` = 0, `grep -c paymentDeadline` = 6 (năm thân và một matcher).
- Provider (`t4c7b-prov`, `BookingWebPactVerificationTest` + `BookingCommandPactVerificationTest`): `Tests run: 14, Failures: 0` (8 + 6).

| # | Đột biến (một lần chạy `BookingWebPactVerificationTest`, 8 ca) | Kết quả (measured) |
|---|---|---|
| P1 | view bỏ hẳn thành phần `paymentDeadline` (record và `of`) | **5 đỏ**: tạo, GET PAYMENT_PENDING, GET CONFIRMED, GET FAILED, hủy; thông báo `Actual map is missing the following keys: paymentDeadline`. Ba ca còn lại (404 không tồn tại, hủy CONFIRMED 409, khóa dùng lại 422) không có thân booking. |
| P2 | state PAYMENT_PENDING seed không có `.deadline(SOON)` | **1 đỏ** (GET PAYMENT_PENDING): `$.paymentDeadline Expected null to match '^\d{4}-...Z$'` |
| P3 | view luôn truyền `b.deadlineAt()` | **2 đỏ**: hủy (REFUNDING có hạn trả lời trong DB) và tạo (PENDING có hạn giữ ghế): `Expected '2026-12-27T06:29:05.666953Z' (String) to be equal to null (Null)` |

### e2e và số đo trên trình duyệt

Container `booking` dựng lại và tạo lại **chỉ** bằng hai lệnh người điều phối cho phép (`... --profile core build booking`, 64 s, `exit=0`; `up -d --no-deps booking`); sau 60 s `/actuator/health` = `UP`. `docker ps` sau đó: tám container `ticketpool-*` còn lại giữ nguyên thời gian chạy (gateway 4 giờ, kafka 17 giờ, ...); mười một container `ziptrip-*` không đụng tới. Dùng `docker compose exec postgres psql` chỉ để đọc.

Số đo một lần chạy (measured; probe tạm `web/e2e/probe-7b.spec.ts`, đã xóa, `test_slow`, đọc bộ đếm bằng trình duyệt rồi truy vấn DB ngay sau đó; đồng hồ trình duyệt và Docker cùng một máy):

| Thời điểm | Bộ đếm hiển thị | Hạn thật theo DB trừ đồng hồ máy chủ trình duyệt lúc đọc | Chữ đúng nếu `ceil` |
|---|---|---|---|
| +0 s (ngay khi tiêu đề "Đang chờ thanh toán" hiện, 06:32:01.366) | `2:01` | 119.261 s | `2:00` |
| +10 s (06:32:11.621) | `1:51` | 109.006 s | `1:50` |

Bộ đếm hai lần đều **cao hơn thật 1 s**, và hiệu hai lần đọc (10 s) đúng bằng thời gian trôi 10.255 s (làm tròn `ceil`). Nguyên nhân thấy được trong số liệu: phản hồi GET PAYMENT_PENDING đầu tiên có header `Date: Sun, 27 Dec 2026 06:32:00 GMT` (cắt về giây) trong khi trình duyệt nhận nó lúc 06:32:00.992, nên độ lệch ước tính khoảng −0.99 s trong khi độ lệch thật xấp xỉ 0 (cùng một máy, inferred); cộng thêm `nowMs` của trang chỉ cập nhật mỗi giây (đọc từ mã). Đây là sai số đã nêu ở Task 7, không đổi ở đây (luật: logic lệch đồng hồ giữ nguyên). Hệ quả cho test: **bộ đếm có thể mở đầu ở `2:01`** (thấy đúng ở lần đo này).

`booking.spec.ts` test 3: khẳng định đầu tiên về bộ đếm là `toBeVisible` tự thử lại với `^<nhãn>(?:2:00|1:5\d)$` (nhãn dựng từ `countdownText`), không phải một lần đọc `≤ 2:00`: lần đọc `2:01` của số đo trên sẽ làm bản "một lần đọc" đỏ, còn bản thử lại qua ở giây kế tiếp. Nó không bao giờ khớp `10:00` hay mọi giá trị dưới `1:50` hoặc trên `2:00`. Sau `reload` vẫn dùng mẫu `\d+:\d{2}` chung.

- `booking.spec.ts` (3 test): `3 passed (12.9 s)`. Răng: cộng 480 s vào đích của `secondsLeft` trong `PaymentCountdown` (inferred: bộ đếm hiện khoảng `10:00`, đúng lỗi gốc) làm test 3 đỏ sau 7.6 s ở `booking.spec.ts:108`: `Locator: getByText(/^Thời gian còn lại để hoàn tất thanh toán: (?:2:00|1:5\d)$/)`, `Expected: visible`, `element(s) not found`; khôi phục, `git diff` = 0. Lần đỏ này bỏ lại một booking `test_slow` được trả tiền sau 15 s (CONFIRMED, ghế bán), `demo-inventory.sh` của lần chạy sau dọn.
- Ảnh `docs/evidence/phase4c-payment-pending.png` chụp lại bằng `E2E_SCREENSHOTS=1 ... -g "cancelling while waiting"` (một test; hai ảnh kia không đổi, `git status` chỉ báo ảnh này): 11496 byte, 1264×170, đã mở bằng công cụ Read: tiêu đề "Đang chờ thanh toán", dòng "Ghế của bạn đã được giữ. Khoản thanh toán đang được xử lý (chế độ thử nghiệm).", `Thời gian còn lại để hoàn tất thanh toán: 2:00`, hộp xác nhận hủy với hai nút. Không có tên người dùng hay email trong ảnh.
- Toàn bộ e2e ba lần liên tiếp (`npx playwright test`, không biến môi trường, 1 worker): **9 passed** ở cả ba lần (18.1 s, 17.2 s, 18.1 s), không flaky, không bỏ qua; test 3 mất 4.2 s, 4.1 s và 4.9 s. Dòng log dài nhất 153 ký tự.
- Booking tôi tạo trên stack dev từ lúc dựng lại (measured, truy vấn đọc, `created_at > 06:31Z`): 15 (CANCELLED `test_slow` 6, CONFIRMED `test_ok` 4, CONFIRMED `test_slow` 1, FAILED `test_declined` 4). Kho ghế sau lần chạy đầy đủ thứ ba ở trạng thái demo (inferred từ thứ tự test).

### Cổng web (measured)

`npm run typecheck`, `npm run lint`, `npm run build` thoát 0 (JS 350.34 kB); `npm test` **21 files, 338 tests**; `npm run test:pact` **2 files, 12 tests**. `git diff --exit-code -- web/package.json web/package-lock.json` thoát 0. `npm run typecheck` không phủ `e2e/` (Task 7), nên kiểm riêng `npx tsc --noEmit --ignoreConfig --strict ... e2e/support.ts e2e/booking.spec.ts e2e/events.spec.ts` (lệnh đầy đủ ở mục Task 7): exit 0, không in gì. Dòng log dài nhất: typecheck 21, lint 16, vitest 131, pact 161, build 59 ký tự.

### Lệch so với yêu cầu của người điều phối và kế hoạch

1. **Một commit**, không tách (pact, kiểu web và view Java đổi cùng lúc; không có lý do tách).
2. **Dòng "hết giờ" đổi chữ**: yêu cầu nói giữ câu "time is up, waiting for the server", nhưng câu cũ nói "hết thời gian **giữ ghế**" và sẽ sai (hạn giữ ghế còn dài sau hạn thanh toán). Giữ hành vi và cấu trúc câu, đổi danh từ thành "thời gian thanh toán".
3. **Đổi tên** `HoldCountdown` thành `PaymentCountdown` cùng tệp, prop và lớp CSS (tên cũ nói dối); `countdown.ts` đổi tên tham số.
4. **Khẳng định e2e tự thử lại** thay cho một lần đọc "giữa 1:50 và 2:00" (xem trên: số đo thật cho `2:01`). Cận dưới 1:50 giữ; cận trên cho phép `2:01` thoáng qua đã tự hết trong 1 s.
5. **`BookingWebPactVerificationTest` không sửa**: seed PAYMENT_PENDING đã mang hạn từ Task 6; răng P2 chứng minh nó cần thiết.
6. **Kế hoạch Task 8 và các tài liệu còn nói `holdExpiresAt`, `HoldCountdown`, "Seats held for"**: không sửa kế hoạch; mục Task 1 và Task 7 của ADR này giữ nguyên làm lịch sử. `docs/architecture/phase-4b2-booking.md` dòng 30 (danh sách khóa của view) đã cũ từ Task 1 và nay thiếu `paymentDeadline`: tệp ngoài danh sách của task này, báo cáo cho người điều phối. Task 8 (README, `docs/architecture/phase-4c-ui.md`) phải mô tả bộ đếm tới `paymentDeadline` và ảnh `phase4c-payment-pending.png` mới.
7. Lỡ chạy `npx prettier --version` (không có trong `node_modules`): npx tải prettier 3.10.3 (12 MB) vào bộ nhớ đệm `_npx` của npm, **ngoài repo**; đã xóa đúng thư mục đó. Không có tệp nào của repo đổi (`git status`).

### Chưa kiểm (Task 7b)

- Booking thật sự hết hạn ở giây 120 và đi tới PAYMENT_TIMEOUT (cả đường `postpone` ở ngoại lệ 4).
- Lệch đồng hồ giữa trình duyệt và server khác máy trên trình duyệt thật (chỉ có test đơn vị và một lần đo cùng máy). Sai số +1 s của bộ đếm chỉ đo ở hai điểm của một lần chạy; tần suất của lần đọc đầu `2:01` trên nhiều lần chạy không đo (ba lần chạy đầy đủ và các lần chạy lẻ đều xanh nhờ khẳng định tự thử lại, không ghi lại giá trị đầu).
- Hold ngắn hơn 150 s (hạn = hold − 30 s): có test ở tầng repository (`BookingRepositoryTest`, đã có từ trước), không có trên trình duyệt.
- Chỉ Chromium, `npm run dev`, không CI, như Task 7.

## Task 8 – Tài liệu, đóng ADR, cổng cuối (2026-12-27, nhánh feat/phase4c-ui, HEAD lúc bắt đầu e10318a)

Lệnh Maven chạy qua `bash /tmp/tp-4b2/bg.sh t4c8 test` (nền, `ctx_execute`; log `/tmp/tp-4b2/t4c8.log`, ngoài repo); lệnh web chạy trong `web/`, log ở `/tmp/tp-4b2/t4c8-*.log`; e2e chạy sau `source /tmp/tp-4b2/env.sh`. Task này chỉ đổi tài liệu và ADR: không đụng `web/src`, `services/`, pact, `web/package.json` và `web/package-lock.json`. Không đụng container nào, không chạy `docker build`. Thứ tự chạy: Maven trước (e2e có cửa sổ hủy ngắn, nên không chạy cùng Testcontainers), rồi các cổng web, rồi e2e.

### Tệp đã đổi

| Tệp | Việc |
|---|---|
| `docs/architecture/phase-4c-ui.md` (mới) | tiếng Việt như các trang cùng thư mục: ba sơ đồ tuần tự (đường vui, thẻ bị từ chối, hủy), bảng trạng thái sang màn hình lấy từ `presentBooking.ts` và `text.ts`, bảng mã lỗi và lỗi HTTP, sơ đồ component và hook, quyết định đáng biết, chứng cứ, ba ảnh, giới hạn, bản đồ tới code. Nói rõ trên trang rằng các sơ đồ chưa render thử (không có `mmdc`, ổ C đầy 99%). |
| `docs/architecture/README.md` | một hàng mới, tiêu đề sơ đồ hệ thống thành "sau giai đoạn 4c" (nhãn cạnh web thêm bookings, một câu nói 4c không thêm service), hai hàng bản đồ code (UI đặt vé, ADR 0011). |
| `docs/architecture/phase-4b2-booking.md` dòng 30 | danh sách khóa của view: mười một khóa có `paymentDeadline` (dòng đó cũ từ Task 1). Dòng 135 (545 test, tổng 857) giữ nguyên: đó là kết quả chạy cuối của 4b-2, đúng với thời điểm đó. |
| `README.md` | bảng Status (4c: done), mục mới "UI: hold and pay flow" với ba ảnh, số test, số pact, lệnh e2e; số test ở mục messaging (booking 560, tổng 872); dòng Pact (thêm cặp web và booking); dòng Tests; mục Limits (bỏ "headless"); phần tiếng Việt (cập nhật "Hiện có" và "Chưa có"). Mỗi phần giữ ngôn ngữ của nó. |
| `docs/adr/0008-…md` | thêm khối `## Errata 4c` với E24 (view có `paymentDeadline`). Thân ADR giữ nguyên. |
| `docs/runbooks/reset-inventory.md` | thêm mục nói e2e bán một ghế và `demo-inventory.sh` đặt lại, tác dụng phụ lên booking cũ. |
| `web/README.md` | thay chữ mẫu của Vite bằng lệnh chạy, test, e2e (kế hoạch ghi "optional"). |
| `docs/feature-map/web.md` | thêm năm hàng (chọn ghế, đặt ghế, theo dõi booking, đếm ngược, hủy) và dòng kiểm chứng (xem Lệch 3). |
| `docs/adr/0011-phase4c-deviations.md` | mục này, ba mục đóng (Kết luận, Lệch so với kế hoạch, Chưa kiểm) và dòng trạng thái đầu tệp. |

### Cổng cuối (measured, cây `feat/phase4c-ui`, HEAD `e10318a` cộng các tệp tài liệu chưa commit)

| Cổng | Lệnh | Kết quả |
|---|---|---|
| Java, toàn reactor | `bash /tmp/tp-4b2/bg.sh t4c8 test` (= `mvn -B test`) | `exit=0`, BUILD SUCCESS, `Total time: 08:24 min`. Theo module: libs/messaging 62, gateway 7, event-catalog 36, seat-inventory 110, payment 97, booking 560 (0 failure, 0 error, `Skipped: 0` ở cả sáu); tổng 872. Dòng log dài nhất (`awk`): **639** ký tự (log 406272 byte); giới hạn 100000. |
| web typecheck, lint | `npm run typecheck`, `npm run lint` | exit 0; không in lỗi (dòng dài nhất 21 và 16 ký tự) |
| web test | `npm test` (một lần) và `npx vitest run --silent=false` (một lần) | cả hai exit 0, `Test Files 21 passed (21)`, `Tests 338 passed (338)`; ở lần `--silent=false` không có khối `stdout \|` hay `stderr \|` nào; dòng log dài nhất 131 ký tự |
| web pact | `npm run test:pact` | exit 0; `Test Files 2 passed (2)`, `Tests 12 passed (12)`; `git status --porcelain -- pacts` rỗng sau đó; dòng dài nhất 161 |
| web build | `npm run build` | exit 0; 132 module, JS 350.34 kB (gzip 106.90 kB), CSS 1.43 kB |
| e2e | `npx playwright test` (không biến môi trường; `source /tmp/tp-4b2/env.sh` trước) | **9 passed (20.8 s)**, một worker; ba ảnh `phase4c-*.png` có `sha256` trước và sau lần chạy giống hệt (không đặt `E2E_SCREENSHOTS`); dòng log dài nhất 153 ký tự |

- Bộ nhớ và ổ đĩa (một mẫu, đo TRƯỚC khi chạy Maven, không đo lại sau): ổ C còn 7.9 GB (99%); chín container `ticketpool-*` dùng tổng 2727.1 MiB (cộng tay từ `docker stats --no-stream`: booking 350.2, gateway 301.7, seat-inventory 381.9, event-catalog 314.3, payment 322.2, kafka 402, keycloak 507.3, postgres 138.8, redis 8.7); mười một container `ziptrip-*` không đụng. Không phải chặn.
- Sau Maven, bốn tệp pact (`booking-payment`, `booking-seat-inventory`, `payment-booking`, `seat-inventory-booking`) hiện sửa: `git diff --exit-code -- pacts` thoát 0 (nội dung không đổi), `git ls-files --eol` ghi `w/mixed` (CRLF do pact-jvm trên Windows, như Task 1, 6, 7b). Đã `git checkout --` bốn tệp đó; sau đó `git status --short -- pacts` rỗng. `pacts/seat-inventory-event-catalog.json` cũng `w/mixed` nhưng git không bao giờ báo sửa.
- Bundle sản xuất (`web/dist/assets/index-BgNwUNP5.js`, bản dựng của cổng này, `grep -cF`): có bảy chuỗi đối chứng dương (`tp.idem.v1`, `/api/bookings`, `Idempotency-Key`, `SEAT_ALREADY_HELD`, `paymentToken`, `test_declined`, "Giữ ghế"); 18 chuỗi đều ra 0: bốn id mẫu (`a04a11f9`, `ee6949e5`, `3aedf436`, `5b0f4d1e`), id sự kiện dev, `createSession`, `testing-library`, `vitest`, `data-testid`, `PENDING_WIRE`, `CONFIRMED_WIRE`, `bookingView`, `04:08:17`, `03:58:16`, `jest-dom`, `vi.fn`, `holdExpiresAt` và `HoldCountdown`.
- Ảnh: đúng 3 tệp `docs/evidence/phase4c-*.png`, 8578, 8679 và 11496 byte; `find docs/evidence -name 'phase4c-*.png' -size +200k` không in gì.
- So với `origin/main` (`39ec04a`), trên cây đã `git add` tài liệu (trước khi viết nốt mục này): 79 tệp khác (kể cả tám tệp `graphify-out`); `git diff --cached --stat origin/main -- web/package.json web/package-lock.json` rỗng; `git diff --cached --name-only origin/main -- pacts` chỉ có `pacts/ticketpool-web-booking-rest.json`; kích thước chỉ đọc từ index (`git cat-file -s`, vì `--stat` đếm dòng chứ không đếm byte): các tệp trên 300 KB chỉ là ba tệp `graphify-out` (`graph.json` 6722138, `graph.html` 5830008, `.graphify_partition_cache.json` 331472 byte), không có tệp nào khác.
- Quét bí mật trên 7166 dòng thêm vào (bỏ `graphify-out`): hai chuỗi giống email, đều không phải của người thật (dòng `Co-Authored-By … noreply@anthropic.com` chép trong kế hoạch, và `alice@example.test` trong `SagaSamples.java`); sáu dòng khớp `password|secret|token=|api key`: hai dòng chữ của kế hoạch, một dòng chữ của chính ADR này (mục Task 7, Lệch 2), tham số `password` và ô `#password` của Keycloak trong `e2e/support.ts`, và định danh `paymentToken`; không có JWT (`eyJ…`), khóa riêng, `AKIA`, `ghp_`. Quét riêng mười tệp `graphify-out` ở HEAD và cùng các tệp ở `origin/main` (`grep -aoE … | sort | uniq -c`, mẫu email, JWT `eyJ…`, khóa `AKIA`, `ghp_`, `xox`, `BEGIN … PRIVATE KEY` và tên thư mục hồ sơ người dùng Windows của máy dev; các mẫu đã thử trên chuỗi mẫu và thấy khớp): không có kết quả nào ở cả hai phía; chữ `Users` chỉ khớp một lần trong `graph.json` (tên phương thức `.noUsers()`) và một lần trong `graph.html` (không xem ngữ cảnh). **Một đường dẫn cá nhân:** dòng 1000 của phần thêm vào (kế hoạch, mục "Verified facts", dòng "Scratch") nêu một đường dẫn thư mục hồ sơ người dùng Windows của máy dev trỏ tới thư mục scratchpad; tệp kế hoạch thuộc người điều phối nên tôi không sửa (báo cáo). Quét lại trên HEAD sau commit nằm trong báo cáo của tôi, không ở đây (chính ADR này có chữ "password" và "secret" khi mô tả phép quét).

### Kiểm tài liệu (measured)

- Tìm các chữ cũ (`grep -nE` trên README, `docs/architecture`, `docs/runbooks`, `web/README.md`, feature map, ADR 0008) với `holdExpiresAt|HoldCountdown|còn được giữ trong|Seats held for|docs/images|phase4c-cancelled|ticketpool-web-booking\.json|545|857|headless`: còn bốn nơi, đều có chủ ý: `README.md` dòng 25 ("headless" trong hàng 4b-2: đúng cho giai đoạn đó), `phase-4b2-booking.md` dòng 135 (kết quả chạy cuối của 4b-2), `phase-4c-ui.md` dòng 3 và ADR 0008 E24 (nói việc `holdExpiresAt` bị thay).
- Liên kết: mọi liên kết tương đối và đích ảnh trong chín tệp markdown đã đổi tồn tại, và 23 đường dẫn kho nêu trong `phase-4c-ui.md` đều tồn tại (script chạy trên cây, 0 thiếu).
- Mermaid: bốn khối trong trang mới, không dòng nào có `;` (dấu phân cách câu lệnh của sơ đồ tuần tự); **không render được** ở đây.

### Mục "Not verified" của kế hoạch: trạng thái sau Task 8 (danh sách ở cuối tệp giữ nguyên văn bản)

| # | Mục | Trạng thái |
|---|---|---|
| 1 | Mã TS và Java chưa từng biên dịch | đã biên dịch và chạy: 872 test Java và 338 test web xanh ở cổng cuối (measured, mục trên) |
| 2 | UI chạy đầu cuối; F15 (vai `customer`); đăng nhập lại quay về `/bookings/:id` | e2e 9 passed và POST 202 qua proxy cho alice (measured); **đăng nhập lại rồi quay về `/bookings/:id` vẫn chưa chạy** (Task 7) |
| 3 | Test thứ sáu của `events.spec.ts` chưa chạy | đã chạy: 9 passed (6 của events, 3 của booking) |
| 4 | Hai target Pact bỏ qua nhau; gia hạn token oidc-client-ts | target **không** bỏ qua nhau: đổi tên provider thành `booking-rest` (Task 6, measured); gia hạn token thật **chưa chạy** |
| 5 | `test_refund_fails`, `test_random`, EXPIRED, HOLD_TIMEOUT, PAYMENT_TIMEOUT, `attention` | **chưa chạy** qua UI (chỉ test với dữ liệu mẫu); một booking EXPIRED thấy trong DB sau một lần e2e đỏ (Task 7) |
| 6 | Đường 202 qua proxy Vite chưa chạy | đã chạy trong ba journey e2e (Task 7, và lại ở cổng này) |
| 7 | `crypto.randomUUID` trong trình duyệt | POST mang khóa hợp lệ thành công trong Chromium trên `localhost` (Task 7); giá trị khóa không đọc ra |
| 8 | Giới hạn PNG 200 KB; CI | PNG: 8578, 8679, 11496 byte (measured, mục trên). **CI chưa chạy** cho nhánh này |
| 9 | Stack dev bị đổi bởi spike | đổi thêm bởi Task 5 đến 7b và cổng này (xem "Chưa kiểm" dưới); việc đặt lại là quyết định của người điều phối |

### Lệch so với kế hoạch (Task 8)

1. **Ba cổng của kế hoạch sai và đã sửa** (Task 7 đã báo): `docs/images` thành `docs/evidence`, ref `main` thành `origin/main`, tên pact thành `ticketpool-web-booking-rest.json`; cổng e2e là 9 (không còn `--grep-invert`) chứ không phải "8 passed (5 + 3)".
2. **Cổng Java chạy toàn reactor** (`mvn -B test`, 872) theo chỉ thị của người điều phối, không phải `-pl services/booking -am test` của kế hoạch.
3. **`docs/feature-map/web.md` có đổi dù không có trong danh sách tệp của kế hoạch**: CLAUDE.md của người dùng đòi giữ feature map theo tính năng; thêm năm hàng. Xóa được nếu không muốn.
4. **Errata của ADR 0008 nói `paymentDeadline`**, không phải `holdExpiresAt` như kế hoạch (Task 7b).
5. **`web/README.md` được viết lại** (kế hoạch ghi "optional") và **runbook `reset-inventory.md` có thêm mục** (người điều phối bảo kiểm).
6. **Ngôn ngữ:** trang kiến trúc mới bằng tiếng Việt như các trang bên cạnh; mục mới của README bằng tiếng Anh (ngôn ngữ chính của README) với chú thích ảnh tiếng Anh vì chữ trong ảnh là tiếng Việt (D14).
7. **Kế hoạch yêu cầu liệt kê "giới hạn trung thực" gồm "countdown is an upper bound" và "mixed Vietnamese and English"**: cả hai đã lỗi thời (Task 7b đổi bộ đếm thành hạn thanh toán thật; D14 làm mọi chuỗi mới thành tiếng Việt), nên trang liệt kê thay vào đó sai số của header `Date` và "chỉ tiếng Việt".

### Chưa kiểm (Task 8)

- **Không có lần chạy CI nào** cho nhánh này; hành vi của `web.yml` và `booking.yml` trên pact mới và trên Linux vẫn là suy luận từ đường dẫn và bước kiểm.
- **Sơ đồ Mermaid chưa render** (bốn khối ở trang mới, một ở README thư mục kiến trúc đã sửa nhãn).
- **Stack dev:** lần chạy e2e của cổng này tạo thêm ba booking (xác nhận, từ chối, hủy; suy ra từ ba test, không truy vấn DB) và để kho ở trạng thái demo (suy ra từ thứ tự test, không truy vấn). Các booking CONFIRMED của những lần chạy trước còn ghế quay lại AVAILABLE sau mỗi lần `demo-inventory.sh` (Task 7, inferred). Tôi không đặt lại gì.
- **Ba ảnh không chụp lại ở cổng này** (chỉ kiểm chúng không đổi); chúng phản ánh lần chụp của Task 7 và 7b.
- **Chữ tiếng Việt** (mọi chuỗi mới, trang kiến trúc, README) chưa ai đọc lại.
- Các số cũ trích trong trang kiến trúc và README (+1 giây của bộ đếm, 120 giây, cửa sổ hủy, thời gian hoàn tất của `test_ok` khoảng 1.2 giây) lấy từ các mục Task 5 đến 7b và F7 của kế hoạch, không đo lại ở Task 8.
- Hiệu năng không phải mục tiêu của task này: không đo thêm gì ngoài các cổng.

## Kết luận phase 4c (2026-12-27)

Nhãn như đầu tệp. Một nhánh, một PR dự kiến (`feat/phase4c-ui`, Task 0 đến 8 cộng Task 7b); CI của PR do người điều phối ghi thêm. Mốc: `origin/main` = `39ec04a`.

### Bộ test và verify

- Java toàn reactor 872 test, 0 lỗi, 08:24 phút (measured, Task 8): 62, 7, 36, 110, 97 và booking 560. booking tăng từ 545 lên 560: `BookingViewTest` (một ca thành sáu), `BookingRepositoryTest` (một ca), `BookingWebPactVerificationTest` (tám ca) (số học từ các mục Task 1, 6, 7b). Dòng log dài nhất 639 ký tự.
- web 21 file, 338 test; pact consumer 2 file, 12 test; e2e 9 passed (measured, Task 8). Từ mốc ban đầu 8 file, 32 test và 5 e2e (Task 0): web thêm 13 file và 306 test, e2e thêm ba test của `booking.spec.ts` (và bộ đủ chín test chạy cả test thứ sáu của `events.spec.ts`).
- Hợp đồng HTTP web và booking: một tệp, 8 interaction, provider `booking-rest`, đỏ khi bỏ `paymentToken` khỏi thân tạo (hai interaction), khi đổi state seed (một interaction) và khi view bỏ hẳn, bỏ seed hạn hoặc lộ sai `paymentDeadline` (5, 1 và 2 interaction đỏ ở ba đột biến P1, P2, P3 của Task 7b). Pact web và booking cùng thư mục với pact tin nhắn của booking buộc phải tách tên provider (Task 6).
- Bằng chứng trình duyệt: ba journey (xác nhận, từ chối, hủy khi chờ thanh toán) xanh ba lần liên tiếp ở Task 7 và Task 7b, và một lần ở cổng này; ba ảnh trong `docs/evidence/`.

### Điều phase này tìm ra (đã sửa trong phase)

- Bộ đếm đầu tiên đếm tới hạn giữ ghế (10 phút) trong khi booking chưa trả tiền thất bại sau khoảng 2 phút: hiển thị gấp khoảng năm lần hạn thật (measured, Task 7). Đã sửa ở Task 7b bằng cách lộ `paymentDeadline` và đếm tới nó.
- Hai pact cùng tên provider trong một thư mục làm test tin nhắn của booking đỏ tám ca (measured, Task 6): provider HTTP đặt tên `booking-rest`.
- `usePolling` thêm `stopWhen` theo cách ngây thơ sẽ khởi động lại polling sau khi đã dừng ở trạng thái cuối; tách hai effect (Task 4, mutation 5).
- Hai đột biến của Task 5 ban đầu xanh (focus lúc đến, hiện booking cũ sau 404); thêm test rồi mới đỏ.
- Ba cổng của kế hoạch Task 7 và 8 xanh mà không kiểm gì (ref `main`, thư mục `docs/images`); đã thay.

### Lệch so với kế hoạch (bảng tổng hợp; chi tiết ở mục từng Task)

| # | Task | Kế hoạch | Đã làm | Lý do |
|---|---|---|---|---|
| 1 | 1, 7b | thêm `holdExpiresAt` vào view (D7), bộ đếm tới đó (D4) | thêm ở Task 1, bỏ ở Task 7b; view có `paymentDeadline` chỉ ở PAYMENT_PENDING; `HoldCountdown` thành `PaymentCountdown` | bộ đếm cũ gấp năm lần hạn thật (Task 7, measured) |
| 2 | 1 | `CreateBookingTest` ghim tập khóa | thêm `AccessTest` | cùng danh sách khóa (đỏ ở `t4c1-red`) |
| 3 | 1, 6, 7b | lệnh `mvn -pl services/booking test` | có `-am` | không phụ thuộc `libs/messaging` trong `~/.m2` |
| 4 | 2 | `text.ts` chỉ chuỗi lỗi | thêm nhãn chế độ thanh toán | D14: mọi chuỗi qua `text.ts` |
| 5 | 2 | ánh xạ lỗi theo mã nghiệp vụ; D2(c) xoay khóa ở 400, 422 | theo mã trạng thái; xoay khóa ở 400, 415, 422 và 4xx khác | mỗi mã trạng thái đi với một mã nghiệp vụ (F10); bảng HTTP thắng D2 |
| 6 | 3 | chọn ghế như D5 | xóa lựa chọn khi đổi sự kiện; ghế không trống `disabled` cả khi đang chọn | `EventDetailPage` không unmount giữa hai sự kiện |
| 7 | 4 | `usePolling` thêm `stopWhen` và `refresh` | tách hai effect; đổi `intervalMs` không còn tải ngay | tránh khởi động lại polling sau khi dừng |
| 8 | 4 | `useCreateBooking` có `submit`, `retry`, `state` | thêm `reset()` (thế hệ yêu cầu) và `pruningSuspended`; `useSessionGuard` nằm trong ba hook | tránh điều hướng muộn và mất lựa chọn; kế hoạch đặt guard ở trang |
| 9 | 4 | booking "chết" khi tạo | chỉ FAILED, EXPIRED, CANCELLED, không gồm CONFIRMED | phát lại CONFIRMED mà xoay khóa sẽ mua lần hai |
| 10 | 5 | `BookingStatus` render `Presentation` | render các mảnh đã chọn; một khe alert; `BookingPanel` nhận `eventId` và `onSubmit`; nút gửi lại chỉ cho lỗi mạng và 5xx | cùng component vẽ cả màn tải, 404 và 401 |
| 11 | 6 | provider `booking`, tệp `ticketpool-web-booking.json` | `booking-rest`, `ticketpool-web-booking-rest.json` | đo: `MessageTestTarget` không bỏ qua tương tác HTTP (14 ca, 8 đỏ) |
| 12 | 6 | đỏ của provider là 404 hoặc thân rỗng | `MissingStateChangeMethod`; đột biến `paymentToken` làm đỏ hai interaction; `updatedAt` không nằm trong pact | measured |
| 13 | 7 | ảnh thứ ba `phase4c-cancelled.png` | `phase4c-payment-pending.png` | bộ đếm và hộp hủy trong một ảnh; màn "Đã hủy" chỉ một dòng |
| 14 | 7, 8 | cổng `docs/images`, ref `main` | `docs/evidence`, `origin/main` | thư mục và nhánh cục bộ không tồn tại (measured) |
| 15 | 7 | e2e "8 passed (5 + 3)" | 9 passed | test thứ sáu của `events.spec.ts` nay chạy được |
| 16 | 7b | (không có trong kế hoạch) | task do người điều phối thêm: `paymentDeadline`, `PaymentCountdown`, pact và e2e cập nhật, một commit | xem hàng 1 |
| 17 | 8 | cổng Java `-pl services/booking -am test`; Errata 0008 nói `holdExpiresAt` | toàn reactor 872; E24 nói `paymentDeadline` | chỉ thị của người điều phối; Task 7b |
| 18 | 8 | "giới hạn": bộ đếm là cận trên, Việt và Anh lẫn lộn | thay bằng sai số `Date` và "chỉ tiếng Việt" | cả hai đã lỗi thời |

### Chưa kiểm hoặc đã biết nhưng không sửa

- **Chưa có bằng chứng trình duyệt thật** (không được khẳng định hay ghi lại ở lần chạy nào): mọi lý do FAILED trừ CARD_DECLINED; màn EXPIRED; ba màn REFUNDING (e2e hủy đi qua REFUNDING với outcome CANCELLED nhưng không khẳng định màn đó); câu "mất nhiều thời gian hơn bình thường"; 401 trên trang booking và khi tạo hoặc hủy (401 ở trang sự kiện có e2e riêng, xanh ở cổng này); lỗi mạng khi tạo và nút gửi lại; 409 khi hủy; thông báo ghế bị loại và giới hạn 8 ghế; `test_refund_fails` và `test_random`. Chúng chỉ có test với dữ liệu mẫu. Đã thấy trên trình duyệt: màn tải, PENDING, CONFIRMING, CONFIRMED, FAILED với CARD_DECLINED, PAYMENT_PENDING có bộ đếm, CANCELLED và màn 404 (Task 5 và Task 7).
- **Hết hạn thanh toán 120 giây** chưa từng được thấy (PAYMENT_TIMEOUT chưa bao giờ xảy ra trên stack thật); job quét 5 giây nên có thể trễ tới khoảng 5 giây (inferred).
- **Bộ đếm cao hơn thật:** +1 giây ở cả hai lần đọc của một lần chạy, mở ở 2:01 (measured, Task 7b); cận trên khoảng 2 giây (inferred); lệch đồng hồ giữa hai máy chưa chạy trên trình duyệt.
- **Gia hạn token thật** (oidc-client-ts) và **đăng nhập lại rồi quay về `/bookings/:id`** chưa chạy; lựa chọn ghế mất nếu gia hạn thất bại (D9).
- **Không có danh sách "booking của tôi"** (D8): nếu 202 bị mất rồi trang tải lại, booking có thể vẫn hoàn tất nhưng người dùng không có id để mở nó (D2).
- **e2e chỉ chạy tay**, chỉ Chromium, chỉ qua `npm run dev`; không CI; mỗi lần chạy bán một ghế và `demo-inventory.sh` đặt lại kho nhưng không đụng booking cũ (runbook `reset-inventory.md`).
- **Không có trình đọc màn hình, không có axe** (D17); tới 208 điểm dừng Tab.
- **Hai khẳng định "ghế được nhả"** của e2e 2 và 3 không có đột biến chứng minh chúng đỏ khi backend hỏng (Task 7).
- **Bộ nhớ và thông lượng** của booking sau khi thêm cột `deadline_at` vào view: không đo lại (không có thay đổi nào ở đường nóng; inferred).
- **Chữ tiếng Việt** chưa ai đọc lại; **sơ đồ chưa render**; **CI chưa chạy**.

## Sửa sau phản biện 4c (2026-12-27)

Hai người phản biện đối kháng chạy trên `6ddef3b` (nay chỉ còn ở nhánh sao lưu; A: trình duyệt thật và stack thật, năm phát hiện; B: phía server, hợp đồng và độ trung thực của tài liệu, ba phát hiện). Báo cáo ở `/tmp/tp-4b2/review-4c-A.md` và `review-4c-B.md`; probe của họ đã đọc để tái hiện, không chép vào kho. Không phát hiện nào chặn merge. Năm nhóm sửa, mỗi nhóm một commit đặt lên trên `a1422b2` (không viết lại commit cũ, chưa đẩy). Mỗi nhóm: test đỏ trước (chạy trên mã cũ, đỏ đúng lý do), xanh sau, rồi đột biến có chủ ý (teeth), khôi phục và `git diff` rỗng. Nhãn như đầu tệp. Các mục "Kết luận phase 4c" và "Chưa kiểm hoặc đã biết nhưng không sửa" ở trên ghi lại Task 8; khi mâu thuẫn với mục này thì mục này thắng.

| Commit | Phát hiện | Test đỏ trên mã cũ (measured) | Sửa |
|---|---|---|---|
| `587b4cc` | A F1 (K1, K2, R2, S2) | 57 đỏ, 96 xanh trên năm tệp; trọng tâm: hook gửi thân của bản nháp mới thay vì yêu cầu đã đóng băng; nút "Giữ ghế" vẫn còn sau 504; liên kết booking đã tạo không có | yêu cầu chưa biết kết quả bị đóng băng; xem dưới |
| `1c83a54` | B 1, A F2 | 30 đỏ, 79 xanh trên bốn tệp; 400, 401, 403, 406, 413 vẫn poll cả 120 giây; không giãn khi lỗi; chu kỳ theo tuổi ở lần thành công cuối | dừng ở 4xx cố định với màn riêng, giãn khi lỗi |
| `403fc1d` | A F3, B 2 | 48 đỏ ở `REFUNDING wording` (EXPIRED, FAILED, outcome rỗng, mỗi loại 16 mã); ba ca PAYMENT_TIMEOUT đỏ vì câu "đã được hoàn lại" | mọi câu REFUNDING nói "đang" |
| `811c526` | A F4 | Playwright `every seat button is at least 24 px square…` đỏ: `Expected: >= 24, Received: 18` | nút ghế 24 px có viền |
| `1be0374` | A F5 | `a token refresh keeps the seat map mounted…` đỏ vì còn "Đang tải…"; `keeps showing the ready data while a new load of the same key runs…` đỏ | `useAsync(load, keep)` |

B 3 (đường dẫn hồ sơ người dùng Windows trong lịch sử nhánh, ở một commit của kế hoạch) **không thuộc các commit này**: lúc bắt đầu nhóm sửa, `git log -S` với tên người dùng trên `origin/main..HEAD` đã không còn commit nào (lịch sử đã được người điều phối gộp trước đó; `6ddef3b` của báo cáo chỉ còn ở nhánh `backup/phase4c-before-fold`; measured). Ở HEAD cũng không còn chuỗi đó (`git grep -c -i` trên HEAD, bỏ `graphify-out`: không kết quả); mỗi commit mới đã quét diff đã stage trước khi commit. Mốc `6ddef3b` của hai báo cáo không phải tổ tiên của HEAD, mốc nối là `a1422b2`.

### Nhóm 1 – yêu cầu tạo chưa biết kết quả không bao giờ dẫn tới booking thứ hai (`587b4cc`)

Gốc rễ (inferred từ báo cáo A và mã): nút gửi lại đóng băng thân cũ nhưng nút chính vẫn gửi bản nháp hiện tại với khóa mới, nên sau 504 có hai đường gửi; booking đã tạo mà không có 202 thì không có đường nào dẫn tới nó. Thiết kế mới, một bất biến thay cho các cờ:

- **Bất biến của kho khóa:** một bản ghi trong `tp.idem.v1` chưa có `bookingId` là một yêu cầu chưa biết kết quả. `unresolvedFor(eventId)` đọc yêu cầu đó (thân suy ra từ dấu vân tay, ghế đã sắp xếp như server băm); `createdFor(eventId)` đọc booking mới nhất đã gắn vào một khóa.
- **Gửi:** `submit` luôn gửi yêu cầu chưa giải quyết của sự kiện nếu có, bất kể tham số; chỉ khi không có mới dùng bản nháp. `BookingPanel` hiện đúng ghế và chế độ đã gửi, khóa các ô chọn và chỉ để một nút gửi, ghi là gửi lại cùng yêu cầu. Hết đường tạo yêu cầu thứ hai (K1, S2, R2).
- **Khi nào giữ khóa** (`bookingErrors`): lỗi mạng, 5xx và 408. 401, 403, 404, 409 trước đây giữ khóa, nay bỏ: câu trả lời đó cho thấy server chưa xử lý, giữ lại chỉ tạo một "yêu cầu nghi ngờ" giả. Lần gửi lại bị 401, 403 hoặc 429 trả lời thì không nói gì về POST trước nên vẫn đóng băng (`isOutcomeUnknown`).
- **Rời trang giữa chừng (K2):** `EventScreen` có `key={id}`; 202 về muộn vẫn `attach` booking vào khóa nhưng không điều hướng; lần sau vào sự kiện đó trang hiện "Đã có một đơn đặt chỗ được tạo cho sự kiện này." kèm liên kết cho tới khi trang booking thấy nó kết thúc.
- **Đã xóa:** `retry` và `reset` của hook, action `clear` của `seatSelection`, effect đặt lại khi đổi sự kiện (thay bằng `key`).
- **Phát lại booking đã chết:** chỉ ở lần gửi đầu (không có yêu cầu đóng băng) hook vẫn xoay khóa và gửi lại một lần như D2. Gửi lại một yêu cầu đóng băng mà gặp booking đã chết thì mở booking đó, không xoay khóa, vì xoay khóa ở đây tạo yêu cầu thứ hai cho cùng một lựa chọn.

Teeth (measured, mỗi lần khôi phục, `git diff` rỗng): M1 bỏ qua yêu cầu đóng băng: 3 test hook đỏ (test trang vẫn xanh vì `BookingPanel` tự ép); M2 panel gửi bản nháp sống: 2 đỏ; M2b nút chính vẫn là "Giữ ghế": 8 đỏ; M3 phát lại booking chết khi gửi lại xoay khóa: 3 đỏ; M4 gửi lại bị 401, 403, 429 kết thúc đóng băng: 3 đỏ; M5 `createdFor` luôn rỗng: 4 đỏ; M6 202 về muộn không được gắn: 2 đỏ; M7 403 giữ bản ghi: 3 đỏ.

e2e (measured; một lần chạy riêng của test này, 6.3 s, rồi ba lần chạy đầy đủ): route `**/api/bookings` gọi `route.fetch()` thật cho POST đầu, đổi câu trả lời thành 504, để POST thứ hai đi qua. Khẳng định: alert "Chưa xác nhận được…", không còn nút "Giữ ghế", radio bị khóa, danh sách ghế đóng băng, bấm "Gửi lại đúng yêu cầu vừa rồi" tới đúng booking, hai POST cùng thân và cùng khóa, CONFIRMED, ghế đó đã bán và ghế kia vẫn trống. **Lệch với kế hoạch của người điều phối:** test này được gộp vào test đầu của `booking.spec.ts` (xác nhận) thay vì thêm test thứ mười một, để giữ trong hạn mức mười booking trên stack thật; số test e2e của `booking.spec.ts` vẫn là ba. Teeth của riêng test e2e này (đột biến sản phẩm, chạy lại e2e) **chưa chạy**: mỗi lần chạy tạo một booking thật và hạn mức không còn dư; độ nhạy của nó chỉ có từ các test đơn vị cùng đường mã (M1 đến M7).

Giới hạn của thiết kế (inferred từ mã, trừ khi ghi khác):

- Bản ghi không gắn với người dùng: trong một tab, người đăng nhập sau thấy yêu cầu chưa giải quyết hoặc liên kết của người trước trên cùng sự kiện.
- Không có nút bỏ yêu cầu chưa biết kết quả: thoát bằng một câu trả lời dứt khoát của lần gửi lại hoặc đóng tab. Server hỏng lâu thì người dùng không chọn được ghế khác trên sự kiện đó trong tab này.
- Yêu cầu chưa giải quyết và liên kết là ảnh chụp lúc mở trang (`useState` khởi tạo); nếu tab khác giải quyết, tab này chỉ biết ở lần thao tác kế tiếp. `window.open` sao chép `sessionStorage` nên hai tab có thể cùng giữ một yêu cầu (A, T1: cùng khóa nên về một booking).
- Một lần tải lại giữa lúc POST chạy (K2 biến thể "reload during POST"): bản ghi chưa có id nên trang hiện yêu cầu chưa giải quyết (test đơn vị "after a reload…"); chưa chạy trên trình duyệt.

### Nhóm 2 – poll (`1c83a54`)

- `isPermanentLoadError`: mọi 4xx trừ 408 và 429 (401 và 404 gồm trong đó). Dừng poll, màn "Không mở được đơn đặt chỗ" với câu trung tính (`problemText.refused`, thay câu về ghế đã chọn của lúc tạo: B nói rõ 400 khi đọc hiện câu sai) và nút "Thử lại". 401 vẫn đi đường phiên.
- `usePolling` nhận chu kỳ là số hoặc hàm của `{failures, data}`; bộ hẹn giờ là chuỗi `setTimeout` (trước đó là `setInterval` đổi theo state), độ trễ tính trước mỗi lần. `pollDelayMs = max(chu kỳ theo tuổi, backoffMs(failures))`, `backoffMs = min(1000·2^failures, 10000)` (1, 2, 4, 8, 10, 10 giây). Một câu trả lời thành công đặt lại. Bậc theo tuổi tính tại lúc đặt lịch bằng `Date.now() + skew − createdAt` (A F2: trước đây tính từ lần thành công cuối nên một đợt lỗi giữ nguyên 1 giây).
- Thứ tự trong `toBookingProblem` đổi: ở thao tác đọc, 429 là "thử lại" (không phải từ chối), mọi 4xx khác ngoài 401 và 404 là "refused", và nhánh `operation === 'load'` nằm trước 403 (nếu để sau thì 403 khi đọc hiện câu của lúc tạo; đỏ ở lần viết đầu).
- Hẹn giờ cũng được đặt lại ở câu trả lời đầu tiên và khi hồi phục sau lỗi, để bậc theo tuổi có hiệu lực ngay (test "every 3 s after a minute").

Chạy lại probe H1 của A trên stack thật với cây đã sửa (measured; chỉ GET, 0 POST): ba id mà gateway trả 400 (`a%2Fb`, `<uuid>;`, `a%25b`) mỗi id 1 GET trong 8 giây (trước: 8 đến 10) và màn "Không mở được đơn đặt chỗ" với nút "Thử lại"; `not-a-uuid` (404) 1 GET và màn "Không tìm thấy đơn đặt chỗ". Probe được viết lại thành một tệp tạm trong `web/e2e/` rồi xóa; không vào kho.

Teeth (measured): T1 4xx cố định vẫn poll: 11 đỏ; T2 không giãn: 11 đỏ; T3 bậc theo tuổi ở lần thành công cuối: 1 đỏ; T4 không đặt lại khi hồi phục: 6 đỏ; T5 429 khi đọc là "từ chối": 2 đỏ; T7 403 khi đọc dùng câu của lúc tạo: 12 đỏ. **T6** (bỏ `|| loadProblem?.kind === 'refused'` khỏi `hidden` của `BookingPage`) **ở lần đầu không làm test nào đỏ** (53 xanh): nhánh "refused" đã thay booking cũ trước khi `hidden` được dùng, nên đột biến không đo được gì. Thêm test "moves focus to the heading when a refusal replaces the booking under an open confirmation" (phụ thuộc vào `hidden`) rồi chạy lại: 1 đỏ.

### Nhóm 3 – REFUNDING (`403fc1d`)

Ở đường PAYMENT_TIMEOUT (`Saga.paymentPending`, sự kiện `Deadline`) saga phát lệnh `ReleaseSeats` cùng lệnh `RefundPayment` khi chuyển sang REFUNDING (đọc `Saga.java`, `startRefund`) và chỉ chờ `PaymentRefunded` để sang trạng thái cuối, nên ở REFUNDING cả "ghế đã nhả" lẫn "đã hoàn tiền" đều chưa được xác nhận. `failureText.PAYMENT_TIMEOUT` không đổi vì màn FAILED (cuối) dùng nó đúng; REFUNDING có câu riêng (`stateText.REFUNDING.FAILED.paymentTimeout`), câu theo `failureCode` được thêm câu "Chúng tôi đang hoàn lại mọi khoản thanh toán (nếu có).", và REFUNDING sau EXPIRED được thêm câu tương tự (trước đó không nói gì về hoàn tiền ngoài tiêu đề). Test bất biến: với mọi outcome và mọi mã (đã biết, không có câu, lạ, rỗng), `detail` khớp `/đang[^.]*hoàn lại/` và không khớp `/đã (được )?hoàn lại/`; hai màn cuối (FAILED + PAYMENT_TIMEOUT, EXPIRED) vẫn nói "đã được hoàn lại". Cùng câu được sửa ở `docs/architecture/phase-4c-ui.md`; **kế hoạch không sửa** (vẫn ghi câu cũ).

Teeth (measured): U1 PAYMENT_TIMEOUT lại nói "đã": 4 đỏ (3 của presenter và test trang `BookingPage refunding after a payment timeout`); U2 REFUNDING + FAILED bỏ câu "đang": 40 đỏ; U3 REFUNDING + EXPIRED bỏ câu: 16 đỏ. Probe H3 của A chạy lại với GET giả trên trình duyệt thật (measured): tiêu đề "Đang hoàn tiền" và câu "Thanh toán không hoàn tất kịp thời. Chúng tôi đang nhả ghế của bạn và hoàn lại mọi khoản thanh toán (nếu có)." PAYMENT_TIMEOUT thật chưa từng xảy ra trên stack (xem "Chưa kiểm").

### Nhóm 4 – nút ghế (`811c526`)

Đo trước (A, measured): 18×18 px, bước 22 px; độ tương phản của màu nền ghế với nền trắng: trống 1.40, đang giữ 1.44, đã bán 2.56. Sau: 24×24 px (`box-sizing: border-box`, `flex: none` vì `.seat-row` là flex), `margin: 1px` (bước 26 px, **lệch với bước 22 px cũ**: 24 px đã là mức tối thiểu của WCAG 2.5.8, nên không thể giữ 22 px), viền 1 px `#1e3a8a` (màu đã có trong tệp; 10.36:1 với trắng, tính theo công thức độ sáng tương đối của WCAG 2.x, cũng chạy trong test), dấu tick `line-height: 22px`. `button.seat { border: 0 }` thắng `.seat` về độ ưu tiên nên đã bỏ `border: 0` ở đó. Chú giải (`span.seat`) dùng cùng lớp nên cũng đổi kích thước và có viền. Ảnh chụp trước và sau ở khung mặc định 1280×720, đã mở bằng công cụ Read: bản đồ rộng hơn (12 ghế: 312 px thay vì 264 px), viền thấy rõ, dấu tick ở giữa; tệp ảnh nằm ở thư mục tạm, không đưa vào kho (và ba ảnh `phase4c-*.png` không đụng tới: `E2E_SCREENSHOTS` không đặt, `git status` sạch).

Test Playwright `every seat button is at least 24 px square and has a boundary that stands out from the page` (208 nút; chiều rộng, chiều cao nhỏ nhất ≥ 24, viền 1 px một màu, tương phản viền với trắng ≥ 3): đỏ ở CSS cũ (`Received: 18`), xanh sau khi sửa, chạy không tạo booking. Teeth (measured, khôi phục và `git diff` rỗng): V1 rộng lại 18 px: đỏ (`Received: 18`); V2 viền `#94a3b8`: đỏ (`Received: 2.564…`); V3 `button.seat { border: 0 }` trở lại: đỏ ở khẳng định độ dày viền. **Chưa xử lý:** màu nền ghế vẫn dưới 3:1 so với trắng; viền là thứ làm nút nhận ra được, còn việc phân biệt trống, đang giữ và đã bán chỉ bằng màu nền (người mù màu) không nằm trong phát hiện và chưa kiểm.

### Nhóm 5 – gia hạn token không gỡ sơ đồ ghế (`1be0374`)

Mã sản phẩm 21 dòng (`useAsync.ts`, một dòng ở `EventDetailPage.tsx`), dưới ngưỡng 40 dòng của chỉ thị. `useAsync(load, keep?)`: khi có `keep`, dữ liệu đã tải dưới cùng khóa tiếp tục hiện trong lúc yêu cầu mới chạy; lỗi (kể cả 401), trạng thái lỗi cũ và dữ liệu của khóa khác không bao giờ bị giữ lại; không truyền khóa thì hành vi cũ (`EventListPage` không đổi). `EventDetailPage` truyền id sự kiện. Test cũ "a token refresh while 2 seats are selected keeps the selection" khẳng định "Đang tải…" xuất hiện sau khi gia hạn (nó ghi lại chính lỗi); đã đổi thành "a token refresh keeps the seat map mounted: the focused seat keeps focus and the selection stays" (cùng nút DOM trước và sau, `document.activeElement` vẫn là nút đó, không có "Đang tải…").

Teeth (measured): W1 không giữ dữ liệu: 2 đỏ (hook, trang); W2 giữ cả lỗi cũ: 1 đỏ; W3 hiện dữ liệu của khóa khác: 1 đỏ (lần đầu tôi bỏ cả `settled?.` nên nhiều test đỏ vì lỗi khi `settled` còn rỗng, không phải đột biến có nghĩa, inferred; đã thay); W4 trang không truyền khóa: 1 đỏ. Probe G1 của A chạy lại trên stack thật với cây đã sửa (measured, 4.1 phút, 0 POST): phản hồi của endpoint token của Keycloak đến ở giây 241; sau đó nút ghế C:4:16 vẫn là đúng nút DOM trước gia hạn và còn nối với cây, `document.activeElement` vẫn là nút đó, `aria-pressed` vẫn `true`, và MutationObserver không ghi lần nào "Đang tải…", gỡ nút hay mất focus (trước: "Đang tải…" và nút bị gỡ khoảng 50 ms, focus về BODY). **Chưa kiểm:** gia hạn thất bại.

### Cổng sau sửa (measured, cây `feat/phase4c-ui` sau commit `1be0374`)

| Cổng | Kết quả |
|---|---|
| `npm run typecheck`, `npm run lint` | exit 0, không in lỗi |
| `npm test` | **22 file, 496 test** xanh (trước: 21 file, 338); dòng log dài nhất 131 ký tự |
| `npm run test:pact` | 2 file, 12 test xanh; dòng dài nhất 161; `pacts/ticketpool-web-booking-rest.json` md5 `48582c15a1a6169f37a06606a2ce8839` như trước, `git status -- pacts` rỗng |
| `npm run build` | exit 0; 132 module, JS 352.66 kB (gzip 107.51 kB), CSS 1.48 kB; dòng dài nhất 77 |
| bundle | bảy chuỗi đối chứng dương đều có mặt (`grep -cF` = 1 dòng); 18 chuỗi đối chứng âm (id mẫu, id sự kiện dev, `createSession`, `testing-library`, `vitest`, `data-testid`, `PENDING_WIRE`, …) đều 0 trong `dist/assets/index-CX4looar.js` |
| e2e `npx playwright test` (`source /tmp/tp-4b2/env.sh`) | **10 passed ba lần liên tiếp** (19.3 s, 18.1 s, 18.1 s), một worker; dòng log dài nhất 155 |
| Java, `web/package.json`, `package-lock.json`, ba ảnh `phase4c-*.png` | không đổi (`git diff` trống); `git diff --name-status origin/main -- pacts` chỉ có `A pacts/ticketpool-web-booking-rest.json` |

Số booking ghi vào stack thật: **10, đúng hạn mức** (measured, `SELECT` chỉ đọc trên bảng `booking` của Postgres: `count(*)` với `created_at > 2026-12-27 07:53:00+00` bằng 10, từ 07:53:56 đến 08:09:13 UTC). Một của lần chạy riêng test 504 (CONFIRMED) và ba lần chạy đầy đủ, mỗi lần ba (một CONFIRMED, một FAILED, một CANCELLED: ba test e2e đặt chỗ xác nhận, từ chối, hủy). `events.spec.ts` và các probe không tạo booking (0 POST).

### Chưa kiểm (sau phản biện)

- Mọi đường K2, R2 và S2 của A ở trình duyệt thật: chỉ có K1 (504 chèn vào sau booking thật) chạy trên stack; rời trang giữa lúc POST, tải lại giữa lúc POST, và 202 về muộn chỉ có test đơn vị và test trang.
- Teeth của test e2e 504 (xem nhóm 1) và của test Playwright kích thước ghế ở mức dùng booking thật: không chạy; test kích thước ghế có teeth V1 đến V3 vì không tạo booking.
- Giãn poll khi lỗi (1, 2, 4, 8, 10 giây) và bậc theo tuổi sau lỗi chỉ có test với đồng hồ giả, chưa đo ở trình duyệt thật (probe H2 và L3 của A không chạy lại). Màn "Không mở được đơn đặt chỗ" và việc dừng poll đã đo trên stack thật bằng probe H1 (nhóm 2).
- Màn REFUNDING chỉ thấy ở trình duyệt với PAYMENT_TIMEOUT qua GET giả (H3); hai màn REFUNDING còn lại và PAYMENT_TIMEOUT thật chưa thấy; poll ở tab ẩn (A: chưa kiểm, không có `visibilitychange`).
- Gia hạn token thất bại, trình đọc màn hình, axe: như trước.

## Not verified

Chép từ mục "Not verified" của kế hoạch; nhãn plan (not re-run here) cho tới khi một mục Task ở trên đo lại. Mục nào được đo lại thì ghi kết quả ở mục Task tương ứng, không sửa danh sách này.

1. **Nothing in this plan's TypeScript or Java has been compiled or run in the work tree.** Every signature, test name and string above is a plan. What was run: the spikes (F1 to F3, F7 to F12) and a javap of the pact jar (F14).
2. That the new UI works end to end: the e2e of Task 7 is the first proof. In particular F15 (the `ticketpool-web` token has role `customer`, else POST returns 403) and that sign-in returns to `/bookings/:id` (read in code, never run).
3. The sixth existing e2e test (`demo-inventory.sh`) was not run, so "6 of 6" is not claimed; 5 of 6 passed.
4. That `HttpTestTarget` and `MessageTestTarget` skip each other's interactions in one `@PactFolder` (F14, inferred). The RANDOM_PORT subclass shape is the existing `WireEdgeTest`, read, not run by me.
   Also unverified: that oidc-client-ts silent renewal works against this Keycloak (D9, inferred).
5. Behaviour of `test_refund_fails` and `test_random` through the UI; the paths EXPIRED, HOLD_TIMEOUT, PAYMENT_TIMEOUT and `attention` were never reached on the live stack (ADR 0010: simulated peers only), so their screens are tested against fixtures only. `CARD_DECLINED` comes from `verify-phase4b.sh` and the saga code, not from my run.
6. Through the Vite proxy only a rejected POST (400) and a GET were run; the 202 path through port 5173 was not.
7. `crypto.randomUUID` in the browser (secure context on localhost: inferred); the tests inject the key generator.
8. Task sizes are guesses; the 200 KB PNG limit is untested until Task 7; no CI run happened (the behaviour of `web.yml` and `booking.yml` on the new pact is inferred from their paths and checks).
9. The dev stack was changed by the spikes (F12): event opened, seat C:4:13 sold, five extra bookings. Resetting is the controller's call (`docs/runbooks/reset-inventory.md` or `demo-inventory.sh`).
