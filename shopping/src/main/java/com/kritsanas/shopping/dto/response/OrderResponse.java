package com.kritsanas.shopping.dto.response;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class OrderResponse {
    private Long id;
    private String code;
    private BigDecimal totalAmount;
    private Integer totalQuantity;
    private Long userId;
    private String username;
    private List<OrderDetailResponse> items;
    private LookupStatusResponse status;
    private Boolean activeFlag;
}
