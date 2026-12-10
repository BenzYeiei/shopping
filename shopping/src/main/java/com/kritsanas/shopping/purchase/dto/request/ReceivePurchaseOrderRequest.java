package com.kritsanas.shopping.purchase.dto.request;

import lombok.Data;

import java.util.List;

@Data
public class ReceivePurchaseOrderRequest {
    private String notes;
    private List<ReceiveItemRequest> items;
}
