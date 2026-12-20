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
| 4 | booking and payment (saga, outbox, Kafka) | next |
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

## Run it

Needs Docker, JDK 25, Node 22+. Create `.env` from `.env.example` first.

```bash
docker compose --env-file .env -f deploy/compose/compose.yaml --profile core up -d --build
bash scripts/verify-phase1.sh   # gateway rejects anonymous, accepts a Keycloak token
bash scripts/verify-phase3.sh   # open sale as organizer, read the seat snapshot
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

No payment or booking flow yet (phase 4). Kafka and Redis run in Compose but no service uses them yet. Deferred on purpose and written down: expiry sweeper and events, Redis cache, hold ownership checks, `aud`/`azp` validation. See "Known, deferred" in ADR 0005.

---

## Tiếng Việt

TicketPool là hệ thống bán vé microservice dùng để luyện các phần khó: **chống bán trùng ghế** khi tải đồng thời, và tách service độc lập sau một cổng kiểm token.

- **Hiện có:** gateway kiểm JWT, Keycloak, event-catalog, seat-inventory, giao diện React xem sơ đồ ghế và trạng thái ghế theo thời gian gần thực (polling 5 giây).
- **Chống bán trùng:** giữ ghế bằng một câu `UPDATE` có điều kiện, so số dòng với số ghế yêu cầu, thiếu thì rollback toàn bộ. Có test đồng thời trên PostgreSQL thật; thay bằng "đọc rồi ghi" thì test đỏ.
- **Giới hạn thật:** bỏ `ORDER BY` khóa ghế không làm test nào đỏ, nên thứ tự khóa chỉ là lớp phòng thủ, chưa được chứng minh.
- **Chưa có:** booking, payment, realtime, Kubernetes (xem bảng Status).
- **Chạy thử:** xem mục "Run it". Tài liệu kiến trúc theo từng giai đoạn: [docs/architecture/](docs/architecture/README.md). Quyết định thiết kế: [docs/adr/](docs/adr/).
