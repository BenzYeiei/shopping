package com.kritsanas.shopping.supplier.dto.request;

import lombok.Data;

@Data
public class SupplierRequest {
    private String code;
    private String name;
    private String contact;
    private String address;
    private String taxId;
    private String paymentTerms;
}
