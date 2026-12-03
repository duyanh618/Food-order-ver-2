package com.foodplatform.ai.rag;

import com.foodplatform.ai.client.LlmApiClient;
import com.foodplatform.ai.client.OpenAiDtos;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.logging.Logger;

import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class EmbeddingService {

    private static final Logger LOG = Logger.getLogger(EmbeddingService.class);

    @Inject
    @RestClient
    LlmApiClient llmApiClient;

    @Inject
    LocalSemanticEmbeddingService localEmbeddingService;

    @ConfigProperty(name = "app.ai.llm.provider", defaultValue = "openai")
    String provider;

    @ConfigProperty(name = "app.ai.llm.api-key")
    Optional<String> apiKey;

    @ConfigProperty(name = "app.ai.llm.embedding-model", defaultValue = "text-embedding-3-small")
    String embeddingModel;

    @ConfigProperty(name = "app.ai.llm.fallback-to-local-on-error", defaultValue = "true")
    boolean fallbackToLocalOnError;

    @ConfigProperty(name = "app.ai.rag.embedding-dimension", defaultValue = "384")
    int dimension;

    public boolean isExternalEnabled() {
        if (!"openai".equalsIgnoreCase(provider)) {
            return false;
        }
        if (apiKey.isEmpty()) {
            return false;
        }
        String key = apiKey.get().trim();
        return !key.isEmpty() && !"your-api-key-here".equalsIgnoreCase(key);
    }

    public String getActiveEmbeddingMode() {
        return isExternalEnabled() ? "openai:" + embeddingModel : "local-semantic-384d";
    }

    public float[] embed(String text) {
        if (!isExternalEnabled()) {
            return localEmbeddingService.embed(text);
        }
        try {
            String authHeader = "Bearer " + apiKey.get().trim();
            OpenAiDtos.EmbeddingRequest req = new OpenAiDtos.EmbeddingRequest(embeddingModel, text, dimension);
            OpenAiDtos.EmbeddingResponse res = llmApiClient.createEmbedding(authHeader, req);
            if (res != null && res.data != null && !res.data.isEmpty() && res.data.get(0).embedding != null) {
                List<Double> raw = res.data.get(0).embedding;
                float[] vec = new float[dimension];
                int limit = Math.min(raw.size(), dimension);
                for (int i = 0; i < limit; i++) {
                    vec[i] = raw.get(i).floatValue();
                }
                return LocalSemanticEmbeddingService.l2Normalize(vec);
            }
            throw new IllegalStateException("Empty embedding response from provider");
        } catch (Exception e) {
            LOG.warnf("External embedding call failed (%s); fallbackToLocal=%b", e.getMessage(), fallbackToLocalOnError);
            if (fallbackToLocalOnError) {
                return localEmbeddingService.embed(text);
            }
            throw new RuntimeException("Không thể tạo embedding từ LLM provider", e);
        }
    }
}
