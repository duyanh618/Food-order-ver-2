cat << 'EOF' > ~/Documents/food-ordering-platform/README.md
# 🍔 Food Ordering Platform — Hệ Thống Đặt Đồ Ăn Trực Tuyến Kiến Trúc Microservices & AI RAG

**Food Ordering Platform** là nền tảng thương mại điện tử đặt đồ ăn trực tuyến được thiết kế theo kiến trúc **Microservices** hiện đại, tích hợp **Trợ lý ảo AI Chatbot tư vấn thực đơn theo mô hình RAG (Retrieval-Augmented Generation)** sử dụng **PostgreSQL (`pgvector`)**, hệ thống xác thực & phân quyền tập trung **JWT / RBAC**, cùng hai ứng dụng giao diện độc lập cho **Khách hàng (Customer Web)** và **Quản trị viên (Admin Dashboard)**.

---

## 📑 Mục lục
1. [Tổng quan & Tính năng nổi bật](#1-tổng-quan--tính-năng-nổi-bật)
2. [Kiến trúc hệ thống & Luồng giao tiếp](#2-kiến-trúc-hệ-thống--luồng-giao-tiếp)
3. [Chi tiết các Microservices & Frontend](#3-chi-tiết-các-microservices--frontend)
4. [Công nghệ sử dụng](#4-công-nghệ-sử-dụng)
5. [Cấu trúc thư mục dự án](#5-cấu-trúc-thư-mục-dự-án)
6. [Yêu cầu hệ thống & Kiểm tra môi trường](#6-yêu-cầu-hệ-thống--kiểm-tra-môi-trường)
7. [Hướng dẫn khởi chạy chi tiết (Kèm lệnh đầy đủ)](#7-hướng-dẫn-khởi-chạy-chi-tiết-kèm-lệnh-đầy-đủ)
    - [Cách 1: Chạy toàn bộ bằng Docker Compose (Khuyên dùng)](#cách-1-chạy-toàn-bộ-bằng-docker-compose-khuyên-dùng):
            cd ~/Documents/food-ordering-platform

            # Bước 1: Dừng các tiến trình local cũ (nếu có) và giải phóng cổng 3000, 5173
            ./scripts/stop-all-local.sh
            fuser -k 3000/tcp 5173/tcp 2>/dev/null || true

            # Bước 2: Build image và khởi chạy ngầm toàn bộ 8 container
            docker compose -f infrastructure/docker-compose.yml up -d --build

            # Bước 3: Kiểm tra trạng thái hoạt động và mức tiêu thụ RAM/CPU của từng container
            docker compose -f infrastructure/docker-compose.yml ps
            docker stats --no-stream

            # --- CÁC LỆNH QUẢN LÝ DOCKER HẰNG NGÀY ---

            # Xem log realtime toàn hệ thống hoặc từng service riêng lẻ
            docker compose -f infrastructure/docker-compose.yml logs -f
            docker compose -f infrastructure/docker-compose.yml logs -f api-gateway
            docker compose -f infrastructure/docker-compose.yml logs -f ai-chatbot-service

            # Rebuild và khởi động lại riêng 1 service sau khi sửa code (ví dụ: order-service)
            docker compose -f infrastructure/docker-compose.yml up -d --build order-service

            # Tạm dừng hệ thống (giữ nguyên container và dữ liệu database)
            docker compose -f infrastructure/docker-compose.yml stop

            # Khởi động lại nhanh hệ thống đã tạm dừng (không cần build lại)
            docker compose -f infrastructure/docker-compose.yml start

            # Dừng và xóa toàn bộ container & network (vẫn giữ lại volume dữ liệu PostgreSQL)
            docker compose -f infrastructure/docker-compose.yml down

            # Xóa toàn bộ container VÀ xóa sạch dữ liệu PostgreSQL để khởi tạo lại từ đầu
            docker compose -f infrastructure/docker-compose.yml down -v
   - [Cách 2: Chạy Local chế độ phát triển (Dev Mode - Live Reload)](#cách-2-chạy-local-chế-độ-phát-triển-dev-mode---live-reload):
            cd ~/Documents/food-ordering-platform

            # Bước 1: Cấp quyền thực thi cho thư mục scripts
            chmod +x scripts/*.sh

            # Bước 2: Khởi động PostgreSQL (Docker) + 5 Backend Microservices + 2 Frontend Apps
            ./scripts/run-all-local.sh

            # Bước 3: Theo dõi log khởi động của từng service trong thư mục .logs/
            tail -f .logs/api-gateway.log
            tail -f .logs/ai-chatbot-service.log

            # Bước 4: Dừng toàn bộ tiến trình local và giải phóng triệt để các cổng sau khi dùng xong
            ./scripts/stop-all-local.sh
            fuser -k 3000/tcp 5173/tcp 2>/dev/null || true
   - [Cách 3: Chạy Local chế độ tiết kiệm RAM (Lightweight JAR)](#cách-3-chạy-local-chế-độ-tiết-kiệm-ram-lightweight-jar):
            cd ~/Documents/food-ordering-platform

            # Bước 1: Dừng các tiến trình dev cũ & giải phóng cổng
            ./scripts/stop-all-local.sh
            fuser -k 3000/tcp 5173/tcp 2>/dev/null || true

            # Bước 2: Bật PostgreSQL và giới hạn tối đa 256MB RAM cho container
            docker compose -f infrastructure/docker-compose.yml up -d postgres
            docker update --memory=256m --memory-swap=512m food-platform-postgres

            # Bước 3: Đóng gói 5 Backend Microservices thành file quarkus-run.jar
            for svc in user-service product-service order-service ai-chatbot-service api-gateway; do
            echo "==> Đang đóng gói $svc..."
            (cd backend/$svc && mvn package -DskipTests -q)
            done

            # Bước 4: Khởi chạy 5 Backend Services với giới hạn -Xmx160m
            mkdir -p .logs
            export JWT_SECRET="ChangeThisToAStrongSecretKeyAtLeast32CharactersLong!"
            export JWT_ISSUER="[https://food-ordering-platform.local](https://food-ordering-platform.local)"

            java -Xms64m -Xmx160m -jar backend/user-service/target/quarkus-app/quarkus-run.jar > .logs/user-service.log 2>&1 &
            java -Xms64m -Xmx160m -jar backend/product-service/target/quarkus-app/quarkus-run.jar > .logs/product-service.log 2>&1 &
            java -Xms64m -Xmx160m -jar backend/order-service/target/quarkus-app/quarkus-run.jar > .logs/order-service.log 2>&1 &
            java -Xms64m -Xmx160m -jar backend/ai-chatbot-service/target/quarkus-app/quarkus-run.jar > .logs/ai-chatbot-service.log 2>&1 &
            java -Xms64m -Xmx160m -jar backend/api-gateway/target/quarkus-app/quarkus-run.jar > .logs/api-gateway.log 2>&1 &

            # Bước 5: Build tĩnh 2 ứng dụng Frontend và phục vụ bằng vite preview siêu nhẹ
            (cd frontend/customer-web && npm run build && npx vite preview --port 3000 --host > ../../.logs/customer-web.log 2>&1 &)
            (cd frontend/admin-dashboard && npm run build && npx vite preview --port 5173 --host > ../../.logs/admin-dashboard.log 2>&1 &)
8. [Tài khoản mặc định & Dữ liệu khởi tạo](#8-tài-khoản-mặc-định--dữ-liệu-khởi-tạo)
9. [Danh sách API Endpoints & Lệnh cURL kiểm thử](#9-danh-sách-api-endpoints--lệnh-curl-kiểm-thử)
10. [Quản trị Database PostgreSQL & pgvector](#10-quản-trị-database-postgresql--pgvector)
11. [Kiểm thử tự động End-to-End (E2E)](#11-kiểm-thử-tự-động-end-to-end-e2e)
12. [Xử lý sự cố & Giải phóng cổng](#12-xử-lý-sự-cố--giải-phóng-cổng)

---

## 1. Tổng quan & Tính năng nổi bật

### Phân hệ Khách hàng (Customer Web)
* **Khám phá thực đơn:** Duyệt danh sách món ăn theo danh mục, tìm kiếm theo từ khóa, lọc món nổi bật, xem chi tiết giá bán và mô tả món ăn.
* **AI Chatbot tư vấn thông minh (RAG):**
  * Trò chuyện bằng ngôn ngữ tự nhiên để xin gợi ý món ăn theo sở thích, bữa ăn hoặc ngân sách (ví dụ: *"Gợi ý món ăn ngon dưới 100k"*).
  * Tự động trích xuất ràng buộc giá (`maxPrice`) từ câu hỏi của người dùng và truy vấn tương đồng ngữ nghĩa trên vector database `pgvector`.
  * **Grounded Generation:** Câu trả lời của AI luôn bám sát dữ liệu thực đơn thực tế trong hệ thống và đính kèm danh sách thẻ món ăn nguồn (`sources`) kèm độ tương đồng (`similarityScore`), chống bịa đặt thông tin (hallucination).
  * Lưu trữ lịch sử hội thoại theo từng phiên (`sessionId`).
* **Giỏ hàng & Đặt hàng:** Thêm/bớt món ăn vào giỏ hàng, nhập thông tin giao nhận, chọn phương thức thanh toán (`COD` hoặc chuyển khoản) và theo dõi trạng thái đơn hàng theo thời gian thực.

### Phân hệ Quản trị viên (Admin Dashboard)
* **Dashboard thống kê:** Theo dõi tổng số đơn hàng, doanh thu từ các đơn đã hoàn thành và tình trạng vận hành của toàn cụm microservices.
* **Quản lý đơn hàng:** Xem danh sách đơn hàng toàn hệ thống, duyệt và cập nhật vòng đời đơn hàng (`PENDING` → `CONFIRMED` → `PREPARING` → `COMPLETED` hoặc `CANCELLED`).
* **Quản lý danh mục & sản phẩm:** Thêm mới, chỉnh sửa, bật/tắt trạng thái hiển thị (`active`) hoặc đánh dấu nổi bật (`featured`) cho từng món ăn.
* **Đồng bộ tri thức AI (Knowledge Reindex):** Kích hoạt pipeline đồng bộ dữ liệu từ `product-service` sang `ai-chatbot-service`, tự động phân mảnh văn bản (`DocumentChunker`), tạo vector embedding 384 chiều và cập nhật vào `pgvector`.

---

## 2. Kiến trúc hệ thống & Luồng giao tiếp

Hệ thống áp dụng mẫu thiết kế **API Gateway Pattern** kết hợp **Database-per-Service (Logical Schema Separation)** trên cụm PostgreSQL 16:

```text
+--------------------+     +--------------------+
|    Customer Web    |     |  Admin Dashboard   |
|  (React :3000)     |     |  (React :5173)     |
+---------+----------+     +---------+----------+
          |                          |
          +------------+-------------+
                       | HTTP / REST + Bearer JWT
                       v
        +------------------------------+
        |         API Gateway          |
        |        (Quarkus :8080)       |
        +--+-----+------+------+----+--+
           |     |      |      |    |
     +-----+     |      |      |    +-----+
     v           v      v      v          v
+---------+ +---------+ +---------+ +------------+
|  User   | | Product | |  Order  | | AI Chatbot |
| Service | | Service | | Service | |  Service   |
| (:8081) | | (:8082) | | (:8083) | |  (:8084)   |
+----+----+ +----+----+ +----+----+ +-----+------+
     |           |           |            |
     |           |           |            | (REST Client sync)
     |           +<-----------------------+
     |           |           |            |
     +-----------+-----+-----+------------+
                       | JDBC / Hibernate / pgvector
                       v
        +------------------------------+
        |    PostgreSQL 16 + pgvector  |
        |           (:5432)            |
        +------------------------------+