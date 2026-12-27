# ADR 0013 – Phase 5a deviations and measured results

Status: in progress, started 2026-12-27 on branch `feat/phase5a-realtime` from HEAD `fd3c9d8`. One section per task of `docs/superpowers/plans/2026-12-27-phase5a-realtime.md`. Each section records what the implementer saw in this tree, where it differs from the plan, and why. Companion of ADR 0012 (design).

**Labels.** **measured** = run in this working tree and read in a command output; **read** = read in the tree, not run; **inferred** = follows from the above; **guess** = unverified; **plan (not re-run)** = copied from the plan, whose author measured it in a scratch project.

## Task 0

Baselines taken 2026-12-27 on branch `feat/phase5a-realtime`, HEAD `fd3c9d867e52e67fe1619f82a2aea13fb5819919`, `git status --short` empty before and after (measured).

### Ports and containers (measured, `docker ps`)

- Nine ticketpool containers up: booking (host 18084), gateway (8080), seat-inventory (8082), event-catalog (8081), payment (18083), kafka (9092), keycloak (8180), postgres (5432), redis (6379). Eleven `ziptrip-*` containers are up; three of them hold 8085 (activity), 8086 (expense) and 8087 (notification), which are the in-container ports of realtime, notification and waiting-room: only the host mapping needs the override (D14).
- Host ports 18085, 18086, 18087: no container maps them and `netstat -ano` lists no listener on them (measured). F14 holds.

### Memory baseline (measured, one `docker stats --no-stream` sample, the Task 12 "before")

| Container | Memory | Of limit |
|---|---|---|
| booking | 368.1 MiB | 71.90 % of 512 MiB |
| gateway | 279.8 MiB | 54.66 % of 512 MiB |
| seat-inventory | 378.7 MiB | 73.96 % of 512 MiB |
| event-catalog | 306.2 MiB | 59.81 % of 512 MiB |
| payment | 310.9 MiB | 60.71 % of 512 MiB |
| kafka | 404.8 MiB | 52.71 % of 768 MiB |
| keycloak | 516.7 MiB | 57.41 % of 900 MiB |
| postgres | 137.7 MiB | 35.86 % of 384 MiB |
| redis | 8.719 MiB | 6.81 % of 128 MiB |

Sum of the nine: 2711.6 MiB (plan F15 sample: 2707.6 MiB; the gateway reads 279.8 MiB here against 277.6 MiB there, booking 368.1 against 369.9). The Task 12 gate compares realtime and gateway against the gateway and booking figures above, one sample each, so a difference of a few MiB is noise.

### Disk (measured, `df -h`)

C: 476G size, 469G used, **7.8G free, 99 %** (Docker lives here, F16: no image build in Task 1). D: 164G free, 46 %.

### Polling baseline (measured, n = 3, F7 repeated in this tree)

Method: a scratch Node script outside the repo (Playwright from `web/node_modules`, headless Chromium, the Vite dev server started and stopped by pid): alice signed in through the UI, the event page open with 208 seats; a `MutationObserver` on the chosen seat button records `Date.now()` at every change of `data-status`; alice's token from the `ticketpool-cli` direct grant; `POST /api/bookings` with `paymentToken` `test_slow` for the last available seat, the time `tPost` taken when the 202 answer arrived; then `POST /api/bookings/{id}/cancel` (200 each time, nothing sold). Same browser page and same machine for both clocks.

| Sample | Seat | POST answer | POST answer to `held` on the map | Cancel to `available` on the map |
|---|---|---|---|---|
| 1 | C:4:16 | 202 | 4968 ms | 4984 ms |
| 2 | C:4:16 | 202 | 2968 ms | 4989 ms |
| 3 | C:4:16 | 202 | 2974 ms | 4992 ms |

- **held: 2968, 2974, 4968 ms** (measured, n = 3; min 2968, median 2974, max 4968). **These are not three draws from the uniform delay.** The script is phase-locked to the poll ticks (inferred from the script timing and the three values; no tick times were logged): sample 1 posts right after the page-load fetch, so the next tick is about 5 s away (4968); samples 2 and 3 post 2000 ms after the tick that showed the previous release (the script sleeps 2000 ms), so the next tick is about 3 s away (2968, 2974). The median is an artefact of the script. F7 (planning session: 4679, 2904, 2944) probably has the same shape, so the two sets agreeing says nothing about a distribution (inferred, not checked: the planning script is not in the tree).
- **Usable baseline:** "0 to 5 s plus one fetch" (inferred from `usePolling` at a fixed 5 s, F7), and worst case about 5 s seen in this tree (4968 ms, measured, n = 1 at that phase). Task 10 must compare its p95 against 0 to 5 s with randomised POST times, not against 2974 ms. A randomised baseline needs more than the 3 bookings Task 0 allows; Task 10 may take it.
- The cancel column has the same lock: the script cancels right after it sees `held`, i.e. right after a tick, so the next tick is about 5 s away every time (4984 to 4992 ms). It shows the worst case of the 5 s poll, not its median.
- The `transitions` field of the script (not in the table) repeats entries in samples 2 and 3 because the observers of the earlier samples stayed attached to the same button and pushed into the new array: a defect of the scratch script, not of the product. The times above use the first entry of the array only.
- Bookings created in this task: 3 (alice, `test_slow`, each cancelled at once; seat C:4:16 each time; no seat was sold). The 15 s `test_slow` payment delay was never reached: each booking was cancelled about 3 to 5 s after its POST, so no booking got as far as paying.
- Vite was started by the script (pid recorded) and killed by pid; `curl http://localhost:5173/` answers 000 afterwards (measured).

### Counts (measured)

`grep -c "COPY .*pom.xml" services/*/Dockerfile`: booking 7, event-catalog 7, gateway 7, payment 7, seat-inventory 7 (F13 holds). `ls services`: booking, event-catalog, gateway, payment, seat-inventory (no `realtime` yet).

### Deviations from the plan

- `/tmp/tp-4b2` (with `env.sh`, `bg.sh`, `mvnq.sh`) already existed before this task, so Task 0 did not need to create it (measured, `ls`). `/tmp/tp-4b2/env.sh` exports `PAYMENT_HOST_PORT=18083` and `BOOKING_HOST_PORT=18084` when a non-ticketpool container holds 8083 or 8084; it has no `REALTIME_HOST_PORT` line yet (Task 6 adds the Compose variable and must extend the script).
- The plan wrote "at most 3 samples (3 bookings)" and "the hold lasts up to 15 s"; nothing differed.

## Task 1

(not started)

## Task 2

(not started)

## Task 3

(not started)

## Task 4

(not started)

## Task 5

(not started)

## Task 6

(not started)

## Task 7

(not started)

## Task 8

(not started)

## Task 9

(not started)

## Task 10

(not started)

## Task 11

(not started)

## Task 12

(not started)

## Not verified

- The polling baseline is three samples and every column of it is phase-locked to the poll ticks (see above): it shows the order of magnitude and the worst case, not a median or a distribution.
- Memory figures are single samples of `docker stats`.
