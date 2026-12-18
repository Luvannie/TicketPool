# Resource baseline (phase 1)

Measured 2026-12-18 with `docker stats --no-stream`, about 30 s after the gateway started and idle, on a 16 GB dev machine (Docker Desktop). These are dev-machine numbers, not representative of production.

| Container | Memory used / limit | CPU |
|---|---|---|
| gateway | 350.2 MiB / 384 MiB | 0.55% |
| keycloak | 543.4 MiB / 900 MiB | 0.21% |
| kafka | 315.3 MiB / 768 MiB | 1.29% |
| postgres | 66.04 MiB / 384 MiB | 0.27% |
| redis | 4.43 MiB / 128 MiB | 3.28% |
| **Total** | **1279.4 MiB** | |

Notes:
- Single sample, idle; kafka read 395 MiB in a second sample a few seconds later, so treat the total as roughly 1.3 to 1.4 GiB.
- The gateway uses 91% of its 384 MiB limit while idle (JVM `-Xmx256m` plus non-heap). Raise the limit or lower the heap before adding load.
- Compare against the memory budget in spec section 10.

Reproduce: `docker compose --env-file .env -f deploy/compose/compose.yaml --profile core up -d --build`, wait 60 s, `bash scripts/verify-phase1.sh`, `docker stats --no-stream`.
