package com.foodplatform.order.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class CreateOrderItemRequest {

    @NotNull(message = "Mã sản phẩm (productId) không được để trống")
    private Long productId;

    @NotNull(message = "Số lượng (quantity) không được để trống")
    @Min(value = 1, message = "Số lượng mỗi món tối thiểu là 1")
    @Max(value = 50, message = "Số lượng mỗi món tối đa là 50")
    private Integer quantity;

    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }

    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
}
