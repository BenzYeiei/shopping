package com.kritsanas.shopping.purchase.jpa;

import com.kritsanas.shopping.model.purchase.ReceivePo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReceivePoRepository extends JpaRepository<ReceivePo, Long> {
    List<ReceivePo> findByPurchaseOrderIdOrderByCreatedDateDesc(Long purchaseOrderId);
    boolean existsByCode(String code);
}
