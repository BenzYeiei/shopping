package com.kritsanas.shopping.model.role;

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
@Table(name = "roles")
public class Role extends BaseModel {

    @Column(name = "name")
    private String name;

    @Column(name = "description")
    private String description;
}
