package com.kritsanas.shopping.purchase.dto.request;

import lombok.Data;

import java.util.List;

@Data
public class PurchaseOrderRequest {
    private Long supplierId;
    private List<PurchaseOrderItemRequest> items;
}
