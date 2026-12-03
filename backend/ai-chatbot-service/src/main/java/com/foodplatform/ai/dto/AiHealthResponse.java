package com.foodplatform.ai.dto;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

public class AiHealthResponse {
    private String status;
    private String service;
    private String vectorStore;
    private long indexedChunksCount;
    private long indexedProductsCount;
    private String llmProvider;
    private boolean externalApiKeyConfigured;
    private OffsetDateTime timestamp;

    public AiHealthResponse() {
        this.timestamp = OffsetDateTime.now(ZoneOffset.UTC);
    }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getService() { return service; }
    public void setService(String service) { this.service = service; }

    public String getVectorStore() { return vectorStore; }
    public void setVectorStore(String vectorStore) { this.vectorStore = vectorStore; }

    public long getIndexedChunksCount() { return indexedChunksCount; }
    public void setIndexedChunksCount(long indexedChunksCount) { this.indexedChunksCount = indexedChunksCount; }

    public long getIndexedProductsCount() { return indexedProductsCount; }
    public void setIndexedProductsCount(long indexedProductsCount) { this.indexedProductsCount = indexedProductsCount; }

    public String getLlmProvider() { return llmProvider; }
    public void setLlmProvider(String llmProvider) { this.llmProvider = llmProvider; }

    public boolean isExternalApiKeyConfigured() { return externalApiKeyConfigured; }
    public void setExternalApiKeyConfigured(boolean externalApiKeyConfigured) { this.externalApiKeyConfigured = externalApiKeyConfigured; }

    public OffsetDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(OffsetDateTime timestamp) { this.timestamp = timestamp; }
}
