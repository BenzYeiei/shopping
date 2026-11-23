package com.kritsanas.shopping.model.category;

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
@Table(name = "category")
public class Category extends BaseModel {

    @Column(name = "name")
    private String name;
}
