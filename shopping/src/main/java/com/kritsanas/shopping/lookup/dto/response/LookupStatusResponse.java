package com.kritsanas.shopping.lookup.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class LookupStatusResponse {
    private Long id;
    private String code;
    private String name;
    private Integer sortOrder;
}
