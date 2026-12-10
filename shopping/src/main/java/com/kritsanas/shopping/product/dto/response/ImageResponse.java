package com.kritsanas.shopping.product.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ImageResponse {
    private Long id;
    private String filename;
    private String contentType;
    private Integer width;
    private Integer height;
    private String url;
}
