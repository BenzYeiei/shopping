package com.kritsanas.shopping.purchase.dto.response;

import com.kritsanas.shopping.product.dto.response.ProductResponse;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ReceivePoItemResponse {
    private Long id;
    private ProductResponse product;
    private Integer quantityReceived;
}
