package com.foodplatform.ai.rag;

import jakarta.enterprise.context.ApplicationScoped;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extracts explicit budget constraints from Vietnamese user questions,
 * e.g. "dưới 100.000 đồng", "dưới 100k", "tầm 80 nghìn", "không quá 150000đ".
 */
@ApplicationScoped
public class QueryConstraintExtractor {

    private static final Pattern MAX_PRICE_PATTERN = Pattern.compile(
            "(?:duoi|khong qua|toi da|tam|khoang|re hon|<=|<)\\s*([0-9]+(?:[.,][0-9]{3})*)\\s*(k|nghin|ngan|dong|vnd|d)?",
            Pattern.CASE_INSENSITIVE
    );

    public BigDecimal extractMaxPrice(String userMessage, BigDecimal explicitMaxPrice) {
        if (explicitMaxPrice != null) {
            return explicitMaxPrice;
        }
        if (userMessage == null || userMessage.isBlank()) {
            return null;
        }
        String ascii = LocalSemanticEmbeddingService.stripVietnameseAccents(userMessage)
                .toLowerCase(Locale.ROOT);
        Matcher m = MAX_PRICE_PATTERN.matcher(ascii);
        if (m.find()) {
            String numRaw = m.group(1).replace(".", "").replace(",", "");
            String unit = m.group(2) != null ? m.group(2).toLowerCase(Locale.ROOT) : "";
            try {
                long value = Long.parseLong(numRaw);
                if (unit.equals("k") || unit.equals("nghin") || unit.equals("ngan")) {
                    value = value * 1000L;
                } else if (value < 1000L) {
                    value = value * 1000L;
                }
                if (value > 0) {
                    return BigDecimal.valueOf(value);
                }
            } catch (NumberFormatException ignored) {
            }
        }
        return null;
    }
}
