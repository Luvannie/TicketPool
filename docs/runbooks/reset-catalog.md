# Reset the catalog database

scripts/verify-phase2.sh creates one event per run, so it only passes once on the seed data (expects 2 published events).
To run it again, drop and recreate the catalog database, then restart event-catalog (Flyway re-applies the schema and the seed).

```bash
docker compose --env-file .env -f deploy/compose/compose.yaml exec -T postgres psql -U postgres -c "DROP DATABASE catalog WITH (FORCE)" -c "CREATE DATABASE catalog OWNER catalog"
docker compose --env-file .env -f deploy/compose/compose.yaml --profile core restart event-catalog
```

Wait about 15 seconds for event-catalog to start before running the script.
