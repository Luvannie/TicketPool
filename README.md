# TicketPool

[![gateway](https://github.com/Luvannie/TicketPool/actions/workflows/gateway.yml/badge.svg)](https://github.com/Luvannie/TicketPool/actions/workflows/gateway.yml)
[![event-catalog](https://github.com/Luvannie/TicketPool/actions/workflows/event-catalog.yml/badge.svg)](https://github.com/Luvannie/TicketPool/actions/workflows/event-catalog.yml)
[![seat-inventory](https://github.com/Luvannie/TicketPool/actions/workflows/seat-inventory.yml/badge.svg)](https://github.com/Luvannie/TicketPool/actions/workflows/seat-inventory.yml)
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
| 4b | payment and booking: saga with compensation, headless | next |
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
- Real Postgres and Kafka via Testcontainers: 22 tests in libs/messaging, 96 in seat-inventory (gateway 4, event-catalog 36).
- Teeth, measured: removing the advisory lock fails 2 relay tests; replacing the savepoint (`NESTED`) with `REQUIRED` fails 6 handler and 3 Kafka tests; removing the sweeper's row lock fails the confirm-vs-sweeper race test (26 violations in 60 rounds).
- Retry blocks in place (3 attempts, 1 s apart), then `seat-inventory.commands.DLT`. No JWT travels over Kafka.
- Deviations from the plan and measured numbers: [ADR 0007](docs/adr/0007-phase4a-deviations.md).

## Run it

Needs Docker, JDK 25, Node 24. Create `.env` from `.env.example` first.

```bash
docker compose --env-file .env -f deploy/compose/compose.yaml --profile core up -d --build
bash scripts/verify-phase1.sh   # gateway rejects anonymous, accepts a Keycloak token
bash scripts/verify-phase3.sh   # open sale as organizer, read the seat snapshot
bash scripts/verify-phase4a.sh  # hold, conflict, release and expiry through real Kafka (about 160 s)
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

No payment or booking flow yet (phase 4b). Only seat-inventory uses Kafka; Redis is unused. Deferred on purpose and written down: Redis cache, hold ownership checks (they belong to booking's REST API), `aud`/`azp` validation, outbox and inbox cleanup. The snapshot version moves when a hold lapses only from the moment the sweeper runs (up to 5 s late). Other honest limits: the relay's `ORDER BY id` and the sweeper's `SKIP LOCKED` are not proven by any test; one outbox row that can never be sent blocks all outgoing messages of that service (no DLQ for the outbox); relay throughput is unmeasured; seat-inventory sits at 78.3% of its memory limit, 8.5 MiB under the 80% target (one sample). See ADR 0006, ADR 0007 and ADR 0005.

---

## Tiếng Việt

TicketPool là hệ thống bán vé microservice dùng để luyện các phần khó: **chống bán trùng ghế** khi tải đồng thời, và tách service độc lập sau một cổng kiểm token.

- **Hiện có:** gateway kiểm JWT, Keycloak, event-catalog, seat-inventory (nhận lệnh qua Kafka với outbox và inbox, có sweeper nhả hold hết hạn), giao diện React xem sơ đồ ghế và trạng thái ghế theo thời gian gần thực (polling 5 giây).
- **Chống bán trùng:** giữ ghế bằng một câu `UPDATE` có điều kiện, so số dòng với số ghế yêu cầu, thiếu thì rollback toàn bộ. Có test đồng thời trên PostgreSQL thật; thay bằng "đọc rồi ghi" thì test đỏ.
- **Giới hạn thật:** bỏ `ORDER BY` khóa ghế, `ORDER BY id` của relay hay `SKIP LOCKED` của sweeper đều không làm test nào đỏ, nên chúng là lớp phòng thủ, chưa được chứng minh. seat-inventory dùng 78.3% giới hạn bộ nhớ (một mẫu).
- **Chưa có:** booking, payment (giai đoạn 4b), realtime, Kubernetes (xem bảng Status).
- **Chạy thử:** xem mục "Run it". Tài liệu kiến trúc theo từng giai đoạn: [docs/architecture/](docs/architecture/README.md). Quyết định thiết kế: [docs/adr/](docs/adr/).
