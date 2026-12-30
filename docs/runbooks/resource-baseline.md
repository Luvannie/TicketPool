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

## booking (phase 4b-2)

Measured 2026-12-27, one sample per row, same dev machine (16 GB, Docker Desktop; the other project's `ziptrip-*` containers run on the same Docker VM and are not in the table). Config: `-Xmx128m`, `-XX:MaxDirectMemorySize=64m`, limit 512m, Kafka client active (consumer, producer, admin, outbox relay, deadline job). Each sample is one `docker stats --no-stream` call over all nine `ticketpool-*` containers, so usage and percent come from the same reading.

Method (differs from phase 4b-1 in the first sample, see the second bullet): sample 1 on the running container; then `bash scripts/verify-phase4b.sh` (five cases, sells one seat) and `LOAD_BOOKINGS=100 bash scripts/verify-phase4b.sh` (the same five cases plus 100 sequential `test_declined` bookings through the gateway, each on a different seat: held, then released, no seat sold); wait 20 s after the script returned; sample 2.

| Container | before load (19.5 min after start) | after 2 runs + 100 declined bookings + 20 s | limit | peak / limit |
|---|---|---|---|---|
| booking | 368.4 MiB (71.96%) | 377.2 MiB (73.68%) | 512 MiB | 73.68% (measured) |
| gateway | 321.6 MiB (62.81%) | 309.6 MiB (60.48%) | 512 MiB | 62.81% (measured) |
| seat-inventory | 362.6 MiB (70.83%) | 363.7 MiB (71.04%) | 512 MiB | 71.04% (measured) |
| event-catalog | 314.4 MiB (61.40%) | 314.5 MiB (61.42%) | 512 MiB | 61.42% (measured) |
| payment | 340.7 MiB (66.54%) | 348.3 MiB (68.03%) | 512 MiB | 68.03% (measured) |
| kafka | 425.4 MiB (55.39%) | 426.5 MiB (55.53%) | 768 MiB | 55.53% (measured) |
| keycloak | 426.9 MiB (47.43%) | 451.5 MiB (50.17%) | 900 MiB | 50.17% (measured) |
| postgres | 129.8 MiB (33.80%) | 133 MiB (34.63%) | 384 MiB | 34.63% (measured) |
| redis | 9.016 MiB (7.04%) | 9.031 MiB (7.06%) | 128 MiB | 7.06% (measured) |
| **Total (computed)** | **2698.8 MiB** | **2733.3 MiB** | | |

- booking: the 80% rule (409.6 MiB of 512 MiB) is judged on the larger of the two method samples, 377.2 MiB (73.68%), 32.4 MiB under that 409.6 MiB line. The rule is met, so no lever was pulled (`-Xmx`, `MaxDirectMemorySize`, `fetch.max.bytes`, `-Xss` unchanged) and the container was not recreated.
- Sample 1 is **not** a 75 s sample: the container started at 02:24:15Z and sample 1 was taken at 02:43:44Z. Recreating booking only to take a 75 s sample was not authorised. The two earlier readings of the same container (phase 4b-2 Task 8, `docker stats`, 130 s and 6.4 min after start, before any booking existed) were 399.8 MiB (78.08%) and 405.1 MiB (79.11%): 9.8 and 4.5 MiB under 409.6 MiB. Those are the highest booking readings recorded, and 405.1 MiB was read with no booking traffic. The same container read 368.4 MiB 13 minutes later (guess: ZGC heap sizing, as with payment in 4b-1). So the row is one draw, not a bound: booking sits within 5 MiB of the rule on a bad draw.
- Five more readings after the load, outside the method (02:48:40Z to 02:50:52Z, 30 s apart): 377.2, 377.2, 377.2, 375.2, 375.2 MiB for booking.
- This container consumed 8970 old replies from `payment.replies` and `seat-inventory.replies` at its first start (ADR 0010 Task 8) and was not restarted, so the numbers are not "fresh start plus 100 bookings".
- During the load (log of `ticketpool-booking-1`, 9526 lines since start): 0 ERROR, 1 WARN (the jOOQ version-mismatch line also printed at start), 0 `OutOfMemory`, longest line 458 characters. `RestartCount` 0 and `OOMKilled` false for booking and gateway after the load. The booking outbox was fully sent: sent/total 434/434 at the end of the load, 454/454 after the three mutated-copy runs of the ADR 0010 Task 9 teeth (all rows of the database, not only this run's).
- Sum of the nine containers: 2733.3 MiB after the load (2.67 GiB). ADR 0008 section 2 estimated about 2753 MiB for the core (2013 MiB for seven containers plus about 740 MiB for payment and booking, **inferred**); the measured sum is 20 MiB below that, one sample.
- Single sample per row, dev machine; not a production figure.

Reproduce: `docker compose --env-file .env -f deploy/compose/compose.yaml --profile core up -d --no-deps --build booking`, wait 75 s, `docker stats --no-stream`, `bash scripts/verify-phase4b.sh`, `LOAD_BOOKINGS=100 bash scripts/verify-phase4b.sh`, wait 20 s, `docker stats --no-stream`, `docker inspect -f '{{.RestartCount}} {{.State.OOMKilled}}' ticketpool-booking-1`. If booking passes 80%, change one value of its `JAVA_OPTS` in `deploy/compose/compose.yaml` per attempt (`-Xmx128m` to `112m`, then `MaxDirectMemorySize` 64m to 48m) and repeat the whole method.

## realtime and gateway under 1000 streams (phase 5a)

Measured 2026-12-27, one `docker stats --no-stream` call per sample (one call over all containers, so usage and percent come from one reading), same dev machine (16 GB, Docker Desktop; the other project's `ziptrip-*` containers run on the same Docker VM and are not in the tables). **Method (the same scratch script for every attempt, kept outside the repo):** `docker compose --env-file .env -f deploy/compose/compose.yaml [-f override] --profile core up -d --no-deps --force-recreate realtime gateway` (no image build); wait 75 s; sample at 0 streams; `node scripts/sse-connections.mjs 100 60` (100 streams of alice through the gateway, hold 60 s) with a sample 30 s into the hold and one 10 s after it ended; wait until the server had dropped them; `node scripts/sse-connections.mjs 1000 60` (ramp 50 streams per 100 ms, hold 60 s) with samples 30 s into the hold and 10 s after the end. A stream counts as connected only after a 200 and its `ready` frame. The per-user cap (10) would stop one user from opening 1000 streams, so every attempt used a temporary Compose override file outside the repo that raises `REALTIME_MAXSTREAMSPERUSER` to 1000 (attempts a1 to a3 also raised `REALTIME_MAXSTREAMS` to 1000; 100 of 100 and 1000 of 1000 connected is the proof that the names bind). The rule is the same as in every table above: **at most 80% of 512 MiB = 409.6 MiB in every sample**, for both containers.

**Brief error found first:** the controller note asks for an explicit `-Xmx256m` on the gateway as the first lever; `deploy/compose/compose.yaml` already carried `-Xmx256m -XX:MaxDirectMemorySize=64m` for the gateway at the start of this task (read; the gateway container showed it in Task 6), and the 389.6 MiB baseline of the note was taken with it. a1 below is therefore the measurement of that lever.

**Attempts.** One lever per container per attempt; both containers can fail in the same attempt, so each attempt may change one setting of each (the two JVMs share nothing but the load). `RestartCount` was 0 and `OOMKilled` false for both containers after every attempt; `OutOfMemoryError` lines in the logs: 6 in the realtime log of a1, 0 in every other log (`docker logs`, `grep -c`). Longest line of both container logs after every attempt: realtime 255, gateway 265 characters (limit 100000).

| Attempt | Change for realtime | Change for gateway | What the lever was | Connected of 1000 requested | Verdict |
|---|---|---|---|---|---|
| a1 | HEAD: `-Xmx128m`, cap 1000 (raised for the test) | HEAD: `-Xmx256m` | none: baseline of the committed Task 6 configuration | 686 (314 never answered) | FAIL: realtime out of Java heap at about 690 streams (686 of 1000 connected, 314 never answered, 6 `OutOfMemoryError` lines); gateway 447.8 at 1000 streams |
| a2 | `-Xmx128m` to `-Xmx192m` | unchanged | realtime heap | 1000 | FAIL: realtime 419.5 and 423.5 (over 409.6); gateway over the line from 100 streams on (413.1) |
| a3 | `-XX:SoftMaxHeapSize=160m` added (`-Xmx192m`) | `-XX:SoftMaxHeapSize=128m` added | ZGC soft max heap on both | 1000 | FAIL: realtime unchanged (419.7, 424.0); gateway 433.7 and 436.3 |
| a4 | soft max removed again (no effect in a2 vs a3), `REALTIME_MAXSTREAMS=600` | unchanged (soft max 128m) | realtime cap | 600 + 400 answered 503 STREAM_CAPACITY | FAIL: realtime 417.4 and 419.8 although only 600 streams were admitted; gateway 440.0 and 435.8 |
| a5 | `REALTIME_MAXSTREAMS` back to the default 1000, `-Xmx192m` (a2 flags), plus `-Xlog:gc,gc+heap` on both (diagnostic, see below) | `-Xmx256m` + soft max 128m + `-Xlog:gc,gc+heap` | diagnostic run of the candidate | 1000 | FAIL by 3.0 MiB: realtime 412.6 in the last sample (408.5 in the one before); gateway passes (393.7, 387.2) |
| a6 | `-Xmx176m`, `REALTIME_MAXSTREAMS=800` (override file outside the repo) | `-Xmx176m` + soft max 128m (override file) | experiment: lower heap on both, capacity sized for it | 800 + 200 answered 503 STREAM_CAPACITY | PASS (experiment): realtime max 399.6, gateway max 400.3 |
| a7 | `-Xmx176m`, `REALTIME_MAXSTREAMS=800` (committed `compose.yaml`, per-user cap raised by the override only) | `-Xmx176m` + soft max 128m (committed) | the committed configuration, no `-Xlog` | 800 + 200 answered 503 STREAM_CAPACITY | PASS: realtime max 393.9, gateway max 401.5 |

**realtime, MiB (percent of 512 MiB)**

| Attempt | 0 streams (75 s after recreate) | 100 streams, 30 s into the hold | 1000 requested, 30 s into the hold | 1000 requested, 10 s after the end |
|---|---|---|---|---|
| a1 | 310.7 (60.7%) | 322.4 (63.0%) | 368.6 (72.0%) | 376.6 (73.6%) |
| a2 | 333.4 (65.1%) | 344.7 (67.3%) | 419.5 (81.9%) | 423.5 (82.7%) |
| a3 | 345.6 (67.5%) | 354.4 (69.2%) | 419.7 (82.0%) | 424.0 (82.8%) |
| a4 | 340.7 (66.5%) | 350.2 (68.4%) | 417.4 (81.5%) | 419.8 (82.0%) |
| a5 | 335.7 (65.6%) | 345.8 (67.5%) | 408.5 (79.8%) | 412.6 (80.6%) |
| a6 | 351.6 (68.7%) | 367.0 (71.7%) | 396.4 (77.4%) | 399.6 (78.0%) |
| a7 | 335.3 (65.5%) | 346.5 (67.7%) | 390.7 (76.3%) | 393.9 (76.9%) |

**gateway, MiB (percent of 512 MiB)**

| Attempt | 0 streams (75 s after recreate) | 100 streams, 30 s into the hold | 1000 requested, 30 s into the hold | 1000 requested, 10 s after the end |
|---|---|---|---|---|
| a1 | 357.1 (69.7%) | 403.2 (78.8%) | 447.8 (87.5%) | 446.9 (87.3%) |
| a2 | 367.1 (71.7%) | 413.1 (80.7%) | 439.8 (85.9%) | 454.0 (88.7%) |
| a3 | 293.8 (57.4%) | 331.3 (64.7%) | 433.7 (84.7%) | 436.3 (85.2%) |
| a4 | 301.7 (58.9%) | 348.9 (68.1%) | 440.0 (85.9%) | 435.8 (85.1%) |
| a5 | 282.7 (55.2%) | 332.4 (64.9%) | 393.7 (76.9%) | 387.2 (75.6%) |
| a6 | 299.4 (58.5%) | 337.2 (65.9%) | 400.3 (78.2%) | 394.7 (77.1%) |
| a7 | 289.5 (56.5%) | 355.0 (69.3%) | 388.0 (75.8%) | 401.5 (78.4%) |

**Per-stream cost, as the brief defines it: (memory at the 1000 sample minus memory at 0 streams) / 1000.** This is a difference of two single samples and the memory does not grow linearly with the streams (see the next list), so it is a size of order, not a constant. a1 had 686 streams, a4 600, a6 and a7 800 admitted when the sample was taken.

| Attempt | realtime (1000 sample minus 0 sample) / 1000 | gateway (same) |
|---|---|---|
| a1 | 57.9 MiB / 1000 = 59 KiB | 90.7 MiB / 1000 = 93 KiB |
| a2 | 86.1 MiB / 1000 = 88 KiB | 72.7 MiB / 1000 = 74 KiB |
| a3 | 74.1 MiB / 1000 = 76 KiB | 139.9 MiB / 1000 = 143 KiB |
| a4 | 76.7 MiB / 1000 = 79 KiB | 138.3 MiB / 1000 = 142 KiB |
| a5 | 72.8 MiB / 1000 = 75 KiB | 111.0 MiB / 1000 = 114 KiB |
| a6 | 44.8 MiB / 1000 = 46 KiB | 100.9 MiB / 1000 = 103 KiB |
| a7 | 55.4 MiB / 1000 = 57 KiB | 98.5 MiB / 1000 = 101 KiB |

What the numbers say (each one labelled):
- **The committed Task 6 configuration cannot hold its own default cap (measured).** With `-Xmx128m` the realtime JVM ran out of Java heap at about 690 open streams (a1: 686 connected, 314 requests never answered, 6 `OutOfMemoryError: Java heap space` lines in the realtime log, counted in `gate-a1.log`; the threads they came from, the Tomcat acceptor, the fact consumer and the logger, are from my reading of that container log during the run, and the log was not kept (read, not re-checkable); an uncaught error ends a thread, so the acceptor most likely stopped (inferred); the process was not restarted). The container still read 368.6 to 376.6 MiB, under the line: the memory rule alone would not have seen this failure. The default cap of 1000 streams was therefore not safe at 128 MiB of heap.
- **The two heaps are close to their live data at 1000 streams (measured in one GC log, a5, `-Xlog:gc,gc+heap`).** realtime: heap capacity 152 MiB at 0 and 100 streams and 192 MiB (= `-Xmx`) at 1000, used after a collection 22 to 48 MiB shortly after start and mostly 164 to 168 MiB during the 1000-stream hold (minimum 144, and the heap filled to 192 MiB between collections). That is about (166 - 48) MiB / 1000 = 118 KiB of live heap per stream (inferred from two points of one log; Tomcat connection buffers, the request and security objects and the virtual thread per stream are the candidates, no profiler was run). gateway: heap capacity 120 MiB at 0 and 100 streams and 168 MiB at 1000, used after a collection 110 to 140 MiB at 1000 streams.
- **The soft max heap lowers the idle and low-load figures of the gateway but does not bound it at 1000 streams (measured).** Gateway at 0 / 100 streams: 357.1 / 403.2 (a1) and 367.1 / 413.1 (a2) without it, 293.8 / 331.3 (a3), 301.7 / 348.9 (a4), 282.7 / 332.4 (a5) with `-XX:SoftMaxHeapSize=128m`. At 1000 streams the same flags gave 433.7 (a3) and 393.7 (a5): the heap grows past a soft limit when the connection burst allocates faster than ZGC collects, and ZGC gives memory back only after its uncommit delay (default 300 s) (both inferred from the a5 GC log and the JDK defaults, not isolated by a test). On realtime the soft max had no measured effect (a2 against a3: 419.5 and 419.7 at 1000 streams).
- **Identical flags move by tens of MiB from one run to the next (measured).** The gateway with `-Xmx256m` plus soft max 128m read 433.7 (a3) and 393.7 (a5) at the 1000 sample, 40 MiB apart; with `-Xmx176m` plus the same soft max it read 400.3 (a6) and 388.0 (a7) at that sample, and 337.2 and 355.0 at 100 streams. The passing margins of a6 and a7 (realtime 10.0 and 15.7 MiB, gateway 9.3 and 8.1 MiB under 409.6, taken on the larger of the samples of each run) are of the size of that noise, so a pass is a pass of the rule on that run, not a bound. This matches what the table of phase 4b-1 found for payment (29 MiB apart with no traffic).
- **The cap alone does not lower the realtime figure (measured).** At cap 600 (a4) realtime read 417.4 and 419.8 MiB, as with 1000 admitted streams at the same `-Xmx192m` (a2: 419.5 and 423.5): the heap expands to its limit during the connection burst, so the figure follows `-Xmx`, not the stream count. What made realtime pass was lowering the heap to 176 MiB **and** the cap to 800 together, so that the live data (about 48 + 800 x 0.118 = 142 MiB, inferred) still fits with room to spare.
- **The 10 s after the end sample still has every stream open on the server (measured).** A client that disappears holds its slot until the server's second heartbeat write fails: in a4 all 100 streams of the 100-stream run were closed within 26 ms of each other, 29.9 s after the clients left (`stream closed` lines, `reason=CLIENT`, seconds 89 and 90). The "server open=" figure printed beside each sample in the scratch log is the `open=` value of the last log line, which is wrong while many threads log at once (it read 95 and 92 during a 100-stream hold and 32 and 1 after the drain wait), so it is not used here; the numbers of connected streams come from the client script (`summary` line) and from the `stream opened` / `stream closed` counts.

**The configuration committed with this task (a7):** realtime `-Xmx176m` and `REALTIME_MAXSTREAMS=800` (the Spring default stays 1000, the per-user cap stays 10), gateway `-Xmx176m -XX:SoftMaxHeapSize=128m`, `mem_limit` 512m unchanged, `MaxDirectMemorySize=64m` unchanged. One instance of realtime therefore admits at most 800 streams (the 801st gets 503 `STREAM_CAPACITY` and the web falls back to polling); a second instance would double that, by design. After a recreate from `compose.yaml` alone (no override), 75 s after start, with no stream: realtime 359.2 MiB (70.16%), gateway 292.5 MiB (57.13%); `docker inspect` shows exactly those flags and `REALTIME_MAXSTREAMS=800`, and no `REALTIME_MAXSTREAMSPERUSER`, so the cap is back to 10 (`scripts/verify-phase5a.sh` then showed 10 streams of one user accepted and the 11th refused with 503 `STREAM_CAPACITY`).

**Not verified.** Anything above 800 streams on the committed configuration; more than two samples of it (a6 and a7 ran the same JVM flags and the same realtime cap, a6 through the override file and with GC logging on both); streams that carry traffic (the held streams only received heartbeats: no seat changed during the holds); CPU under load beyond the `cpu=` column of the scratch log (0.3 to 0.9% in every sample); Kafka, Keycloak and the other containers while the streams were open (the sum over the ten ticketpool containers read 3001.6 to 3092.1 MiB at 0 streams and 3167.6 to 3251.0 MiB at the 1000 sample over the seven attempts; the other containers move by tens of MiB on their own); a production-like JVM or machine; the Windows working set, which says nothing about Linux hosts (the same caveat as every table in this file).

**Reproduce:** `docker compose --env-file .env -f deploy/compose/compose.yaml -f <override with REALTIME_MAXSTREAMSPERUSER: "1000"> --profile core up -d --no-deps --force-recreate realtime gateway`, wait 75 s, `docker stats --no-stream`, `SSE_USER=alice SSE_PASSWORD=... node scripts/sse-connections.mjs 100 60` and `... 1000 60` with a sample 30 s after the line `holding`, and `docker inspect -f '{{.RestartCount}} {{.State.OOMKilled}}'` for both containers; then recreate from `compose.yaml` alone. If a container passes 80%, change one value of its `JAVA_OPTS` or the realtime cap per attempt and repeat the whole method; `mem_limit` is not changed without a decision (ADR 0012 D27).

## notification (phase 5b)

All samples are single `docker stats --no-stream` calls on the same dev machine (Docker Desktop), measured 2026-12-30 and 2026-12-31. Config: `-Xmx128m`, `-XX:MaxDirectMemorySize=64m`, limit 512m; the 80% rule is 409.6 MiB.

| Moment | notification (MiB) | gateway (MiB) | booking (MiB) |
|---|---|---|---|
| before the first start (gateway up for 4 h, old image), 3 samples | - | 264.9, 264.9, 264.9 | 353.2, 353.3, 353.3 |
| 94 to 119 s after the first start, no mail, 3 samples | 351.9, 354.8, 355.4 | 295.9, 295.9, 295.9 | 355.3, 355.3, 355.3 |
| mailpit on, new container after 75 s, before the mail | 354.3 | 295.9 | - |
| after one booking and one mail, 3 samples | 364.0, 364.0, 364.3 | 310.2, 310.2, 310.2 | - |
| back on the logging sender, seconds after the recreate | 355.1 | 310.1 | 356.1 |
| about 20 s after the Playwright suite of Task 13, 3 samples | 362.5, 360.5, 360.5 | 285.8, 285.8, 285.8 | 357.8, 357.8, 357.8 |
| mailpit on, after a verify run that failed at its first request | 361.1 | - | - |
| mailpit on, seconds after a complete verify run | 350.4 | - | - |
| final gate, 2 min 11 s after the last recreate | 368.1 | 291.8 | 363.0 |
| before review round 1, the same image 9 minutes after a recreate | 383.1 | - | - |
| review round 1, new image, healthy | 339.9 | - | - |
| review round 1, after a complete verify run, 3 samples and one 3 min later | 354.3, 354.5, 356.3, 375.5 | - | - |
| final gate after review round 1, 2 min 51 s after the last recreate, 1 sample | 365.1 | 296.1 | 353.1 |

- **Highest notification sample: 383.1 MiB (74.8%), 26.5 MiB under the rule (measured).** No setting was changed.
- One or two mails are no load. Memory with many mails, many rows or a slow mail server was not measured.
- Images: notification 484 920 255 bytes, gateway 479 232 048 bytes (measured, Task 12).

**mailpit** (profile `mail` only, limit 64 MiB): image 36 813 742 bytes, 7.0 MiB idle in two samples (measured by the controller while planning); own samples 7.1 and 7.2 MiB before a mail, 8.6 to 9.0 MiB after one.

**The whole core stack at the end of the final gate** (measured, one sample per container, 2026-12-30T20:01:10Z). By then the stack had served one Playwright suite and the 4b, 5a and 5b scripts, and a Trivy scan had just ended on the same Docker VM. The containers other than notification had been up for one hour (gateway) or five.

| Container | Memory / limit | Percent |
|---|---|---|
| booking | 363 MiB / 512 MiB | 70.89% |
| event-catalog | 334.1 MiB / 512 MiB | 65.25% |
| gateway | 291.8 MiB / 512 MiB | 56.99% |
| kafka | 554.3 MiB / 768 MiB | 72.17% |
| keycloak | 534.2 MiB / 900 MiB | 59.35% |
| notification | 368.1 MiB / 512 MiB | 71.88% |
| payment | 342.6 MiB / 512 MiB | 66.92% |
| postgres | 137.4 MiB / 384 MiB | 35.78% |
| realtime | 294.6 MiB / 512 MiB | 57.53% |
| redis | 10.87 MiB / 128 MiB | 8.49% |
| seat-inventory | 387.2 MiB / 512 MiB | 75.62% |
| **Total (computed)** | **3618.2 MiB** | |

Every service of ours is under 80%. The closest is seat-inventory at 75.62%. Single sample, dev machine; not a production figure.

**The whole core stack at the end of the final gate after review round 1** (measured, one `docker stats --no-stream` call over all eleven containers, 2026-12-30T21:53:38Z; the final sample). Before it: the whole reactor (with Testcontainers on the same Docker VM), the web tests, one Playwright run, the three verify scripts, three live interrupt runs of notification (three recreates) and the stub test. The notification container was 2 min 51 s old; the others had been up for about 7 hours (gateway: about 3 hours).

| Container | Memory / limit | Percent |
|---|---|---|
| booking | 353.1 MiB / 512 MiB | 68.96% |
| event-catalog | 332.5 MiB / 512 MiB | 64.94% |
| gateway | 296.1 MiB / 512 MiB | 57.83% |
| kafka | 543.4 MiB / 768 MiB | 70.76% |
| keycloak | 520.5 MiB / 900 MiB | 57.83% |
| notification | 365.1 MiB / 512 MiB | 71.31% |
| payment | 331.8 MiB / 512 MiB | 64.80% |
| postgres | 138.9 MiB / 384 MiB | 36.18% |
| realtime | 294 MiB / 512 MiB | 57.41% |
| redis | 10.32 MiB / 128 MiB | 8.07% |
| seat-inventory | 377.2 MiB / 512 MiB | 73.68% |
| **Total (computed)** | **3562.9 MiB** | |

Every container is under 80%. The closest is seat-inventory at 73.68%. **Kafka: an earlier sample read 79.8% of 768 MiB (about 612.9 MiB, inferred from the percentage)**; it was reported to this round and is in no table of this file, so it is not a measurement of mine. It was 0.2 points under the rule; this sample reads 70.76%, 9 points lower on the same machine, so one sample does not say where kafka sits, and its 768 MiB limit is the one with the least room if a run goes wrong. No setting was changed. Single sample, dev machine; not a production figure.

Reproduce: `docker compose --env-file .env -f deploy/compose/compose.yaml --profile core up -d`, `bash scripts/verify-phase5b.sh`, wait two minutes, `docker stats --no-stream`.
