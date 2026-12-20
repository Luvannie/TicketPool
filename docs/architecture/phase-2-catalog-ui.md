# Giai đoạn 2: event-catalog và giao diện

Mục tiêu: xem danh sách sự kiện và sơ đồ ghế của một sự kiện, sau khi đăng nhập.

## Phân tầng trong event-catalog

```mermaid
flowchart TB
  subgraph web[web/ : tầng HTTP]
    EC[EventController]
    PA[ProblemAdvice<br/>lỗi thành application/problem+json]
  end
  subgraph app[app/ : nghiệp vụ]
    ES[EventService]
    DTO[EventSummary, EventDetail,<br/>EventLayout, SectionLayout, RowLayout]
  end
  subgraph domain[domain/ : thực thể và repository]
    EV[Event] --- SE[Section] --- SR[SeatRow]
    VE[Venue]
    REPO[EventRepository, SectionRepository, VenueRepository]
  end
  EC --> ES --> REPO --> DB[(Postgres: catalog<br/>Flyway V1 + seed V1000)]
  ES --> DTO
```

Quy tắc kiểm bằng **ArchitectureTest** (ArchUnit): web chỉ gọi app, app không phụ thuộc web, không service nào phụ thuộc service khác. Sai quy tắc là test đỏ.

## Mô hình ghế: ghế không phải là một dòng DB

Catalog **không lưu từng ghế**. Mỗi hàng ghế (SeatRow) chỉ có nhãn và số ghế. Một ghế được định danh bằng chuỗi:

```
sectionCode:rowLabel:seatNumber      ví dụ  A:1:12
```

Chuỗi này là hợp đồng giữa catalog, seat-inventory và UI (ADR 0002). Seed demo: sự kiện "Hòa nhạc Mùa Xuân", 3 khu, 208 ghế.

## Luồng xem sơ đồ ghế

```mermaid
sequenceDiagram
  participant U as Người dùng
  participant W as Web React
  participant G as Gateway
  participant C as event-catalog
  U->>W: mở trang
  W->>W: AuthContext: chưa đăng nhập thì chuyển sang Keycloak (PKCE)
  W->>G: GET /api/events?page=0 + Bearer
  G->>C: chuyển tiếp
  C-->>W: danh sách (phân trang, tối đa trang 10000)
  U->>W: chọn một sự kiện
  W->>G: GET /api/events/{id}/layout
  C-->>W: sections[].rows[] với số ghế mỗi hàng
  W->>W: SeatMap vẽ từng ghế bằng seatKey(section,row,n)
```

## Tầng UI

```mermaid
flowchart TB
  main[main.tsx] --> App[App.tsx: router] 
  App --> Auth[AuthContext + userManager<br/>oidc-client-ts]
  App --> List[EventListPage]
  App --> Detail[EventDetailPage]
  Detail --> SM[SeatMap] --> sk[seatKey.ts]
  List --> api[api/events.ts] --> cl[api/client.ts: gắn Bearer, ném ApiError]
  Detail --> api
  Detail --> guard[useSessionGuard: 401 thì đăng xuất]
  App --> EB[ErrorBoundary]
```

## Kiểm chứng

| Lớp | Công cụ | Ghi chú |
|---|---|---|
| Service | Testcontainers Postgres thật, QueryCountTest chặn N+1 | không mock DB |
| Bảo mật | JwtRoleWiringTest: JWT qua filter chain thật | bắt lỗi chuyển đổi vai trò |
| Hợp đồng | Pact: web (consumer) ↔ event-catalog (provider) | pacts/ticketpool-web-event-catalog.json |
| UI | vitest, Playwright e2e | scripts/verify-phase2.sh cho API |
