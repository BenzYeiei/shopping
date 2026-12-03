package com.kritsanas.shopping.dto.request;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class OrderDetailRequest {
    private Long orderId;
    private Long productId;
    private Integer quantity;
    private BigDecimal unitPrice;
    private BigDecimal subtotal;
}
