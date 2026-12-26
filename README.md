# TicketPool

[![gateway](https://github.com/Luvannie/TicketPool/actions/workflows/gateway.yml/badge.svg)](https://github.com/Luvannie/TicketPool/actions/workflows/gateway.yml)
[![event-catalog](https://github.com/Luvannie/TicketPool/actions/workflows/event-catalog.yml/badge.svg)](https://github.com/Luvannie/TicketPool/actions/workflows/event-catalog.yml)
[![seat-inventory](https://github.com/Luvannie/TicketPool/actions/workflows/seat-inventory.yml/badge.svg)](https://github.com/Luvannie/TicketPool/actions/workflows/seat-inventory.yml)
[![payment](https://github.com/Luvannie/TicketPool/actions/workflows/payment.yml/badge.svg)](https://github.com/Luvannie/TicketPool/actions/workflows/payment.yml)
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
| 4b-2 | booking service and the saga with compensation, headless | next |
| 4c | UI hold and pay flow | planned |
| 5-7 | realtime, notification, waiting room, observability, k6, Kubernetes | planned |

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
- Real Postgres and Kafka via Testcontainers: 35 tests in libs/messaging, 100 in seat-inventory, 79 in payment (gateway 4, event-catalog 36).
- Teeth, measured: removing the advisory lock fails 2 relay tests; replacing the savepoint (`NESTED`) with `REQUIRED` fails 6 handler and 3 Kafka tests; removing the sweeper's row lock fails the confirm-vs-sweeper race test (26 violations in 60 rounds).
- Retry blocks in place (3 attempts, 1 s apart), then `seat-inventory.commands.DLT`. No JWT travels over Kafka.
- Deviations from the plan and measured numbers: [ADR 0007](docs/adr/0007-phase4a-deviations.md).

## Payment over Kafka

payment takes `ChargePayment` and `RefundPayment` from Kafka and answers each exactly once (a slow charge that a refund voids while it is still pending gets no charge reply, only the refund reply); the outcome comes from a test token, there is no real processor. Design: [ADR 0008](docs/adr/0008-phase4b-payment-and-booking-design.md); page with diagrams: [docs/architecture/phase-4b1-payment.md](docs/architecture/phase-4b1-payment.md).

- One row per booking is the source of truth. Two simultaneous charges for one booking serialize on that row (`INSERT ... ON CONFLICT DO NOTHING`, then `SELECT ... FOR UPDATE`) and give one result; a refund that arrives before the charge leaves a tombstone, so the late charge fails with `PAYMENT_VOIDED`.
- `test_slow` is completed later by a scheduled completer on the database clock; a refund that lands first voids the row and the completer never charges it (removing the status guard turns the test red, measured; that test runs the refund and the completer one after the other, so a true race between them is not tested).
- The Kafka error handler (retry, then `<topic>.DLT`, malformed messages straight to the DLT) now lives in `libs/messaging`, shared by seat-inventory and payment.
- Deviations and measured numbers: [ADR 0009](docs/adr/0009-phase4b1-deviations.md).

## Run it

Needs Docker, JDK 25, Node 24. Create `.env` from `.env.example` first.

```bash
docker compose --env-file .env -f deploy/compose/compose.yaml --profile core up -d --build
bash scripts/verify-phase1.sh   # gateway rejects anonymous, accepts a Keycloak token
bash scripts/verify-phase3.sh   # open sale as organizer, read the seat snapshot
bash scripts/verify-phase4a.sh  # hold, conflict, release and expiry through real Kafka (about 160 s)
bash scripts/verify-phase4b1.sh # payment: charge, refund, async completion and DLT through real Kafka (about 80 s)
cd web && npm ci && npm run dev  # UI on http://localhost:5173 (alice / alice-dev)
```

Dev users: `alice` (customer), `olivia` (organizer). The passwords in this repo are local development fixtures bound to 127.0.0.1.

Tests: `mvn -B test` (needs Docker for Testcontainers), `cd web && npm test && npm run e2e`.

## Engineering practices

- Layer rules enforced by ArchUnit; services may not depend on each other.
- Consumer-driven contracts with Pact between web, seat-inventory and event-catalog.
- Security tests push realistic Keycloak-shaped JWTs through the real filter chain.
- CI per service with actionlint-checked workflows, pinned action SHAs, gitleaks and a Trivy image scan.
- Measured memory per container is tracked in [docs/runbooks/resource-baseline.md](docs/runbooks/resource-baseline.md).

## Limits and known gaps

No booking flow yet (phase 4b-2); payment decides outcomes from test tokens and never talks to a real processor. Only seat-inventory and payment use Kafka; Redis is unused. Deferred on purpose and written down: Redis cache, hold ownership checks (they belong to booking's REST API), `aud`/`azp` validation, outbox and inbox cleanup. The snapshot version moves when a hold lapses only from the moment the sweeper runs (up to 5 s late). Other honest limits: the relay's `ORDER BY id` and the sweeper's `SKIP LOCKED` are not proven by any test; one outbox row that can never be sent blocks all outgoing messages of that service (no DLQ for the outbox); relay throughput is unmeasured; seat-inventory sits at 78.3% of its memory limit, 8.5 MiB under the 80% target, and payment at 70.6% (one sample each; payment read 76.3% at one idle moment, 18.9 MiB under the target). See ADR 0005, ADR 0006, ADR 0007, ADR 0008 and ADR 0009.

---

## Tiếng Việt

TicketPool là hệ thống bán vé microservice dùng để luyện các phần khó: **chống bán trùng ghế** khi tải đồng thời, và tách service độc lập sau một cổng kiểm token.

- **Hiện có:** gateway kiểm JWT, Keycloak, event-catalog, seat-inventory (nhận lệnh qua Kafka với outbox và inbox, có sweeper nhả hold hết hạn), payment (nhận lệnh thanh toán qua Kafka, idempotent theo booking, hoàn tất bất đồng bộ), giao diện React xem sơ đồ ghế và trạng thái ghế theo thời gian gần thực (polling 5 giây).
- **Chống bán trùng:** giữ ghế bằng một câu `UPDATE` có điều kiện, so số dòng với số ghế yêu cầu, thiếu thì rollback toàn bộ. Có test đồng thời trên PostgreSQL thật; thay bằng "đọc rồi ghi" thì test đỏ.
- **Giới hạn thật:** bỏ `ORDER BY` khóa ghế, `ORDER BY id` của relay hay `SKIP LOCKED` của sweeper đều không làm test nào đỏ, nên chúng là lớp phòng thủ, chưa được chứng minh. seat-inventory dùng 78.3% và payment dùng 70.6% giới hạn bộ nhớ (mỗi service một mẫu; payment từng đọc 76.3% lúc rảnh, cách ngưỡng 80% 18.9 MiB).
- **Chưa có:** booking (giai đoạn 4b-2), realtime, Kubernetes (xem bảng Status).
- **Chạy thử:** xem mục "Run it". Tài liệu kiến trúc theo từng giai đoạn: [docs/architecture/](docs/architecture/README.md). Quyết định thiết kế: [docs/adr/](docs/adr/).
