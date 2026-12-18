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
