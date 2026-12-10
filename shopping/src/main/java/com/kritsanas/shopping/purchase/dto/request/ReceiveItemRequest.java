package com.kritsanas.shopping.purchase.dto.request;

import lombok.Data;

@Data
public class ReceiveItemRequest {
    private Long itemId;
    private Integer quantityReceived;
}
