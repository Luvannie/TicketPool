# Add partitions to booking.events

notification starts a partition without a committed offset at its end (`auto-offset-reset: latest`). A record written to a new partition before notification discovers it (up to 5 minutes) would be skipped, and that customer gets no mail and no ticket. So notification must be stopped, and the new partition needs an offset, before it starts again.

**Inferred from the reviewer's measurement (ADR 0014, F4); this sequence has not been run.** Example from 3 to 4 partitions, so the new one is number 3:

```bash
export MSYS_NO_PATHCONV=1   # Git Bash would rewrite /opt/kafka
C="docker compose --env-file .env -f deploy/compose/compose.yaml --profile core"
$C stop notification
$C exec -T kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server kafka:19092 --alter --topic booking.events --partitions 4
$C exec -T kafka /opt/kafka/bin/kafka-consumer-groups.sh --bootstrap-server kafka:19092 --group notification --topic booking.events:3 --reset-offsets --to-offset 0 --execute
$C start notification
```

Reset only the new partitions. Then raise the number in booking's `BookingTopicsConfig` to match. **Never do that first:** Spring's `KafkaAdmin` adds the missing partitions when booking starts (read in the spring-kafka 4.2.1 bytecode, not run), which is this data loss if notification is running.
