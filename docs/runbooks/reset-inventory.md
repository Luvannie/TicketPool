# Reset the inventory database

Use this to return seats to the not-yet-open state (e2e and demo scripts rely on it).

```bash
docker compose --env-file .env -f deploy/compose/compose.yaml exec -T postgres psql -U postgres -c "DROP DATABASE inventory WITH (FORCE)" -c "CREATE DATABASE inventory OWNER inventory"
docker compose --env-file .env -f deploy/compose/compose.yaml restart seat-inventory
```

Wait about 15 seconds for seat-inventory to start (Flyway re-applies the schema).
