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

## Task 1

## Task 2

## Task 3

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
