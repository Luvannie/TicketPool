# ADR 0005: Phase 3 deviations from the plan

## Task 2: hold

### Rendered hold statement (evidence for the CTE FOR UPDATE form)

The jOOQ syntax in the plan (`WITH picked AS (... ORDER BY ... FOR UPDATE) UPDATE seat ... FROM picked`, `DSL.case_`, `make_interval` via plain SQL) compiled unchanged. Rendered by jOOQ for two seats (inlined):

```sql
with "picked" as (
  select "seat"."section_code", "seat"."row_label", "seat"."seat_number" from "seat"
  where ("seat"."event_id" = cast('...' as uuid)
    and ("seat"."section_code", "seat"."row_label", "seat"."seat_number") in (('A', '1', 1), ('A', '1', 2))
    and ("seat"."status" = 'AVAILABLE'
      or ("seat"."status" = 'HELD' and "seat"."hold_expires_at" <= cast(current_timestamp as timestamp with time zone))))
  order by "seat"."section_code", "seat"."row_label", "seat"."seat_number" for update)
update "seat" set "status" = 'HELD', "hold_id" = cast('...' as uuid),
  "hold_expires_at" = now() + make_interval(secs => 600), "updated_seq" = nextval('seat_change_seq')
from "picked"
where ("seat"."event_id" = cast('...' as uuid)
  and "seat"."section_code" = "picked"."section_code" and "seat"."row_label" = "picked"."row_label"
  and "seat"."seat_number" = "picked"."seat_number")
```

### SeatRepository.unavailable takes holdId

The plan's `unavailable(eventId, keys)` runs after `hold()` inside the same transaction, so seats the failed hold had just taken (the free ones) were reported as unavailable and `conflictReportsWhichSeatsAreUnavailable` failed (expected [A:1:2], got [A:1:1, A:1:2]). Fix: `unavailable(eventId, keys, holdId)` excludes rows with `hold_id = holdId`. The transaction still rolls back, so nothing stays held.
