package com.kritsanas.shopping.model.purchase;

import com.kritsanas.shopping.model.common.BaseModel;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.util.List;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@Entity
@Table(name = "receive_po")
public class ReceivePo extends BaseModel {

    @Column(name = "code", unique = true, nullable = false, length = 11)
    private String code;

    @Column(name = "notes")
    private String notes;

    @ManyToOne
    @JoinColumn(name = "purchase_order_id", nullable = false)
    private PurchaseOrder purchaseOrder;

    @OneToMany(mappedBy = "receivePo")
    private List<ReceivePoItem> items;
}
