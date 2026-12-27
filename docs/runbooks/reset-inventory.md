# Reset the inventory database

Use this to return seats to the not-yet-open state (e2e and demo scripts rely on it).

```bash
docker compose --env-file .env -f deploy/compose/compose.yaml exec -T postgres psql -U postgres -c "DROP DATABASE inventory WITH (FORCE)" -c "CREATE DATABASE inventory OWNER inventory"
docker compose --env-file .env -f deploy/compose/compose.yaml restart seat-inventory
```

Wait about 15 seconds for seat-inventory to start (Flyway re-applies the schema).

## The e2e flows and the demo event (phase 4c)

`bash scripts/demo-inventory.sh` is the lighter reset for the dev event `e0000000-0000-4000-8000-000000000001`: it opens the event, sets every seat of that event to AVAILABLE, then A:1:1 and A:1:2 to HELD (1 hour), A:1:3 to SOLD and A:1:4 to HELD with an expired hold.

- A full run of `npm run e2e` (in `web/`) sells one seat of that event: the "reserves one seat" flow in `web/e2e/booking.spec.ts` ends in CONFIRMED. The spec's `beforeAll` and the "treating an expired hold" test in `events.spec.ts` run `demo-inventory.sh`, which sets that seat back to AVAILABLE.
- The script writes only the inventory `seat` table. The CONFIRMED booking of an earlier run stays CONFIRMED in the booking database while its seat is AVAILABLE again, so the two no longer agree for those seats (inferred from the script, not checked after the run).
- A reset while a booking is still waiting for payment can end that booking EXPIRED: seen once after a failed e2e run left a `test_slow` booking waiting; the cause is inferred from timing (docs/adr/0011-phase4c-deviations.md, Task 7).
