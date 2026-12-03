# Order Service (Quarkus + Java 21 + PostgreSQL)

## Chức năng chính
- **Đặt hàng & Chống giả mạo giá (`POST /api/orders`):** Tự động gộp các món trùng trong giỏ, gọi REST Client sang `product-service` (`GET /api/products/{id}`) để xác thực trạng thái `active` và lấy giá gốc, lưu snapshot tên/ảnh/đơn giá vào `order_items`, tự tính phí ship (miễn phí ship cho đơn từ 150.000 VNĐ).
- **Theo dõi & Hủy đơn (`GET /api/orders/my`, `GET /api/orders/{id}`, `POST /api/orders/{id}/cancel`):** Khách hàng xem lịch sử và chi tiết đơn của chính mình; được phép hủy đơn khi ở trạng thái `PENDING` hoặc `CONFIRMED`.
- **Quản lý vận hành & Thống kê (`GET /api/orders`, `PATCH /api/orders/{id}/status`, `GET /api/orders/stats/summary`):** Dành cho `MANAGER`/`ADMIN` lọc đơn theo trạng thái/từ khóa, cập nhật vòng đời đơn (`PENDING` -> `CONFIRMED` -> `PREPARING` -> `DELIVERING` -> `COMPLETED` / `CANCELLED`) và xem tổng doanh thu.

## Chạy kiểm thử và khởi động local
```bash
# Chạy unit/integration tests (H2 in-memory + Mock ProductClient)
mvn clean test

# Khởi động dev mode (kết nối PostgreSQL order_db ở cổng 5432, service chạy cổng 8083)
mvn quarkus:dev
```
