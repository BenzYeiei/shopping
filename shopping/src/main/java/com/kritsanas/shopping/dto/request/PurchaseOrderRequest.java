package com.kritsanas.shopping.dto.request;

import lombok.Data;

import java.util.List;

@Data
public class PurchaseOrderRequest {
    private Long supplierId;
    private List<PurchaseOrderItemRequest> items;
}
