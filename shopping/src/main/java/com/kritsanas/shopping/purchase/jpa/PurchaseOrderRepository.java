package com.kritsanas.shopping.purchase.jpa;

import com.kritsanas.shopping.model.purchase.PurchaseOrder;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, Long> {
    Optional<PurchaseOrder> findByCode(String code);
    boolean existsByCode(String code);
}
