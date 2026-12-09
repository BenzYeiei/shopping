package com.kritsanas.shopping.model.purchase;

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
@Table(name = "receive_po_items")
public class ReceivePoItem extends BaseModel {

    @Column(name = "quantity_received", nullable = false)
    private Integer quantityReceived;

    @ManyToOne
    @JoinColumn(name = "receive_po_id", nullable = false)
    private ReceivePo receivePo;

    @ManyToOne
    @JoinColumn(name = "purchase_order_item_id", nullable = false)
    private PurchaseOrderItem purchaseOrderItem;
}
