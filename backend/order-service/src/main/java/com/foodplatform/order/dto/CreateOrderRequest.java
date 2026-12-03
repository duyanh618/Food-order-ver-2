package com.foodplatform.order.dto;

import com.foodplatform.order.entity.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public class CreateOrderRequest {

    @NotBlank(message = "Tên người nhận hàng không được để trống")
    @Size(max = 150, message = "Tên người nhận tối đa 150 ký tự")
    private String customerName;

    @NotBlank(message = "Số điện thoại nhận hàng không được để trống")
    @Size(max = 30, message = "Số điện thoại tối đa 30 ký tự")
    private String customerPhone;

    @NotBlank(message = "Địa chỉ giao hàng không được để trống")
    @Size(max = 500, message = "Địa chỉ giao hàng tối đa 500 ký tự")
    private String deliveryAddress;

    private PaymentMethod paymentMethod = PaymentMethod.COD;

    @Size(max = 1000, message = "Ghi chú đơn hàng tối đa 1000 ký tự")
    private String note;

    @NotEmpty(message = "Giỏ hàng không được trống")
    @Valid
    private List<CreateOrderItemRequest> items;

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public String getCustomerPhone() { return customerPhone; }
    public void setCustomerPhone(String customerPhone) { this.customerPhone = customerPhone; }

    public String getDeliveryAddress() { return deliveryAddress; }
    public void setDeliveryAddress(String deliveryAddress) { this.deliveryAddress = deliveryAddress; }

    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(PaymentMethod paymentMethod) { this.paymentMethod = paymentMethod; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }

    public List<CreateOrderItemRequest> getItems() { return items; }
    public void setItems(List<CreateOrderItemRequest> items) { this.items = items; }
}
