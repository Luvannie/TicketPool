# ADR 0007 – Phase 4a deviations and measured results

Trạng thái: đang ghi dần theo từng task của kế hoạch `docs/superpowers/plans/2026-12-20-phase4a-messaging.md`. Mỗi mục: kết quả đo thật, lệch so với kế hoạch và lý do.

## Task 0 – Mốc test (2026-12-20, JDK 25.0.5, `mvn -B test`)

| Module | Surefire |
|---|---|
| gateway | Tests run: 4, Failures: 0, Errors: 0, Skipped: 0 |
| event-catalog | Tests run: 36, Failures: 0, Errors: 0, Skipped: 0 |
| seat-inventory | Tests run: 56, Failures: 0, Errors: 0, Skipped: 0 |

Stack Compose đang chạy ảnh cũ (7 container, 13-14 giờ); không đụng tới trước Task 8. Không có lệch.

## Task 1 – Spike savepoint

Kết quả đo (Postgres thật qua Testcontainers, `SavepointSpikeTest`, 4 test):

- Trước khi sửa `HoldService` (REQUIRED): `Tests run: 4, Failures: 0, Errors: 3`.
  - (a) `holdOfATakenSeatYieldsOneFailureReplyAndOneInboxRow`: `UnexpectedRollbackException ... marked as rollback-only`.
  - (b) `redeliveringTheSameMessageYieldsNoSecondReply`: cùng lỗi.
  - (c) `deadlockInsideTheHoldStillCommitsTheFailureReply`: `PSQLException: deadlock detected`, sau đó `25P02 current transaction is aborted` khi ghi trả lời. Handler là nạn nhân deadlock (không bị `assumeTrue` bỏ qua).
  - `jooqAndJdbcClientShareTheTransactionBoundConnection`: xanh ngay (jOOQ và JdbcClient dùng chung một kết nối gắn transaction).
- Sau khi đổi `HoldService` sang `TransactionTemplate` riêng với `PROPAGATION_NESTED`: `Tests run: 4, Failures: 0, Errors: 0, Skipped: 0` (Skipped 0 nghĩa là (c) chạy thật, đã chứng minh được).
- seat-inventory đầy đủ: `Tests run: 60, Failures: 0, Errors: 0` (56 cũ + 4). gateway 4, event-catalog 36 không đổi.

Lệch so với kế hoạch: không có. Phương án dự phòng hai transaction không cần dùng.
