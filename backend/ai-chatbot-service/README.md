# AI Chatbot RAG Service (Quarkus + Java 21 + PostgreSQL + pgvector)

## Kiến trúc & Pipeline RAG
1. **Ingestion (`POST /api/ai/knowledge/reindex`):** Chỉ `MANAGER` / `ADMIN` được phép kích hoạt đồng bộ dữ liệu món ăn đang hoạt động từ `product-service` (`GET /api/products/knowledge`). Service không truy cập trực tiếp `product_db`.
2. **Document Builder & Chunking (`DocumentChunker`):** Chuẩn hóa thông tin món ăn (tên, mã SP, danh mục, giá VNĐ, phân khúc giá, mô tả) và chia đoạn thông minh kèm overlap.
3. **Embedding (`EmbeddingService`):** Hỗ trợ OpenAI-compatible `/embeddings` khi cấu hình `LLM_API_KEY`, đồng thời tích hợp bộ tạo vector ngữ nghĩa tiếng Việt 384 chiều chạy cục bộ (`LocalSemanticEmbeddingService`) để hệ thống hoạt động ổn định ngay cả khi chưa cấu hình API key bên ngoài.
4. **Vector Store (`KnowledgeVectorStore`):** Lưu trữ vector 384 chiều và metadata trong PostgreSQL (`ai_db`) với `pgvector` + chỉ mục `HNSW` (`vector_cosine_ops`), lọc bắt buộc `active = TRUE` và ngân sách giá.
5. **Grounded Generation (`RagAnswerGenerator`):** Chèn top-K món ăn truy xuất được vào `[CONTEXT_MENU]`, ép buộc LLM chỉ tư vấn dựa trên thực đơn có thật và từ chối minh bạch khi không tìm thấy món phù hợp.

## Chạy kiểm thử và khởi động local
```bash
# Chạy unit/integration tests
mvn clean test

# Khởi động dev mode (kết nối PostgreSQL ai_db ở cổng 5432, service chạy cổng 8084)
mvn quarkus:dev
```
