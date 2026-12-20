# Giai đoạn 3: seat-inventory

Mục tiêu: giữ ghế, xác nhận, nhả ghế mà **một ghế không bao giờ bán hai lần**, kể cả khi nhiều request đến cùng lúc. Chi tiết quyết định ở docs/adr/0004 và 0005.

## Vị trí trong hệ thống

```mermaid
flowchart LR
  org([organizer]) -->|POST /open + JWT| gw[Gateway]
  cus([customer]) -->|GET /seats + JWT| gw
  gw --> inv[seat-inventory]
  inv -->|GET /layout, chuyển tiếp JWT organizer| cat[event-catalog]
  inv --> db[(Postgres: inventory<br/>bảng seat, hold, sequence seat_change_seq)]
  later[Booking: giai đoạn 4] -.->|gọi HoldService| inv
```

Không có endpoint "giữ ghế" cho khách. Booking (giai đoạn 4) mới là bên điều phối, nên giai đoạn này chỉ có **HoldService** (hold, confirm, release) và được kiểm bằng test.

## Phân tầng

```mermaid
flowchart TB
  subgraph web
    IC[InventoryController<br/>GET seats, POST open]
    PA[ProblemAdvice<br/>mã lỗi nghiệp vụ thành HTTP]
  end
  subgraph app
    HS[HoldService<br/>hold / confirm / release]
    OS[OpenSaleService]
    SS[SeatSnapshotService]
    CCi[CatalogClient: interface]
    SK[SeatKey, Hold, HoldStatus, *Exception]
  end
  subgraph persistence
    SRp[SeatRepository<br/>jOOQ: câu UPDATE có điều kiện]
    HRp[HoldRepository]
  end
  subgraph client
    RCC[RestCatalogClient]
  end
  IC --> OS & SS
  OS --> CCi
  RCC -. cài đặt .-> CCi
  RCC --> cat[event-catalog]
  OS & HS & SS --> SRp
  HS --> HRp
  SRp & HRp --> pg[(Postgres)]
```

ArchitectureTest ép: chỉ persistence được dùng mã jOOQ sinh ra, app không biết jOOQ hay HTTP, web không gọi persistence.

## Máy trạng thái ghế

```mermaid
stateDiagram-v2
  [*] --> AVAILABLE: mở bán tạo ghế
  AVAILABLE --> HELD: hold (UPDATE có điều kiện)
  HELD --> AVAILABLE: release hoặc hết hạn
  HELD --> SOLD: confirm (còn hạn)
  SOLD --> [*]
```

"Hết hạn" **không cần job**: ghế HELD có hold_expires_at <= now() được coi là trống ngay trong câu UPDATE và trong snapshot. Thời gian luôn là now() của Postgres, không dùng đồng hồ JVM.

## Cốt lõi: hold chạy thế nào

```mermaid
sequenceDiagram
  participant C as Bên gọi (Booking sau này)
  participant H as HoldService
  participant HR as HoldRepository
  participant SR as SeatRepository
  participant DB as Postgres
  C->>H: hold(holdId, eventId, owner, seatKeys)
  H->>H: validate: 1..8 ghế, không trùng, khóa đúng dạng
  H->>DB: BEGIN
  H->>HR: insertIfAbsent (ON CONFLICT DO NOTHING)
  alt holdId đã có
    H-->>C: ACTIVE chưa hết hạn: trả hold gốc. Đã chết: HOLD_EXPIRED. Khác danh sách ghế: HOLD_ID_REUSED
  else holdId mới
    H->>SR: hold(...)
    SR->>DB: WITH picked AS (SELECT ... ORDER BY ... FOR UPDATE)<br/>UPDATE seat ... FROM picked WHERE status = AVAILABLE hoặc đã hết hạn
    DB-->>SR: số dòng được cập nhật
    alt đủ số ghế yêu cầu
      H->>DB: COMMIT
      H-->>C: Hold ACTIVE
    else thiếu dù chỉ một ghế
      H->>DB: ROLLBACK (không giữ ghế nào)
      H-->>C: SEAT_ALREADY_HELD kèm danh sách ghế không còn
    end
  end
```

Ba ý tưởng đáng học:
1. **Một câu UPDATE có điều kiện, so số dòng với số ghế yêu cầu.** Không "đọc rồi ghi" nên không có khoảng hở cho request thứ hai chen vào.
2. **Thứ tự khóa cố định (ORDER BY ... FOR UPDATE)** để hai request giữ nhóm ghế chồng lấn theo thứ tự ngược nhau không khóa chết nhau. Lưu ý trung thực: test hiện chưa chứng minh được ORDER BY là cần thiết (bỏ đi vẫn xanh); giữ làm phòng thủ (ADR 0005, Task 5).
3. **holdId do bên gọi cấp**, gửi lại cùng holdId là an toàn (Kafka giao ít nhất một lần).

## Mở bán và đọc trạng thái

```mermaid
sequenceDiagram
  participant O as organizer
  participant I as seat-inventory
  participant C as event-catalog
  O->>I: POST /events/{id}/open (JWT)
  I->>C: GET /layout (cùng JWT)
  C-->>I: layout
  I->>I: kiểm layout (null, seatCount âm, ký tự ':' thành 502)
  I->>I: tạo mọi ghế AVAILABLE trong một transaction (ON CONFLICT DO NOTHING, mở lại thì tạo 0)
  I-->>O: seatsCreated, seatsTotal
```

Snapshot: GET /seats trả mỗi hàng là một chuỗi ký tự A/H/S (ví dụ HAAAAAAAAA) cộng version = max(updated_seq). UI đổi mỗi ký tự thành màu và polling 5 giây.

## Phía UI

```mermaid
flowchart LR
  ED[EventDetailPage] --> UP[usePolling 5s<br/>key = eventId, bỏ phản hồi cũ]
  UP --> inv[api/inventory.ts] --> gw[GET /api/inventory/events/id/seats]
  UP --> st[seatStatus.ts: A/H/S thành available/held/sold]
  st --> SM[SeatMap data-status] 
  ED --> LG[SeatLegend]
```

Lỗi 404 EVENT_NOT_OPEN hiện "Chưa mở bán."; lỗi khác giữ nguyên bản đồ và báo "Không cập nhật được trạng thái ghế."

## Bằng chứng test

| Test | Chứng minh gì |
|---|---|
| HoldConcurrencyTest (5) | 32 luồng tranh một ghế chỉ một thắng; không bán trùng khi trộn hold/confirm/release ngẫu nhiên. Có răng: thay bằng "đọc rồi ghi" thì 4/5 test đỏ |
| HoldServiceTest (18+) | từng nhánh lỗi, hết hạn bằng SQL (không sleep), replay holdId |
| CatalogClientPactTest + provider ở event-catalog | hợp đồng layout giữa hai service |
| JwtRoleWiringTest | token Keycloak thật hình dạng đi qua filter chain |
| e2e Playwright | màu ghế held/sold/available, hold hết hạn hiện là trống |

## Còn hoãn (có chủ ý)

Job quét hold hết hạn và sự kiện Kafka (giai đoạn 4), cache Redis (sau k6), kiểm chủ hold và aud/azp, version không đổi khi hold lapse (cần cho SSE giai đoạn 5). Danh sách đầy đủ ở docs/adr/0005 mục "Known, deferred".
