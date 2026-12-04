package com.kritsanas.shopping.model.user;

import com.kritsanas.shopping.model.common.BaseModel;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@Entity
@Table(name = "users")
public class User extends BaseModel {

    @Column(name = "keycloak_id", unique = true)
    private String keycloakId;

    @Column(name = "username")
    private String username;

    @Column(name = "email")
    private String email;
}
