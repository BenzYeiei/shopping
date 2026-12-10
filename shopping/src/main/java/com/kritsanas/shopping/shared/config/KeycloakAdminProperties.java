package com.kritsanas.shopping.shared.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "keycloak.admin")
public class KeycloakAdminProperties {
    private String url;
    private String realm;
    private String clientId;
    private String username;
    private String password;
}
