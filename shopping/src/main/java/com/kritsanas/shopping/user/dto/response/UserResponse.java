package com.kritsanas.shopping.user.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class UserResponse {

    private Long id;
    private String keycloakId;
    private String username;
    private String email;
}
