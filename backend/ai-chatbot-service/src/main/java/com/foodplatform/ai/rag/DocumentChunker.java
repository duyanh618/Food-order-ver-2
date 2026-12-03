package com.foodplatform.ai.rag;

import com.foodplatform.ai.client.ProductKnowledgeItemDto;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@ApplicationScoped
public class DocumentChunker {

    @ConfigProperty(name = "app.ai.rag.chunk-size", defaultValue = "420")
    int chunkSize;

    @ConfigProperty(name = "app.ai.rag.chunk-overlap", defaultValue = "60")
    int chunkOverlap;

    public List<String> buildAndChunkProduct(ProductKnowledgeItemDto item) {
        NumberFormat vndFormat = NumberFormat.getInstance(Locale.of("vi", "VN"));
        String priceFormatted = item.getPrice() != null
                ? vndFormat.format(item.getPrice()) + " VNĐ"
                : "Liên hệ";

        String priceTag = classifyPriceTier(item.getPrice());
        String featuredTag = Boolean.TRUE.equals(item.getFeatured()) ? "Món nổi bật bán chạy. " : "";

        String header = String.format(
                "Món ăn: %s (Mã SP: %d). Danh mục: %s. Giá bán: %s (%s). %s",
                item.getName(),
                item.getProductId(),
                item.getCategoryName() != null ? item.getCategoryName() : "Khác",
                priceFormatted,
                priceTag,
                featuredTag
        );

        String baseBody = (item.getDocumentText() != null && !item.getDocumentText().isBlank())
                ? item.getDocumentText().trim()
                : (header + (item.getDescription() != null ? item.getDescription().trim() : ""));

        if (baseBody.length() <= chunkSize) {
            return List.of(baseBody);
        }

        List<String> chunks = new ArrayList<>();
        int step = Math.max(chunkSize - chunkOverlap, 80);
        int start = 0;
        while (start < baseBody.length()) {
            int end = Math.min(start + chunkSize, baseBody.length());
            String slice = baseBody.substring(start, end).trim();
            if (!slice.isEmpty()) {
                if (start > 0 && !slice.startsWith("Món ăn:")) {
                    slice = header + "Chi tiết: " + slice;
                }
                chunks.add(slice);
            }
            if (end >= baseBody.length()) {
                break;
            }
            start += step;
        }
        return chunks;
    }

    private String classifyPriceTier(BigDecimal price) {
        if (price == null) {
            return "giá tiêu chuẩn";
        }
        if (price.compareTo(new BigDecimal("50000")) <= 0) {
            return "tiết kiệm dưới 50.000đ";
        }
        if (price.compareTo(new BigDecimal("100000")) <= 0) {
            return "tầm trung dưới 100.000đ";
        }
        return "cao cấp trên 100.000đ";
    }
}
