package com.kritsanas.shopping.model.supplier;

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
@Table(name = "suppliers")
public class Supplier extends BaseModel {

    @Column(name = "code", unique = true, nullable = false, length = 20)
    private String code;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "contact")
    private String contact;

    @Column(name = "address", columnDefinition = "TEXT")
    private String address;

    @Column(name = "tax_id", length = 13)
    private String taxId;

    @Column(name = "payment_terms", length = 50)
    private String paymentTerms;
}
