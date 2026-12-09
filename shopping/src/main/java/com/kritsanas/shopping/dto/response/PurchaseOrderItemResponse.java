package com.kritsanas.shopping.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class PurchaseOrderItemResponse {
    private Long id;
    private ProductResponse product;
    private Integer orderedQuantity;
    private Integer receivedQuantity;
    private BigDecimal unitCost;
    private BigDecimal subtotal;
    private Boolean activeFlag;
}
