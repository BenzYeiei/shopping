package com.kritsanas.shopping.purchase.dto.request;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class PurchaseOrderItemRequest {
    private Long productId;
    private Integer orderedQuantity;
    private BigDecimal unitCost;
}
