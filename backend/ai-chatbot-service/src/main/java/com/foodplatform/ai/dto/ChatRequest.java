package com.foodplatform.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public class ChatRequest {

    @NotBlank(message = "Nội dung câu hỏi (message) không được để trống")
    @Size(max = 1000, message = "Câu hỏi tối đa 1000 ký tự")
    private String message;

    @Size(max = 64, message = "sessionId tối đa 64 ký tự")
    private String sessionId;

    @Positive(message = "Ngân sách tối đa (maxPrice) phải lớn hơn 0")
    private BigDecimal maxPrice;

    private Long categoryId;

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }

    public BigDecimal getMaxPrice() { return maxPrice; }
    public void setMaxPrice(BigDecimal maxPrice) { this.maxPrice = maxPrice; }

    public Long getCategoryId() { return categoryId; }
    public void setCategoryId(Long categoryId) { this.categoryId = categoryId; }
}
