package com.foodplatform.ai.rag;

import io.agroal.api.AgroalDataSource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jboss.logging.Logger;

import java.math.BigDecimal;
import java.sql.*;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.*;

/**
 * Vector store backed by PostgreSQL + pgvector in production,
 * with automatic JDBC cosine-similarity fallback when running on H2 in tests.
 */
@ApplicationScoped
public class KnowledgeVectorStore {

    private static final Logger LOG = Logger.getLogger(KnowledgeVectorStore.class);

    @Inject
    AgroalDataSource dataSource;

    private volatile Boolean cachedIsPostgres;

    public boolean isPostgresPgvector() {
        if (cachedIsPostgres != null) {
            return cachedIsPostgres;
        }
        try (Connection conn = dataSource.getConnection()) {
            String product = conn.getMetaData().getDatabaseProductName();
            cachedIsPostgres = product != null && product.toLowerCase(Locale.ROOT).contains("postgresql");
        } catch (SQLException e) {
            LOG.warn("Unable to inspect DB metadata, defaulting to non-pgvector mode", e);
            cachedIsPostgres = false;
        }
        return cachedIsPostgres;
    }

    public static class ChunkRecord {
        public Long productId;
        public Long categoryId;
        public String categoryName;
        public String productName;
        public BigDecimal price;
        public boolean active;
        public boolean featured;
        public String imageUrl;
        public int chunkIndex;
        public String chunkText;
        public String metadataJson;
        public float[] embedding;
    }

    public void replaceAllChunks(List<ChunkRecord> records) {
        boolean pg = isPostgresPgvector();
        String insertSql = pg
                ? "INSERT INTO knowledge_chunks " +
                  "(product_id, category_id, category_name, product_name, price, active, featured, image_url, chunk_index, chunk_text, metadata_json, embedding, updated_at) " +
                  "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, CAST(? AS vector), ?)"
                : "INSERT INTO knowledge_chunks " +
                  "(product_id, category_id, category_name, product_name, price, active, featured, image_url, chunk_index, chunk_text, metadata_json, embedding, updated_at) " +
                  "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection conn = dataSource.getConnection()) {
            boolean prevAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try (Statement delStmt = conn.createStatement();
                 PreparedStatement ps = conn.prepareStatement(insertSql)) {
                delStmt.executeUpdate("DELETE FROM knowledge_chunks");
                Timestamp now = Timestamp.from(OffsetDateTime.now(ZoneOffset.UTC).toInstant());

                for (ChunkRecord r : records) {
                    ps.setLong(1, r.productId);
                    ps.setLong(2, r.categoryId);
                    ps.setString(3, r.categoryName);
                    ps.setString(4, r.productName);
                    ps.setBigDecimal(5, r.price);
                    ps.setBoolean(6, r.active);
                    ps.setBoolean(7, r.featured);
                    ps.setString(8, r.imageUrl);
                    ps.setInt(9, r.chunkIndex);
                    ps.setString(10, r.chunkText);
                    ps.setString(11, r.metadataJson);
                    ps.setString(12, toVectorLiteral(r.embedding));
                    ps.setTimestamp(13, now);
                    ps.addBatch();
                }
                ps.executeBatch();
                conn.commit();
            } catch (Exception e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(prevAutoCommit);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi lưu trữ vector knowledge vào database", e);
        }
    }

    public List<RetrievedChunk> searchSimilarActive(float[] queryVector, BigDecimal maxPrice, Long categoryId, int topK) {
        if (isPostgresPgvector()) {
            return searchPostgresPgvector(queryVector, maxPrice, categoryId, topK);
        }
        return searchInMemoryCosine(queryVector, maxPrice, categoryId, topK);
    }

    private List<RetrievedChunk> searchPostgresPgvector(float[] queryVector, BigDecimal maxPrice, Long categoryId, int topK) {
        String vectorLiteral = toVectorLiteral(queryVector);
        StringBuilder sql = new StringBuilder(
                "SELECT id, product_id, category_id, category_name, product_name, price, active, featured, image_url, chunk_text, " +
                "1 - (embedding <=> CAST(? AS vector)) AS similarity " +
                "FROM knowledge_chunks WHERE active = TRUE"
        );
        List<Object> params = new ArrayList<>();
        params.add(vectorLiteral);

        if (maxPrice != null) {
            sql.append(" AND price <= ?");
            params.add(maxPrice);
        }
        if (categoryId != null) {
            sql.append(" AND category_id = ?");
            params.add(categoryId);
        }
        sql.append(" ORDER BY embedding <=> CAST(? AS vector) ASC LIMIT ?");
        params.add(vectorLiteral);
        params.add(topK * 2);

        List<RetrievedChunk> results = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    RetrievedChunk rc = mapRow(rs);
                    rc.setSimilarityScore(rs.getDouble("similarity"));
                    results.add(rc);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi truy vấn vector pgvector", e);
        }
        return deduplicateByProduct(results, topK);
    }

    private List<RetrievedChunk> searchInMemoryCosine(float[] queryVector, BigDecimal maxPrice, Long categoryId, int topK) {
        StringBuilder sql = new StringBuilder(
                "SELECT id, product_id, category_id, category_name, product_name, price, active, featured, image_url, chunk_text, embedding " +
                "FROM knowledge_chunks WHERE active = TRUE"
        );
        List<Object> params = new ArrayList<>();
        if (maxPrice != null) {
            sql.append(" AND price <= ?");
            params.add(maxPrice);
        }
        if (categoryId != null) {
            sql.append(" AND category_id = ?");
            params.add(categoryId);
        }

        List<RetrievedChunk> candidates = new ArrayList<>();
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    RetrievedChunk rc = mapRow(rs);
                    float[] stored = parseVectorLiteral(rs.getString("embedding"));
                    rc.setSimilarityScore(cosineSimilarity(queryVector, stored));
                    candidates.add(rc);
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Lỗi truy vấn vector store", e);
        }

        candidates.sort((a, b) -> Double.compare(b.getSimilarityScore(), a.getSimilarityScore()));
        return deduplicateByProduct(candidates, topK);
    }

    private List<RetrievedChunk> deduplicateByProduct(List<RetrievedChunk> sorted, int limit) {
        Map<Long, RetrievedChunk> byProduct = new LinkedHashMap<>();
        for (RetrievedChunk rc : sorted) {
            byProduct.putIfAbsent(rc.getProductId(), rc);
            if (byProduct.size() >= limit) {
                break;
            }
        }
        return new ArrayList<>(byProduct.values());
    }

    private RetrievedChunk mapRow(ResultSet rs) throws SQLException {
        RetrievedChunk rc = new RetrievedChunk();
        rc.setId(rs.getLong("id"));
        rc.setProductId(rs.getLong("product_id"));
        rc.setCategoryId(rs.getLong("category_id"));
        rc.setCategoryName(rs.getString("category_name"));
        rc.setProductName(rs.getString("product_name"));
        rc.setPrice(rs.getBigDecimal("price"));
        rc.setActive(rs.getBoolean("active"));
        rc.setFeatured(rs.getBoolean("featured"));
        rc.setImageUrl(rs.getString("image_url"));
        rc.setChunkText(rs.getString("chunk_text"));
        return rc;
    }

    public long countChunks() {
        try (Connection conn = dataSource.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM knowledge_chunks WHERE active = TRUE")) {
            return rs.next() ? rs.getLong(1) : 0L;
        } catch (SQLException e) {
            return 0L;
        }
    }

    public long countDistinctProducts() {
        try (Connection conn = dataSource.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(DISTINCT product_id) FROM knowledge_chunks WHERE active = TRUE")) {
            return rs.next() ? rs.getLong(1) : 0L;
        } catch (SQLException e) {
            return 0L;
        }
    }

    public static String toVectorLiteral(float[] vec) {
        StringBuilder sb = new StringBuilder(vec.length * 10 + 2);
        sb.append('[');
        for (int i = 0; i < vec.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(String.format(Locale.ROOT, "%.6f", vec[i]));
        }
        sb.append(']');
        return sb.toString();
    }

    public static float[] parseVectorLiteral(String literal) {
        if (literal == null || literal.length() < 2) {
            return new float[0];
        }
        String trimmed = literal.trim();
        if (trimmed.startsWith("[")) trimmed = trimmed.substring(1);
        if (trimmed.endsWith("]")) trimmed = trimmed.substring(0, trimmed.length() - 1);
        if (trimmed.isBlank()) {
            return new float[0];
        }
        String[] parts = trimmed.split(",");
        float[] vec = new float[parts.length];
        for (int i = 0; i < parts.length; i++) {
            vec[i] = Float.parseFloat(parts[i].trim());
        }
        return vec;
    }

    public static double cosineSimilarity(float[] a, float[] b) {
        int len = Math.min(a.length, b.length);
        if (len == 0) return 0.0;
        double dot = 0.0, normA = 0.0, normB = 0.0;
        for (int i = 0; i < len; i++) {
            dot += (double) a[i] * b[i];
            normA += (double) a[i] * a[i];
            normB += (double) b[i] * b[i];
        }
        if (normA <= 1e-12 || normB <= 1e-12) {
            return 0.0;
        }
        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }
}
