# API Contract Chuẩn (Qua API Gateway - Port 8080)

## 1. User Service (`/api/auth/**`, `/api/users/**`)
- `POST /api/auth/register` - Đăng ký tài khoản CUSTOMER
- `POST /api/auth/login` - Đăng nhập nhận JWT
- `GET /api/users/me` - Xem thông tin cá nhân
- `PUT /api/users/me` - Cập nhật thông tin cá nhân

## 2. Product Service (`/api/categories/**`, `/api/products/**`)
- `GET /api/products` - Danh sách sản phẩm (phân trang, lọc)
- `GET /api/products/{id}` - Chi tiết sản phẩm
- `GET /api/products/search?name=` - Tìm kiếm theo tên
- `GET /api/categories` - Danh sách danh mục
- `GET /api/categories/{id}/products` - Sản phẩm theo danh mục
- `POST /api/products` - Thêm sản phẩm (MANAGER/ADMIN)
- `PUT /api/products/{id}` - Cập nhật sản phẩm (MANAGER/ADMIN)
- `DELETE /api/products/{id}` - Xóa/ẩn sản phẩm (MANAGER/ADMIN)
- `POST /api/categories` - Thêm danh mục (MANAGER/ADMIN)
- `PUT /api/categories/{id}` - Cập nhật danh mục (MANAGER/ADMIN)
- `DELETE /api/categories/{id}` - Xóa danh mục (MANAGER/ADMIN)

## 3. Order Service (`/api/cart/**`, `/api/orders/**`, `/api/reports/**`)
- `GET /api/cart` - Xem giỏ hàng hiện tại
- `POST /api/cart/items` - Thêm món vào giỏ
- `PUT /api/cart/items/{productId}` - Cập nhật số lượng
- `DELETE /api/cart/items/{productId}` - Xóa món khỏi giỏ
- `POST /api/orders` - Đặt hàng (Checkout)
- `GET /api/orders` - Danh sách tất cả đơn hàng (MANAGER/ADMIN)
- `GET /api/orders/{id}` - Chi tiết đơn hàng
- `GET /api/orders/me` - Lịch sử đơn hàng của khách
- `GET /api/reports/revenue` - Thống kê doanh thu (MANAGER/ADMIN)

## 4. AI Chatbot Service (`/api/ai/**`)
- `POST /api/ai/chat` - Chat tư vấn món ăn RAG
- `POST /api/ai/knowledge/reindex` - Đồng bộ & tạo lại vector embedding (MANAGER/ADMIN)
- `GET /api/ai/health` - Kiểm tra trạng thái AI Service
