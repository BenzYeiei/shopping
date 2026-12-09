package com.kritsanas.shopping.model.order;

import com.kritsanas.shopping.model.common.BaseModel;
import com.kritsanas.shopping.model.lookup.LookupStatusMaster;
import com.kritsanas.shopping.model.user.User;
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
@Table(name = "orders")
public class Order extends BaseModel {

    @Column(name = "code", unique = true, nullable = false, length = 11)
    private String code;

    @ManyToOne
    @JoinColumn(name = "status_id")
    private LookupStatusMaster status;

    @Column(name = "total_amount")
    private BigDecimal totalAmount;

    @Column(name = "total_quantity")
    private Integer totalQuantity;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    @OneToMany(mappedBy = "order")
    private List<OrderDetail> items;
}
