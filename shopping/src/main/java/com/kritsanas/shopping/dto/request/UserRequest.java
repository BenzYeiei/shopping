package com.kritsanas.shopping.dto.request;

import lombok.Data;

@Data
public class UserRequest {

    private String username;
    private String password;
    private String email;
    private Long roleId;
}
