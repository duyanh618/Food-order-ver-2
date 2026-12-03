# API Gateway Service (Quarkus + Java 21)

## Vai trò trong kiến trúc Microservices
`api-gateway` chạy tại cổng **8080**, đóng vai trò cổng giao tiếp duy nhất (Single Entry Point) giữa Frontend (Web/Mobile) và 4 microservices nội bộ:
- `/api/auth/**`, `/api/users/**` -> `user-service` (`http://localhost:8081`)
- `/api/categories/**`, `/api/products/**` -> `product-service` (`http://localhost:8082`)
- `/api/cart/**`, `/api/orders/**`, `/api/payments/**` -> `order-service` (`http://localhost:8083`)
- `/api/ai/**` -> `ai-chatbot-service` (`http://localhost:8084`)

## Tính năng cốt lõi
1. **Centralized CORS:** Quản lý tập trung chính sách CORS cho toàn hệ thống (các service nội bộ tắt CORS để tránh trùng header).
2. **Edge JWT Verification & RBAC (`GatewaySecurityFilter`):** Xác thực chữ ký HS256 JWT ngay tại biên, phân tách tuyến đường công khai (đăng nhập, xem thực đơn, giỏ hàng khách, hỏi AI) và tuyến đường yêu cầu đăng nhập/phân quyền (`CUSTOMER`, `STAFF`, `MANAGER`, `ADMIN`), đồng thời truyền ngữ cảnh người dùng (`X-User-Id`, `X-User-Email`, `X-User-Role`) xuống downstream.
3. **Rate Limiting (`RateLimitFilter`):** Giới hạn tần suất gọi API theo cửa sổ trượt (Sliding Window) để chống brute-force đăng nhập và spam chatbot AI.
4. **Correlation ID Tracing (`CorrelationIdFilter`):** Tự động sinh và lan truyền `X-Correlation-Id` xuyên suốt chuỗi gọi microservice.
5. **Aggregated Health Check (`GET /api/gateway/health`):** Kiểm tra đồng thời tình trạng sống và độ trễ của cả 4 microservices.

## Chạy kiểm thử và khởi động local
```bash
# Chạy bộ kiểm thử tự động (sử dụng mock downstream server tích hợp)
mvn clean test

# Khởi động API Gateway ở cổng 8080
mvn quarkus:dev
```
