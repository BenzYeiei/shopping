package com.kritsanas.shopping.model.purchase;

import com.kritsanas.shopping.model.common.BaseModel;
import com.kritsanas.shopping.model.lookup.LookupStatusMaster;
import com.kritsanas.shopping.model.supplier.Supplier;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@SuperBuilder
@NoArgsConstructor
@Entity
@Table(name = "purchase_orders")
public class PurchaseOrder extends BaseModel {

    @Column(name = "code", unique = true, nullable = false, length = 11)
    private String code;

    @ManyToOne
    @JoinColumn(name = "status_id")
    private LookupStatusMaster status;

    @ManyToOne
    @JoinColumn(name = "supplier_id")
    private Supplier supplier;

    @Column(name = "total_amount")
    private BigDecimal totalAmount;

    @Column(name = "total_quantity")
    private Integer totalQuantity;

    @OneToMany(mappedBy = "purchaseOrder")
    private List<PurchaseOrderItem> items;
}
