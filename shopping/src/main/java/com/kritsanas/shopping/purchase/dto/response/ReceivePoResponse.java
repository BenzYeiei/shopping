package com.kritsanas.shopping.purchase.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class ReceivePoResponse {
    private Long id;
    private String code;
    private LocalDateTime receivedDate;
    private String receivedByUsername;
    private String notes;
    private List<ReceivePoItemResponse> items;
}
