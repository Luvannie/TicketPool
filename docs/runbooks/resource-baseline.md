# Resource baseline (phase 1)

Measured 2026-12-18 (re-measured after the compose hardening commit) with `docker stats --no-stream`, about 30 s after the gateway started and idle, on a 16 GB dev machine (Docker Desktop). These are dev-machine numbers, not representative of production.

| Container | Memory used / limit | CPU |
|---|---|---|
| gateway | 360.4 MiB / 512 MiB | 0.49% |
| keycloak | 441.3 MiB / 900 MiB | 0.17% |
| kafka | 324.7 MiB / 768 MiB | 80.35% |
| postgres | 29.12 MiB / 384 MiB | 0.01% |
| redis | 3.594 MiB / 128 MiB | 2.03% |
| **Total** | **1159.1 MiB** | |

Notes:
- Single sample about 2 min after recreate, right after verify-phase1.sh; the kafka CPU figure is a transient spike (healthcheck JVM and verify run), not steady state. Treat the total as roughly 1.2 to 1.4 GiB.
- The gateway uses 70% of its 512 MiB limit while idle (JVM `-Xmx256m`, `-XX:MaxDirectMemorySize=64m`, plus non-heap).
- Compare against the memory budget in spec section 10.

Reproduce: `docker compose --env-file .env -f deploy/compose/compose.yaml --profile core up -d --build`, wait 60 s, `bash scripts/verify-phase1.sh`, `docker stats --no-stream`.

## event-catalog memory (phase 2)

Measured 2026-12-18 on one dev machine (16 GB, Docker Desktop), one sample per row. Method: drop and recreate the catalog DB, recreate event-catalog, wait 35 s, `docker stats --no-stream`, then 150 iterations of `GET /api/events` plus `GET /api/events/{id}/layout` through the gateway with alice's token (300 requests, all 200), stats again after the load. Script: a one-off bash loop, not kept in the repo.

| event-catalog | after start (35 s) | after 300 requests | limit | peak / limit |
|---|---|---|---|---|
| before: `-Xmx256m` | 471.3 MiB | 493.9 MiB | 512 MiB | 96.5% (measured) |
| after: `-Xmx128m` | 350.9 MiB | 374.5 MiB | 512 MiB | 73.1% (measured) |

Gateway in the same runs: 308.9 MiB to 312.4 MiB (before), 312.4 MiB to 315.7 MiB (after), about 62% of 512 MiB. No change needed (measured).

Findings:
- cgroup `memory.stat` of the 256m run (measured): anon 267 MiB, shmem 224 MiB, file_mapped 204 MiB. ZGC backs its heap with shmem, so the whole committed heap counts against the container limit.
- Lowering the heap cap is therefore the cheapest lever (inferred from the two runs; NMT was not run). Cap changed to `-Xmx128m`; the limit stays 512m. The catalog dataset is tiny, 300 requests did not hit OutOfMemoryError (measured), but it is a single sample at this data size: re-measure when data grows.
- Single sample, dev machine; not a production figure.

## Full core stack after phase 2 (measured)

Single sample, 2026-12-18, same dev machine (16 GB, Docker Desktop), taken right after verify-phase1, verify-phase2 and the Playwright e2e run (3 tests), so the figures include post-activity memory, not a clean idle.

| Container | Memory used / limit | Mem % |
|---|---|---|
| gateway | 379.8 MiB / 512 MiB | 74.2% |
| event-catalog | 358.9 MiB / 512 MiB | 70.1% |
| keycloak | 593.6 MiB / 900 MiB | 66.0% |
| kafka | 346.4 MiB / 768 MiB | 45.1% |
| postgres | 70.71 MiB / 384 MiB | 18.4% |
| redis | 4.453 MiB / 128 MiB | 3.5% |
| **Total** | **1753.4 MiB** | |

All containers are under 80% of their limit. The gateway reached 74% after the e2e run (it was 62% in the 300-request test), so it is the next one to watch.

## seat-inventory memory (phase 3)

Measured 2026-12-20, one sample per row, dev machine (16 GB, Docker Desktop). Config unchanged: `-Xmx128m` style cap from phase 2 applies, limit 512m. Method: `up -d --build` of the core profile, wait 60 s, `docker stats --no-stream` (after start, before any request); then verify-phase1 and verify-phase3 (which opens sale, 208 seats), then 300 `GET /api/inventory/events/{id}/seats` through the gateway with alice's token (300 of 300 returned 200), stats again. Loop: a one-off bash curl loop, not kept in the repo.

| Container | after start (60 s) | after verify + 300 snapshot reads | limit | peak / limit |
|---|---|---|---|---|
| seat-inventory | 315.4 MiB | 368.2 MiB | 512 MiB | 71.9% (measured) |
| gateway | 358.3 MiB | 390.4 MiB | 512 MiB | 76.3% (measured) |
| event-catalog | 356.5 MiB | 363.2 MiB | 512 MiB | 71.0% (measured) |

- seat-inventory is under the 80% target, so heap and limit are unchanged (measured, one sample). The second sample includes the verify scripts' requests, not only the 300 reads.
- The gateway is at 76%, the closest to 80% (measured); it is the one to watch in phase 4.
- After the full e2e run (6 tests, both DBs reset, services restarted before it): seat-inventory 339 MiB (66.2%), gateway 390.7 MiB (76.3%), event-catalog 362.1 MiB (70.7%), keycloak 561.7 MiB (62.4%), kafka 367.1 MiB (47.8%), postgres 120.2 MiB (31.3%), redis 10.1 MiB (7.9%). Sum of these seven: 2151.0 MiB (computed).
- Single sample, dev machine; not a production figure.

### Concurrency test timing (not a throughput measurement)

`HoldConcurrencyTest`, 5 tests, 9.154 s total in one `mvn -B test` run (Testcontainers Postgres, includes container start-up and test setup). It says nothing about throughput; k6 is phase 6.

## seat-inventory with Kafka (phase 4a)

Measured 2026-12-21, one sample per row, same dev machine (16 GB, Docker Desktop). Config unchanged: `-Xmx128m`, `-XX:MaxDirectMemorySize=64m`, limit 512m, Kafka client active (consumer, producer, admin, outbox relay, sweeper). Method: `docker compose restart seat-inventory`, wait 75 s, `docker stats --no-stream` (after start); then verify-phase1, verify-phase3, verify-phase4a, 300 `GET /api/inventory/events/{id}/seats` through the gateway with alice's token (300 of 300 returned 200), 200 `ReleaseSeats` commands for non-existent holds sent through the commands topic, wait 20 s (outbox `sent = total = 224`), `docker stats --no-stream` again.

| Container | after start (75 s) | after verify + load | limit | peak / limit |
|---|---|---|---|---|
| seat-inventory | 361.8 MiB | 401.1 MiB | 512 MiB | 78.3% (measured) |
| gateway | 368.1 MiB | 309.0 MiB | 512 MiB | 71.9% (measured) |
| event-catalog | 371.2 MiB | 343.4 MiB | 512 MiB | 72.5% (measured) |
| kafka | 384.8 MiB | 388.0 MiB | 768 MiB | 50.5% (measured) |
| keycloak | 576.5 MiB | 576.8 MiB | 900 MiB | 64.1% (measured) |
| postgres | 107.6 MiB | 109.2 MiB | 384 MiB | 28.4% (measured) |
| redis | 12.0 MiB | 11.8 MiB | 128 MiB | 9.4% (measured) |

- seat-inventory: 401.1 MiB is under the 409.6 MiB target (80% of 512 MiB), by 8.5 MiB. The Kafka client added about 33 MiB to the phase 3 peak (368.2 MiB). The rule is met, so no lever was pulled (heap, `MaxDirectMemorySize`, `fetch.max.bytes`, `-Xss`, `relay.batch-size` unchanged). The margin is thin and this is a single sample: treat 80% as at risk, re-measure when message volume grows.
- Sum of the seven after-load figures: 2139.3 MiB (computed). Phase 3 e2e-time sum was 2151.0 MiB.
- Gateway and event-catalog readings moved by tens of MiB between samples (ZGC releases memory), so the comparison across rows is noise-level; only the seat-inventory row is the subject of this measurement.
- Taken before `spring.kafka.admin.fail-fast: true` and `restart: on-failure` were added; neither is expected to change memory, not re-measured. After the final recreate and one more verify-phase4a run seat-inventory read 366.4 MiB (71.6%).
- Single sample, dev machine; not a production figure.

## payment (phase 4b-1)

Measured 2026-12-26, one sample per row, same dev machine (16 GB, Docker Desktop; the Docker VM sees 7.36 GiB). Config: `-Xmx128m`, `-XX:MaxDirectMemorySize=64m`, limit 512m, Kafka client active (consumer, producer, admin, outbox relay, completer). Method: `docker compose restart payment`, wait 75 s, `docker stats --no-stream` (after start); then `scripts/verify-phase4b1.sh`, 200 `RefundPayment` commands for new bookings sent through the commands topic, wait 20 s (outbox sent/total = 257/257), `docker stats --no-stream` again. Each sample is one `docker stats` call, so usage and percent come from the same reading.

| Container | after start (75 s) | after verify + load | limit | peak / limit |
|---|---|---|---|---|
| payment | 349.2 MiB | 361.5 MiB | 512 MiB | 70.6% (measured) |

- The 80% rule (409.6 MiB of 512 MiB) is judged on the peak column, the larger of the two method samples, as in the phase 4a table. The peak of the two samples is 361.5 MiB, 48.1 MiB under the limit. The highest value seen on this container in the same session, outside the method, was 390.7 MiB (76.3%), 18.9 MiB under the limit (see the last bullet). The rule is met on every reading, so no lever was pulled (heap, `MaxDirectMemorySize`, `fetch.max.bytes`, `-Xss`, `relay.batch-size` unchanged).
- Taken with the full core stack up (8 containers) and the other project's containers (`ziptrip-*`, about 730 MiB in total before the stack started) running on the same Docker VM.
- Outside the method (not a table row), payment idle: 390.7 MiB (76.3%) on four `docker stats` calls within about one minute, starting about 6 minutes after the load sample and after verify-phase1, 3 and 4a had run against the other services; then 370.7 MiB (72.4%) about 3 minutes later. The same container moved by 29 MiB with no payment traffic. The cause was not investigated (guess: ZGC heap sizing or page cache). Every reading is under 409.6 MiB, but a single sample can sit tens of MiB from another, so treat the table row as one draw, not as a bound.
- Single sample, dev machine; not a production figure.
