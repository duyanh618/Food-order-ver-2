package com.foodplatform.ai.dto;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

public class ReindexResponse {
    private int totalProductsFetched;
    private int totalChunksIndexed;
    private int embeddingDimension;
    private String embeddingMode;
    private long durationMs;
    private OffsetDateTime indexedAt;

    public ReindexResponse() {
        this.indexedAt = OffsetDateTime.now(ZoneOffset.UTC);
    }

    public int getTotalProductsFetched() { return totalProductsFetched; }
    public void setTotalProductsFetched(int totalProductsFetched) { this.totalProductsFetched = totalProductsFetched; }

    public int getTotalChunksIndexed() { return totalChunksIndexed; }
    public void setTotalChunksIndexed(int totalChunksIndexed) { this.totalChunksIndexed = totalChunksIndexed; }

    public int getEmbeddingDimension() { return embeddingDimension; }
    public void setEmbeddingDimension(int embeddingDimension) { this.embeddingDimension = embeddingDimension; }

    public String getEmbeddingMode() { return embeddingMode; }
    public void setEmbeddingMode(String embeddingMode) { this.embeddingMode = embeddingMode; }

    public long getDurationMs() { return durationMs; }
    public void setDurationMs(long durationMs) { this.durationMs = durationMs; }

    public OffsetDateTime getIndexedAt() { return indexedAt; }
    public void setIndexedAt(OffsetDateTime indexedAt) { this.indexedAt = indexedAt; }
}
