package com.kritsanas.shopping.order.dto.response;

import com.kritsanas.shopping.product.dto.response.ProductResponse;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class OrderDetailResponse {
    private Long id;
    private Integer quantity;
    private BigDecimal unitPrice;
    private BigDecimal subtotal;
    private ProductResponse product;
    private Boolean activeFlag;
}
