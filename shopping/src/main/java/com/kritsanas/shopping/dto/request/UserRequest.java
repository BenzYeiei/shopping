package com.kritsanas.shopping.dto.request;

import lombok.Data;

@Data
public class UserRequest {

    private String username;
    private String email;
    private String roleName;
    private String temporaryPassword;
}
