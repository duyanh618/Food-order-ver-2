# User Service (Quarkus + Java 21 + PostgreSQL + JWT)

## Chức năng
- `POST /api/auth/register`: Đăng ký tài khoản `CUSTOMER` (hash mật khẩu bằng BCrypt, cấp JWT HS256).
- `POST /api/auth/login`: Đăng nhập và nhận JWT.
- `GET /api/users/me`: Xem thông tin tài khoản hiện tại.
- `PUT /api/users/me`: Cập nhật họ tên, số điện thoại, địa chỉ.
- `GET /api/users/{id}`: Xem thông tin user theo ID (dùng cho chính chủ, ADMIN/MANAGER hoặc `order-service`).
- `GET /api/users` & `PATCH /api/users/{id}`: Quản lý danh sách, vai trò (`CUSTOMER`/`MANAGER`/`ADMIN`) và trạng thái tài khoản (`ADMIN`).

## Tài khoản mẫu (Tự động khởi tạo khi chạy)
- **ADMIN:** `admin@foodplatform.local` / `Admin@123`
- **MANAGER:** `manager@foodplatform.local` / `Manager@123`
- **CUSTOMER:** `customer@foodplatform.local` / `Customer@123`

## Chạy kiểm thử và khởi động local
```bash
# Chạy unit/integration tests
mvn test

# Khởi động dev mode (kết nối PostgreSQL user_db ở cổng 5432)
mvn quarkus:dev
```
