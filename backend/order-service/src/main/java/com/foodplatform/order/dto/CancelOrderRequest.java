package com.foodplatform.order.dto;

import jakarta.validation.constraints.Size;

public class CancelOrderRequest {

    @Size(max = 500, message = "Lý do hủy tối đa 500 ký tự")
    private String reason;

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
