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
