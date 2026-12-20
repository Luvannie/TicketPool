# Giai đoạn 1: nền tảng

Mục tiêu: có hạ tầng chạy được, đăng nhập được, và một cổng duy nhất kiểm token. Chưa có nghiệp vụ.

## Thành phần

```mermaid
flowchart TB
  subgraph compose[Docker Compose, profile core]
    gw[gateway :8080<br/>Spring Cloud Gateway WebFlux]
    kc[Keycloak :8180<br/>realm ticketpool]
    pg[(Postgres 17<br/>1 instance, nhiều DB)]
    kf[(Kafka KRaft)]
    rd[(Redis)]
  end
  kc --> pg
  gw -. lấy khóa công khai JWKS .-> kc
```

- **Một Postgres, nhiều DB** (init.sql tạo DB và user riêng cho từng service): tiết kiệm RAM nhưng vẫn giữ nguyên tắc "service không đọc DB của nhau".
- **Kafka và Redis** đã dựng sẵn để giai đoạn sau không phải đổi Compose; chưa ai dùng.
- Cổng đều bind 127.0.0.1, không mở ra mạng ngoài.

## Luồng đăng nhập và một request có token

```mermaid
sequenceDiagram
  participant B as Trình duyệt (hoặc script CLI)
  participant K as Keycloak
  participant G as Gateway
  participant S as Service phía sau
  B->>K: Authorization Code + PKCE (UI) hoặc password grant (CLI, chỉ để test)
  K-->>B: access token (JWT)
  B->>G: GET /api/... + Bearer JWT
  G->>G: kiểm chữ ký, hạn, issuer (JWKS đã cache)
  alt token sai hoặc thiếu
    G-->>B: 401
  else token hợp lệ
    G->>S: chuyển tiếp request kèm token
    S->>S: tự kiểm JWT lần nữa, đọc vai trò realm_access.roles
    S-->>B: kết quả qua gateway
  end
```

Hai điểm đáng nhớ:
1. **Kiểm token hai lần** (gateway rồi service). Gateway chặn sớm, service không tin mạng nội bộ.
2. **Hai client Keycloak**: ticketpool-web (PKCE, không password grant) và ticketpool-cli (có password grant, chỉ cho script verify). Người dùng thử: alice (customer), olivia (organizer).

## Kiểm chứng và CI

- scripts/verify-phase1.sh: gọi qua gateway, kỳ vọng 401 khi không token, 200 khi có token.
- Workflow GitHub: gateway.yml, secrets.yml (gitleaks), có quét trivy; action ghim theo SHA. **Chưa chạy thật trên GitHub.**

## Đọc code ở đâu

| File | Vai trò |
|---|---|
| deploy/compose/compose.yaml | toàn bộ service, giới hạn RAM, cổng |
| deploy/compose/keycloak/ticketpool-realm.json | realm, client, user, vai trò |
| deploy/compose/postgres/init.sql | DB và user cho từng service |
| services/gateway/src/main/resources/application.yaml | route |
| services/gateway/.../SecurityConfig.java | resource server JWT |
| pom.xml (gốc) | phiên bản Java 25, Spring Boot 4, cấu hình chung |
