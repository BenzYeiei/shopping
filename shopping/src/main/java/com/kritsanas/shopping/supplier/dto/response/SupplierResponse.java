package com.kritsanas.shopping.supplier.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class SupplierResponse {
    private Long id;
    private String code;
    private String name;
    private String contact;
    private String address;
    private String taxId;
    private String paymentTerms;
    private Boolean activeFlag;
}
