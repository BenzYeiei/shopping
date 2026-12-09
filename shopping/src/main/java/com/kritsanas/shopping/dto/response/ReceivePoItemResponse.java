package com.kritsanas.shopping.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ReceivePoItemResponse {
    private Long id;
    private ProductResponse product;
    private Integer quantityReceived;
}
