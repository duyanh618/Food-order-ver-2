# Product Service (Quarkus + Java 21 + PostgreSQL)

## Chức năng chính
- **Quản lý Danh mục (`/api/categories`):** Xem danh sách, chi tiết, lọc sản phẩm theo danh mục (`GET /api/categories/{id}/products`), thêm/sửa/xóa mềm danh mục (`MANAGER`/`ADMIN`).
- **Quản lý Món ăn / Sản phẩm (`/api/products`):** Phân trang, lọc theo danh mục & món nổi bật, tìm kiếm theo tên (`GET /api/products/search?name=`), xem chi tiết (`GET /api/products/{id}`), thêm/sửa/xóa mềm sản phẩm (`MANAGER`/`ADMIN`).
- **Đồng bộ dữ liệu cho AI RAG (`GET /api/products/knowledge`):** Xuất danh sách món ăn đang hoạt động kèm tên danh mục, giá VNĐ và văn bản mô tả chuẩn hóa để `ai-chatbot-service` lập chỉ mục vector.

## Chạy kiểm thử và khởi động local
```bash
# Chạy unit/integration tests (H2 in-memory)
mvn clean test

# Khởi động dev mode (kết nối PostgreSQL product_db ở cổng 5432, service chạy cổng 8082)
mvn quarkus:dev
```
