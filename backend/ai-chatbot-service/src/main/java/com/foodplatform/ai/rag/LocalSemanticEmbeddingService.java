package com.foodplatform.ai.rag;

import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Deterministic Vietnamese-aware semantic + lexical feature hashing embedding generator.
 * Produces L2-normalized dense vectors of fixed dimension (default 384) without external API calls.
 */
@ApplicationScoped
public class LocalSemanticEmbeddingService {

    private static final Pattern DIACRITICS = Pattern.compile("\\p{InCombiningDiacriticalMarks}+");
    private static final Pattern NON_WORD = Pattern.compile("[^\\p{L}\\p{Nd}]+");

    @ConfigProperty(name = "app.ai.rag.embedding-dimension", defaultValue = "384")
    int dimension;

    public float[] embed(String text) {
        float[] vec = new float[dimension];
        if (text == null || text.isBlank()) {
            return vec;
        }

        String lower = text.toLowerCase(Locale.ROOT).trim();
        String unaccented = stripVietnameseAccents(lower);

        List<String> tokens = tokenize(lower);
        List<String> asciiTokens = tokenize(unaccented);

        for (String tok : tokens) {
            if (tok.length() >= 2) {
                addFeature(vec, "w:" + tok, 1.5f);
            }
        }
        for (String tok : asciiTokens) {
            if (tok.length() >= 2) {
                addFeature(vec, "a:" + tok, 1.2f);
            }
        }

        for (int i = 0; i < asciiTokens.size() - 1; i++) {
            String bi = asciiTokens.get(i) + "_" + asciiTokens.get(i + 1);
            addFeature(vec, "bi:" + bi, 2.0f);
        }

        String compact = unaccented.replaceAll("\\s+", " ");
        for (int i = 0; i <= compact.length() - 3; i++) {
            addFeature(vec, "c3:" + compact.substring(i, i + 3), 0.35f);
        }

        addCulinaryConceptFeatures(vec, unaccented);

        return l2Normalize(vec);
    }

    private void addCulinaryConceptFeatures(float[] vec, String asciiText) {
        if (containsAny(asciiText, "cay", "sa te", "ot", "tieu", "kim chi", "cap do")) {
            addFeature(vec, "concept:spicy", 2.4f);
        }
        if (containsAny(asciiText, "khong cay", "thanh dam", "nhe bung", "chay", "rau")) {
            addFeature(vec, "concept:mild_healthy", 2.2f);
        }
        if (containsAny(asciiText, "an toi", "bua toi", "com", "bun", "pho", "mi", "lau", "nuong", "no bung")) {
            addFeature(vec, "concept:dinner_main", 2.0f);
        }
        if (containsAny(asciiText, "an sang", "bua sang", "banh mi", "xoi", "pho", "bun")) {
            addFeature(vec, "concept:breakfast", 1.8f);
        }
        if (containsAny(asciiText, "an vat", "ga ran", "khoai tay", "xuc xich", "nem chua", "banh trang")) {
            addFeature(vec, "concept:snack", 2.2f);
        }
        if (containsAny(asciiText, "do uong", "nuoc", "tra sua", "tra dao", "ca phe", "sinh to", "nuoc ep", "giai khat")) {
            addFeature(vec, "concept:drink", 2.4f);
        }
        if (containsAny(asciiText, "trang mieng", "che", "banh flan", "kem", "ngot")) {
            addFeature(vec, "concept:dessert", 2.2f);
        }
        if (containsAny(asciiText, "hai san", "tom", "muc", "cua", "ca")) {
            addFeature(vec, "concept:seafood", 2.2f);
        }
        if (containsAny(asciiText, "bo", "thit bo", "bap bo", "gau")) {
            addFeature(vec, "concept:beef", 2.0f);
        }
        if (containsAny(asciiText, "ga", "thit ga", "canh ga", "dui ga")) {
            addFeature(vec, "concept:chicken", 2.0f);
        }
    }

    private boolean containsAny(String haystack, String... needles) {
        for (String n : needles) {
            if (haystack.contains(n)) {
                return true;
            }
        }
        return false;
    }

    private void addFeature(float[] vec, String featureKey, float weight) {
        int h1 = featureKey.hashCode();
        int idx = Math.floorMod(h1, dimension);
        float sign = ((h1 >>> 16) & 1) == 0 ? 1.0f : -1.0f;
        vec[idx] += sign * weight;
    }

    private List<String> tokenize(String text) {
        String[] raw = NON_WORD.split(text);
        List<String> out = new ArrayList<>(raw.length);
        for (String r : raw) {
            if (!r.isEmpty()) {
                out.add(r);
            }
        }
        return out;
    }

    public static String stripVietnameseAccents(String input) {
        if (input == null) {
            return "";
        }
        String normalized = Normalizer.normalize(input, Normalizer.Form.NFD);
        String noMarks = DIACRITICS.matcher(normalized).replaceAll("");
        return noMarks.replace('đ', 'd').replace('Đ', 'D');
    }

    public static float[] l2Normalize(float[] vec) {
        double sumSq = 0.0;
        for (float v : vec) {
            sumSq += (double) v * v;
        }
        if (sumSq <= 1e-12) {
            return vec;
        }
        float norm = (float) Math.sqrt(sumSq);
        float[] out = new float[vec.length];
        for (int i = 0; i < vec.length; i++) {
            out[i] = vec[i] / norm;
        }
        return out;
    }
}
