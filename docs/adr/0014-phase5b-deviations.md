# ADR 0014 – Phase 5b: deviations, measurements, limits

Status: in progress. Design: ADR 0012 section 4 (D17 to D22). Plan: docs/superpowers/plans/2026-12-30-phase5b-notification.md.

## Deviations from ADR 0012 and the spec

V1 to V7 of the plan, each with what the implementation finally did.

## Measured numbers

Baseline of Task 0, then test counts, memory and timings per task.

### Baseline (Task 0, measured 2026-12-30, branch feat/phase5b-notification at 42ac76d, core profile up)

Working tree clean (the plan is already committed in b73069d).

`docker ps --filter name=ticketpool-`: payment, realtime (healthy), booking, gateway, seat-inventory, event-catalog, kafka (healthy), keycloak, postgres (healthy), redis (healthy); all up about an hour. No notification container yet.

`docker stats --no-stream` (one sample, MemUsage / limit):

| Container | Memory | Limit |
|---|---|---|
| payment | 348.1 MiB | 512 MiB |
| realtime | 271.2 MiB | 512 MiB |
| booking | 354.8 MiB | 512 MiB |
| gateway | 258 MiB | 512 MiB |
| seat-inventory | 359.1 MiB | 512 MiB |
| event-catalog | 323.4 MiB | 512 MiB |
| kafka | 523.2 MiB | 768 MiB |
| keycloak | 536.3 MiB | 900 MiB |
| postgres | 130.3 MiB | 384 MiB |
| redis | 10.4 MiB | 128 MiB |

Database `notify` exists in the running Postgres. `grep -c "COPY .*pom.xml" services/*/Dockerfile`: 8 in each of booking, event-catalog, gateway, payment, realtime, seat-inventory.

## Tasks

One heading per task: what was red and why, the teeth and their real result, what differed from the plan.

## Known limits

- A crash between send and mark sends one mail twice (at-least-once). The inbox does not cover it.

## Review rounds

## Not verified
