# ADR 0011 – Phase 4c deviations and measured results

Trạng thái: đang làm (2026-12-27). Ghi theo từng task của kế hoạch `docs/superpowers/plans/2026-12-27-phase4c-ui.md` (HEAD 15bca16). Mỗi mục: kết quả đo thật, lệch so với kế hoạch, lý do. Nhãn: measured (đã chạy trong cây làm việc này và thấy kết quả trong output lệnh), inferred (suy ra từ mã), guess (chưa kiểm), plan (not re-run here) (chép từ kế hoạch; người viết kế hoạch đo trong bản sao tạm `/tmp/tp-4c/web`, chưa chạy lại trong cây này).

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

## Task 4

## Task 5

## Task 6

## Task 7

## Task 8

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
