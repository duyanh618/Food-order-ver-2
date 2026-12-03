package com.foodplatform.order.dto;

import com.foodplatform.order.entity.OrderStatus;
import com.foodplatform.order.entity.PaymentStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class UpdateOrderStatusRequest {

    @NotNull(message = "Trạng thái đơn hàng mới (status) không được để trống")
    private OrderStatus status;

    private PaymentStatus paymentStatus;

    @Size(max = 500, message = "Lý do hủy tối đa 500 ký tự")
    private String cancelReason;

    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }

    public PaymentStatus getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(PaymentStatus paymentStatus) { this.paymentStatus = paymentStatus; }

    public String getCancelReason() { return cancelReason; }
    public void setCancelReason(String cancelReason) { this.cancelReason = cancelReason; }
}
