package com.kritsanas.shopping.purchase.dto.response;

import com.kritsanas.shopping.lookup.dto.response.LookupStatusResponse;
import com.kritsanas.shopping.supplier.dto.response.SupplierResponse;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
public class PurchaseOrderResponse {
    private Long id;
    private String code;
    private LookupStatusResponse status;
    private SupplierResponse supplier;
    private BigDecimal totalAmount;
    private Integer totalQuantity;
    private List<PurchaseOrderItemResponse> items;
    private Boolean activeFlag;
}
