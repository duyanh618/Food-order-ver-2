package com.foodplatform.ai.dto;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

public class ChatResponse {
    private String sessionId;
    private String answer;
    private List<RecommendedProductDto> sources;
    private boolean grounded;
    private String providerMode;
    private OffsetDateTime timestamp;

    public ChatResponse() {
        this.timestamp = OffsetDateTime.now(ZoneOffset.UTC);
    }

    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }

    public String getAnswer() { return answer; }
    public void setAnswer(String answer) { this.answer = answer; }

    public List<RecommendedProductDto> getSources() { return sources; }
    public void setSources(List<RecommendedProductDto> sources) { this.sources = sources; }

    public boolean isGrounded() { return grounded; }
    public void setGrounded(boolean grounded) { this.grounded = grounded; }

    public String getProviderMode() { return providerMode; }
    public void setProviderMode(String providerMode) { this.providerMode = providerMode; }

    public OffsetDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(OffsetDateTime timestamp) { this.timestamp = timestamp; }
}
