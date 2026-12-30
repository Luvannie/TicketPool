# TicketPool

[![gateway](https://github.com/Luvannie/TicketPool/actions/workflows/gateway.yml/badge.svg)](https://github.com/Luvannie/TicketPool/actions/workflows/gateway.yml)
[![event-catalog](https://github.com/Luvannie/TicketPool/actions/workflows/event-catalog.yml/badge.svg)](https://github.com/Luvannie/TicketPool/actions/workflows/event-catalog.yml)
[![seat-inventory](https://github.com/Luvannie/TicketPool/actions/workflows/seat-inventory.yml/badge.svg)](https://github.com/Luvannie/TicketPool/actions/workflows/seat-inventory.yml)
[![payment](https://github.com/Luvannie/TicketPool/actions/workflows/payment.yml/badge.svg)](https://github.com/Luvannie/TicketPool/actions/workflows/payment.yml)
[![booking](https://github.com/Luvannie/TicketPool/actions/workflows/booking.yml/badge.svg)](https://github.com/Luvannie/TicketPool/actions/workflows/booking.yml)
[![realtime](https://github.com/Luvannie/TicketPool/actions/workflows/realtime.yml/badge.svg)](https://github.com/Luvannie/TicketPool/actions/workflows/realtime.yml)
[![notification](https://github.com/Luvannie/TicketPool/actions/workflows/notification.yml/badge.svg)](https://github.com/Luvannie/TicketPool/actions/workflows/notification.yml)
[![web](https://github.com/Luvannie/TicketPool/actions/workflows/web.yml/badge.svg)](https://github.com/Luvannie/TicketPool/actions/workflows/web.yml)

A microservice ticketing system built to practise the hard parts of the problem: **never selling the same seat twice** under concurrent load, and keeping services independent behind a single authenticated entry point.

Hệ thống bán vé theo kiến trúc microservice. Trọng tâm: **một ghế không bao giờ bán hai lần** khi nhiều người đặt cùng lúc, và các service độc lập sau một cổng xác thực duy nhất. (Tiếng Việt ở cuối trang.)

Java 25 · Spring Boot 4 · Spring Cloud Gateway · PostgreSQL · jOOQ · Flyway · Keycloak (OIDC) · Kafka · Redis · React 19 · TypeScript · Testcontainers · Pact · Playwright · Docker Compose

## Status

| Phase | Scope | State |
|---|---|---|
| 1 | Compose stack, Keycloak, gateway with JWT validation, CI | done |
| 2 | event-catalog service and React UI (event list, seat map) | done |
| 3 | seat-inventory: hold / confirm / release with double-sale protection | done |
| 4a | messaging foundation (outbox, relay, inbox) and seat-inventory over Kafka, expiry sweeper | done |
| 4b-1 | payment service: charge and refund over Kafka, idempotent, asynchronous completion | done |
| 4b-2 | booking service and the saga with compensation, headless | done |
| 4c | UI hold and pay flow: seat selection, payment test mode, live booking status, cancel | done |
| 5a | realtime: seat changes pushed to the browser over Server-Sent Events from the Kafka seat facts, polling fallback | done |
| 5b | notification: ticket by e-mail with retries and a lease, ticket on the booking page | done |
| 5c-7 | waiting room and rate limit, observability, k6, Kubernetes | planned |

## Architecture

```mermaid
flowchart LR
  user([User]) --> web[Web React]
  web -- OIDC PKCE --> kc[Keycloak]
  web -- Bearer JWT --> gw[Gateway :8080]
  gw -- /api/events/** --> cat[event-catalog]
  gw -- /api/inventory/** --> inv[seat-inventory]
  inv -- REST + organizer JWT --> cat
  cat --> pgc[(Postgres: catalog)]
  inv --> pgi[(Postgres: inventory)]
  gw -- /api/bookings/** --> bk[booking]
  gw -- /api/realtime/** SSE --> rt[realtime]
  inv -- Kafka facts --> rt
  gw -- /api/notifications/** --> nt[notification]
  bk -- Kafka booking.events --> nt
  nt --> pgn[(Postgres: notify)]
  bk -- Kafka --> inv
  bk -- Kafka --> pay[payment]
  bk --> pgb[(Postgres: booking)]
```

Per-phase diagrams with sequence flows: [docs/architecture/](docs/architecture/README.md).

## The interesting part: no double sale

A seat moves `AVAILABLE -> HELD -> SOLD`. Holding is **one conditional `UPDATE`** whose affected row count is compared with the number of seats requested; a shortfall rolls the whole transaction back, so a request either gets every seat or none. Locks are taken in a fixed order (`ORDER BY ... FOR UPDATE`), the database clock is the only time source, and hold expiry needs no background job.

Evidence, not claims:
- `HoldConcurrencyTest`: 32 threads on one seat, overlapping groups requested in opposite order, redelivered hold ids, and a random mix of hold/confirm/release that asserts no seat is ever sold twice. Real PostgreSQL via Testcontainers, no mocks.
- The tests have teeth: replacing the atomic update with read-then-write makes 4 of 5 fail.
- Honest limit: removing the `ORDER BY` does **not** make any test fail, so lock ordering is kept as defence in depth and is not proven by tests ([ADR 0005](docs/adr/0005-phase3-deviations.md)).
- An adversarial review of phase 3 found no double sale; the findings it did prove were fixed or recorded as deferred.

Design decisions: [ADR 0004](docs/adr/0004-seat-inventory-design.md). Deviations from the plan and measured numbers: [ADR 0003](docs/adr/0003-phase2-deviations.md), [ADR 0005](docs/adr/0005-phase3-deviations.md).

![Seat map with held, sold and available seats](docs/evidence/phase3-seat-status.png)

## Messaging without lost or duplicated work

seat-inventory takes `HoldSeats`, `ConfirmSeats`, `ReleaseSeats` from Kafka and answers each exactly once. Design: [ADR 0006](docs/adr/0006-messaging-and-saga-contract.md); page with diagrams: [docs/architecture/phase-4a-messaging.md](docs/architecture/phase-4a-messaging.md).

- Outbox written in the same transaction as the change; one relay per service under a transaction-level advisory lock. A redelivered command hits the inbox table and gets no second reply. A business failure is a committed reply, not a DLT entry.
- Real Postgres and Kafka via Testcontainers: 62 tests in libs/messaging, 110 in seat-inventory, 97 in payment, 560 in booking (gateway 7, event-catalog 36; 872 in total).
- Teeth, measured: removing the advisory lock fails 2 relay tests; replacing the savepoint (`NESTED`) with `REQUIRED` fails 6 handler and 3 Kafka tests; removing the sweeper's row lock fails the confirm-vs-sweeper race test (26 violations in 60 rounds).
- Retry blocks in place (3 attempts, 1 s apart), then `seat-inventory.commands.DLT`. No JWT travels over Kafka.
- Deviations from the plan and measured numbers: [ADR 0007](docs/adr/0007-phase4a-deviations.md).

## Payment over Kafka

payment takes `ChargePayment` and `RefundPayment` from Kafka and answers each exactly once (a slow charge that a refund voids while it is still pending gets no charge reply, only the refund reply); the outcome comes from a test token, there is no real processor. Design: [ADR 0008](docs/adr/0008-phase4b-payment-and-booking-design.md); page with diagrams: [docs/architecture/phase-4b1-payment.md](docs/architecture/phase-4b1-payment.md).

- One row per booking is the source of truth. Two simultaneous charges for one booking serialize on that row (`INSERT ... ON CONFLICT DO NOTHING`, then `SELECT ... FOR UPDATE`) and give one result; a refund that arrives before the charge leaves a tombstone, so the late charge fails with `PAYMENT_VOIDED`.
- `test_slow` is completed later by a scheduled completer on the database clock; a refund that lands first voids the row and the completer never charges it (removing the status guard turns the test red, measured; that test runs the refund and the completer one after the other, so a true race between them is not tested).
- The Kafka error handler (retry, then `<topic>.DLT`, malformed messages straight to the DLT) now lives in `libs/messaging`, shared by seat-inventory and payment.
- Deviations and measured numbers: [ADR 0009](docs/adr/0009-phase4b1-deviations.md).

## Booking: a saga over Kafka and REST

booking takes `POST /api/bookings` (header `Idempotency-Key`) behind the gateway, answers 202, and drives the purchase: hold the seats in seat-inventory, charge in payment, confirm the seats; when a step fails, times out or the customer cancels, it compensates (release the seats, refund). Design: [ADR 0008](docs/adr/0008-phase4b-payment-and-booking-design.md); page with diagrams: [docs/architecture/phase-4b2-booking.md](docs/architecture/phase-4b2-booking.md).

- The saga is a pure function of (state, input): 8 states and 14 inputs give 112 pairs, and a table test requires every pair to have exactly one expected result. A payment that arrives after the booking ended as FAILED, EXPIRED or CANCELLED gets a refund; a CONFIRMED booking never does.
- One road to the outbox: only a row locked with `SELECT ... FOR UPDATE` (`LockedBooking`) can write a command or an event, ArchUnit enforces it, and every message gets a fresh `messageId`. The state change and the outgoing messages commit together.
- Every waiting state has a deadline on the database clock. A job (every 5 s, one transaction per row, re-check after the row lock) enforces the deadlines: a booking waiting for the hold or for payment is failed or refunded when its deadline passes, and one waiting for a confirm or refund reply (CONFIRMING, REFUNDING) is resent at most 5 times and then flagged `attention` for a human instead of being refunded blindly.
- Real Postgres and Kafka via Testcontainers, and message Pact both ways between booking, seat-inventory and payment (four files, 16 interactions; the providers are verified against the real handlers and the real outbox rows). `scripts/verify-phase4b.sh` runs five cases through the gateway on the real stack.
- An adversarial review found two HTTP-level 500s (multipart and form bodies) that MockMvc cannot see; the fix is covered by tests over real Tomcat (`WireEdgeTest`).
- Honest limits: the EXPIRED, payment-timeout and `attention` paths are proven only against simulated peers; there is no request body size limit; a row stuck at the head of the deadline queue can starve healthy rows; booking read 73.68% of its memory limit after load (an earlier reading was 79.11%, 4.5 MiB under the 80% target; one sample each).
- Deviations and measured numbers: [ADR 0010](docs/adr/0010-phase4b2-deviations.md).

## UI: hold and pay flow

A signed-in customer picks up to 8 seats, chooses a payment test mode (there is no real card and no processor), reserves them and watches the booking run to a clear end state; a reload resumes the same booking. This phase is web only plus one additive Java field: the booking view gained `paymentDeadline`. The screens are in Vietnamese (the whole app is), so the captions below are in English. Page with diagrams, the state-to-screen table and the limits: [docs/architecture/phase-4c-ui.md](docs/architecture/phase-4c-ui.md).

![Confirmed booking: "Đặt chỗ thành công", seat, total and reference](docs/evidence/phase4c-confirmed.png)

![Declined card: "Đặt chỗ không thành công", the seat is released](docs/evidence/phase4c-declined.png)

![Waiting for payment: countdown to the payment deadline and the cancel confirmation](docs/evidence/phase4c-payment-pending.png)

- The text on screen is a pure function of the booking view (`presentBooking`), covered for all 8 states. Seat conflicts and declined cards are not HTTP errors: `POST /api/bookings` answers 202 and the booking ends FAILED with a code, which the page turns into a sentence.
- Retries are safe. The `Idempotency-Key` is one UUID per draft (event, sorted seats, payment mode), kept in `sessionStorage`; double clicks, network errors and 5xx reuse it. A request whose result is unknown is frozen: the panel shows exactly what was sent and offers only to send it again, even after a reload, so a lost 202 cannot lead to a second booking; a booking created while the user was away is linked from the event page. After a terminal state the key is forgotten so the same seats can be tried again.
- Updates come through one hook (`useBookingFeed`) that polls every 1 s, then 3 s and 10 s as the booking ages, backs off 1, 2, 4, 8 then 10 s while polls fail, and stops at a terminal state or a client error a retry cannot change (that screen has a retry button). The seat map, unlike this page, is pushed since phase 5a (next section).
- The countdown counts to `paymentDeadline` (the real payment deadline, 120 s in this configuration), shown only while the booking waits for payment. The first version counted to the 10 minute seat hold, five times too long; measured against the database and fixed in the same phase (ADR 0011, Task 7b). It reads the server clock from the `Date` header, which has 1 s resolution: the countdown can open at 2:01.
- Tests, measured in the final gate of this phase: web 22 files and 496 tests; Pact consumer 2 files and 12 tests, whose 8 web to booking interactions (`pacts/ticketpool-web-booking-rest.json`) the booking provider verifies over real Tomcat; Playwright 10 tests (4 new: confirm after an injected gateway timeout, decline, cancel, seat size) against the live stack; Java reactor 872 tests (62 + 7 + 36 + 110 + 97 + 560). The deliberate mutations and what they turned red are recorded in [ADR 0011](docs/adr/0011-phase4c-deviations.md); two in Task 5 first stayed green until a test was added.
- Honest limits: Vietnamese only; no list of my bookings (resume = the URL); polling, no push; the e2e runs by hand against the live stack, only in Chromium, and is not in CI; no screen reader and no axe run; every FAILED reason except CARD_DECLINED, the EXPIRED screen and the network-error and booking-page 401 handling have no browser evidence (fixtures only); the 120 s payment timeout was never observed; the diagrams are not rendered.
- Deviations and measured numbers: [ADR 0011](docs/adr/0011-phase4c-deviations.md).

## Realtime seat map (phase 5a)

A second browser sees a seat held, sold or released by someone else in about half a second instead of up to five, and the seat map keeps working by polling when the stream is not available. The new `realtime` service (no database, Spring MVC on virtual threads) reads the `seat-inventory.facts` topic without a consumer group and relays each fact to the open Server-Sent Events streams of that event; the gateway gets one route (`/api/realtime/**`); the web hook `useSeatMap` reads the existing REST snapshot after the stream's `ready` frame and replays the deltas it buffered meanwhile. Page with diagrams, the frame contract and the limits: [docs/architecture/phase-5a-realtime.md](docs/architecture/phase-5a-realtime.md) (the diagrams have not been rendered).

![The event page with the live status line "Đang cập nhật trực tiếp." above the seat map](docs/evidence/phase5a-live.png)

- **No snapshot in the stream, and no version rule.** The fact `version` comes from one global sequence: on 401 real facts it jumped by 1 up to 417 with nothing lost and fell back 7 times (inventory resets), so "reload when the version jumps" would reload all the time and "drop facts below the snapshot version" would lose changes. Instead any gap (stream closed or silent for 40 s, `resync`, reconnect) means a fresh snapshot, and the server registers the connection before it sends `ready` so a change is either in that snapshot or arrives as a delta. This deviates from spec 4.7 on purpose ([ADR 0012](docs/adr/0012-phase5-design.md), D2 and D3).
- **Bounded by construction.** One bounded queue per connection (64): a client that cannot keep up gets `resync OVERFLOW` and is closed, never a silent gap, and the Kafka thread never waits for a client. Caps: 10 streams per user and 800 per instance (503 `STREAM_CAPACITY`, then the web polls). The server closes a stream at its token's expiry; the token travels in the `Authorization` header only (the gateway checks it and realtime checks it again).
- **Contracts.** A golden frames file that the Java writer must match byte for byte and the web parser must read; a message pact between seat-inventory (provider `seat-inventory-facts`) and realtime, 4 interactions, verified against the real hold, sell, release and expiry code paths.
- **Evidence on the real stack.** `web/e2e/realtime.spec.ts` (two browser contexts of one user): the second browser shows the hold within 1700 ms of the first one's click with **zero** snapshot requests in between (calibration, 10 samples: hold p95 587 ms, release p95 649 ms; the old polling showed 2968, 2974 and 4968 ms in 3 samples that are phase-locked to the poll ticks, so they show the order of magnitude, not a distribution), and with the stream blocked the map still follows by polling and says so. `scripts/verify-phase5a.sh` runs the stream through the gateway with a real token: HELD and AVAILABLE frames 0.3 to 0.8 s after a booking and its cancel (298 and 751 ms in the final run), a heartbeat about 15 s after the last frame, the per-user cap, and no token in any log.
- **Memory gate, with a failure on the way** ([resource-baseline.md](docs/runbooks/resource-baseline.md)). 1000 idle streams with the first configuration (`-Xmx128m`) made realtime run out of Java heap at about 690 streams; at least one of the two containers went over the 80% line in five of the seven attempts. The committed configuration (realtime `-Xmx176m` and a cap of 800, gateway `-Xmx176m` with a ZGC soft max of 128 MiB) stayed under 409.6 MiB in the two runs of it (largest samples 393.9 and 401.5 MiB, with 8 to 16 MiB to spare, which is less than the run-to-run noise of about 40 MiB seen on the gateway). One realtime instance therefore holds 800 streams, not the 1000 the design asked for.
- Tests, measured in the final gate of this phase: Java reactor 1121 tests (62 + 12 + 36 + 114 + 97 + 560 + 240, the last being realtime: 222 at the first gate, 236 after the Java fixes of the review, 240 after the last one; the realtime module was re-run in full after them, the other modules did not change and were not re-run, so the sum is added by hand); web 30 files and 649 tests (after the web fixes of the adversarial review, ADR 0013); Pact consumer 2 files and 12 tests; Playwright 14 tests (4 new) against the live stack; `scripts/verify-phase5a.sh` 10 checks and `scripts/verify-phase4b.sh` both PASS. The deliberate mutations and what they turned red are recorded per task in [ADR 0013](docs/adr/0013-phase5a-deviations.md). The final gate also caught a flaky phase 4c test (the `BookingPage` 401 screen: the sign-out runs in an effect that the assertion did not wait for), which failed in 2 of 4 full runs and was fixed; 8 full runs after the fix were green.
- Honest limits: one instance only was run; the browser limit of about 6 connections per origin (HTTP/1.1) was measured by a reviewer (six tabs of one profile: the booking POST had no answer at 20 s) and is handled by holding the stream only while the tab is visible, so about 5 visible windows of one profile still use it up; direct SQL resets emit no facts, so an open page only sees them at its next snapshot; heartbeats prove the socket, not Kafka (the 60 s check poll is the bound); the booking page still polls; a client that drops holds its server slot for about 30 s through the gateway (74 to 75 s measured on the published port 18085); the diagrams are not rendered; CI of PR 7 ran all eight workflows green on Linux, including the new `realtime.yml` with its Docker build and Trivy scan.
- Deviations and measured numbers: [ADR 0013](docs/adr/0013-phase5a-deviations.md).

## Ticket by e-mail (phase 5b)

A customer whose booking is confirmed gets the ticket by e-mail and can open it from the booking page with "Xem vé". The new `notification` service reads `booking.events`, stores one row per confirmed booking, sends the mail from its own job and serves the ticket at `GET /api/notifications/{bookingId}/ticket`. By default no real mail leaves: the service logs one line per mail. An SMTP host is a setting, and the only one tried is mailpit, a fake inbox in Compose. Page with diagrams and limits: [docs/architecture/phase-5b-notification.md](docs/architecture/phase-5b-notification.md) (its two diagrams parse in mermaid 11.17.2; they have not been rendered).

![The ticket on the booking page: code and seat](docs/evidence/phase5b-ticket.png)

- **A failing mail server stays the mail server's problem.** The job claims one due row with a lease in a short transaction, sends with no transaction and no database connection held, and records the result in another. Six attempts, with waits of 1 s, 5 s, 30 s, 2 min and 10 min between them, then FAILED. The booking stays CONFIRMED and the ticket readable.
- **Inside this service the address has one place and an end.** It sits in one column while the mail is pending and is deleted by the statement that ends the row; a CHECK constraint refuses it in any other state. There is no dead-letter topic, because that would be one more store of addresses (this departs from the spec on purpose, [ADR 0014](docs/adr/0014-phase5b-deviations.md) V3).
- **The ticket of somebody else is the same 404 as no ticket**, so the endpoint does not tell which booking ids exist.
- **Evidence on the real stack (measured).** `scripts/verify-phase5b.sh`, 7 checks with real Keycloak tokens through the gateway: one booking gives one mail, a second `BookingConfirmed` changes nothing, a recipient that always fails ends FAILED after six attempts, and with every mail failing a real booking is still CONFIRMED with a readable ticket. No address and no token in the service's log. An interrupt in the middle of the failure phase (TERM, INT, HUP) puts the container back on its defaults, and a run killed with `kill -9` is repaired by the next one before it sells a seat (both on the live stack, `scripts/test-verify-phase5b-interrupt.sh`); a second run at the same time is refused, shown against a fake docker only (`scripts/test-verify-phase5b-stub.sh`).
- Tests, measured in the final gate after review round 1: Java reactor 1287 tests in one run (62 + 15 + 36 + 114 + 97 + 563 + 240 + 160, the last being notification); web 31 files and 664 tests; Pact consumer 2 files and 12 tests; Playwright 14 tests against the live stack; the phase 4b, 5a and 5b scripts all pass. Trivy found no fixable CRITICAL or HIGH in the notification image at the gate of Task 15 and in the reviewer's run; it was not run again after review round 1 (no `pom.xml` changed; CI runs it, and GitHub CI has not run on this branch yet). After review round 2 (five small fixes) only the notification module (165 tests), the web tests (666) and the stub harness (15 cases) were run again, plus one `verify-phase5b.sh` on the rebuilt container; the rest of the gate was not. The deliberate mutations are recorded per task in ADR 0014.
- Honest limits: at-least-once, not exactly-once (a crash between send and record, or a mail server that takes the mail and needs more than 30 s to say so, sends the same mail again, with the same `Message-ID`; an ordinary stop does not); bookings confirmed before the service's first start get no mail and no ticket; a permanent rejection is retried like any other failure; no TLS and no SMTP login; a FAILED mail cannot be sent again by hand; the log pins that keep addresses and tokens out are proven at root=DEBUG and not at TRACE (the reviewer saw a bearer token, an address and an owner in the log at TRACE), so never enable TRACE where tokens or addresses are real, and a rejected header leaves no log line at all (ADR 0014, FX-5); one instance was run, two only in a test; the address also stays in booking's table and in the `booking.events` topic, which this phase does not change; rows are never cleaned up; the gateway answers 500 rather than 502 while it cannot reach the service.
- Deviations and measured numbers: [ADR 0014](docs/adr/0014-phase5b-deviations.md).

## Run it

Needs Docker, JDK 25, Node 24. Create `.env` from `.env.example` first.

```bash
docker compose --env-file .env -f deploy/compose/compose.yaml --profile core up -d --build
bash scripts/verify-phase1.sh   # gateway rejects anonymous, accepts a Keycloak token
bash scripts/verify-phase3.sh   # open sale as organizer, read the seat snapshot
bash scripts/verify-phase4a.sh  # hold, conflict, release and expiry through real Kafka (about 160 s)
bash scripts/verify-phase4b1.sh # payment: charge, refund, async completion and DLT through real Kafka (about 80 s)
bash scripts/verify-phase4b.sh  # booking: happy path, declined card, idempotency, access and cancel through the gateway (about 25 s; sells one seat per run)
bash scripts/verify-phase5a.sh  # realtime: SSE stream through the gateway with a real token, seat frames for a booking and its cancel, heartbeat, per-user cap (about 35 s; one booking, cancelled)
bash scripts/verify-phase5b.sh  # notification: ticket, one mail, duplicates, mail failure (about 70 s; sells two seats, recreates the notification container)
bash scripts/test-verify-phase5b-stub.sh  # how that script ends (kill -9, hangup, two runs at once) against a fake docker: touches nothing, about 3.5 min
cd web && npm ci && npm run dev  # UI on http://localhost:5173 (alice / alice-dev)
```

To see the mails in a fake inbox at http://127.0.0.1:18025 (the second command goes back to logging only):

```bash
NOTIFICATION_MAIL_SMTP_HOST=mailpit docker compose --env-file .env -f deploy/compose/compose.yaml --profile core --profile mail up -d --no-deps mailpit notification
docker compose --env-file .env -f deploy/compose/compose.yaml --profile core up -d --no-deps notification && docker compose --env-file .env -f deploy/compose/compose.yaml --profile mail rm -sf mailpit
```

Dev users: `alice` (customer), `olivia` (organizer). The passwords in this repo are local development fixtures bound to 127.0.0.1.

Tests: `mvn -B test` (needs Docker for Testcontainers), `cd web && npm test && npm run test:pact`. `cd web && npm run e2e` runs Playwright against the live Compose stack: it sells one seat of the dev event and resets that event's seats (see [docs/runbooks/reset-inventory.md](docs/runbooks/reset-inventory.md)); CI does not run it.

## Engineering practices

- Layer rules enforced by ArchUnit; services may not depend on each other.
- Consumer-driven contracts with Pact: HTTP between web and event-catalog (4 interactions) and seat-inventory and event-catalog (2), HTTP between web and booking (8, provider `booking-rest`), and message Pact between booking, seat-inventory and payment (four files, 16 interactions), between seat-inventory and realtime (4) and between booking and notification (3).
- Security tests push realistic Keycloak-shaped JWTs through the real filter chain.
- CI per service with actionlint-checked workflows, pinned action SHAs, gitleaks and a Trivy image scan.
- Measured memory per container is tracked in [docs/runbooks/resource-baseline.md](docs/runbooks/resource-baseline.md).

## Limits and known gaps

The UI is Vietnamese only, has no list of my bookings, and its booking page polls (the seat map is pushed since phase 5a, see "Realtime seat map" above; one realtime instance holds 800 streams); payment decides outcomes from test tokens and never talks to a real processor. seat-inventory, payment, booking, realtime and notification use Kafka; Redis is unused. Deferred on purpose and written down: Redis cache, hold ownership checks (they belong to booking's REST API), `aud`/`azp` validation, outbox and inbox cleanup. The snapshot version moves when a hold lapses only from the moment the sweeper runs (up to 5 s late). Other honest limits: the relay's `ORDER BY id` and the sweeper's `SKIP LOCKED` are not proven by any test; one outbox row that can never be sent blocks all outgoing messages of that service (no DLQ for the outbox); relay throughput is unmeasured; seat-inventory sits at 78.3% of its memory limit, 8.5 MiB under the 80% target, payment at 70.6% (one sample each; payment read 76.3% at one idle moment, 18.9 MiB under the target) and booking at 73.68% after load (readings of 78.08% and 79.11% earlier on the same container, the latter 4.5 MiB under the target). See ADR 0005, ADR 0006, ADR 0007, ADR 0008, ADR 0009, ADR 0010, ADR 0011, ADR 0012, ADR 0013 and ADR 0014.

---

## Tiếng Việt

TicketPool là hệ thống bán vé microservice dùng để luyện các phần khó: **chống bán trùng ghế** khi tải đồng thời, và tách service độc lập sau một cổng kiểm token.

- **Hiện có:** gateway kiểm JWT, Keycloak, event-catalog, seat-inventory (nhận lệnh qua Kafka với outbox và inbox, có sweeper nhả hold hết hạn), payment (nhận lệnh thanh toán qua Kafka, idempotent theo booking, hoàn tất bất đồng bộ), booking (REST tạo, đọc, hủy; saga giữ ghế, tính tiền, xác nhận và bù trừ; job hạn), realtime (đọc fact ghế từ Kafka không cần consumer group và đẩy tới trình duyệt qua SSE; cổng thêm một route; kiểm JWT lần nữa; trần 10 luồng mỗi người và 800 luồng mỗi instance), notification (đọc `booking.events`, gửi vé qua thư với tối đa sáu lần thử và lease, trả vé cho chủ booking; mặc định chỉ ghi log chứ không gửi thư thật), giao diện React xem sơ đồ ghế và trạng thái ghế theo thời gian thực (SSE; quay về polling 5 giây khi luồng không dùng được), chọn tối đa 8 ghế, đặt ghế với chế độ thanh toán thử nghiệm, theo dõi booking đến trạng thái cuối (polling 1 đến 10 giây), hủy, và xem vé khi đã xác nhận.
- **Chống bán trùng:** giữ ghế bằng một câu `UPDATE` có điều kiện, so số dòng với số ghế yêu cầu, thiếu thì rollback toàn bộ. Có test đồng thời trên PostgreSQL thật; thay bằng "đọc rồi ghi" thì test đỏ.
- **Giới hạn thật:** bỏ `ORDER BY` khóa ghế, `ORDER BY id` của relay hay `SKIP LOCKED` của sweeper đều không làm test nào đỏ, nên chúng là lớp phòng thủ, chưa được chứng minh. seat-inventory dùng 78.3% và payment dùng 70.6% giới hạn bộ nhớ (mỗi service một mẫu; payment từng đọc 76.3% lúc rảnh, cách ngưỡng 80% 18.9 MiB). booking dùng 73.68% sau tải (từng đọc 78.08% và 79.11%, lần sau cách ngưỡng 4.5 MiB). Nhánh EXPIRED, timeout thanh toán và attention của booking chỉ được thử với peer giả. realtime (giai đoạn 5a): với `-Xmx128m` ban đầu nó hết heap ở khoảng 690 luồng; cấu hình được commit (`-Xmx176m`, 800 luồng mỗi instance) qua quy tắc 80% trong hai lần chạy với biên chỉ 8 đến 16 MiB, nhỏ hơn dao động 40 MiB giữa các lần chạy cùng cấu hình; muốn 1000 luồng cần sửa mã hoặc nâng giới hạn bộ nhớ (xem docs/runbooks/resource-baseline.md).
- **Giới hạn của thư vé (giai đoạn 5b):** gửi ít nhất một lần, không phải đúng một lần; booking xác nhận trước lần khởi động đầu của notification không có thư và không có vé; chưa chạy với mail server thật nào, chỉ với mailpit (hộp thư giả); địa chỉ của khách vẫn còn trong bảng của booking và trong topic `booking.events`; log chỉ được ghim chống lộ địa chỉ và token ở root=DEBUG, không phải TRACE (đừng bật TRACE trên dữ liệu thật), và một header bị từ chối không để lại dòng log nào.
- **Chưa có:** waiting room và rate limit (giai đoạn 5c), danh sách booking của tôi, Kubernetes (xem bảng Status). Giao diện chỉ có tiếng Việt, e2e chạy tay với stack thật và chỉ trên Chromium.
- **Chạy thử:** xem mục "Run it". Tài liệu kiến trúc theo từng giai đoạn: [docs/architecture/](docs/architecture/README.md). Quyết định thiết kế: [docs/adr/](docs/adr/).
