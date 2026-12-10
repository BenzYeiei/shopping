package com.kritsanas.shopping.purchase.jpa;

import com.kritsanas.shopping.model.purchase.ReceivePoItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReceivePoItemRepository extends JpaRepository<ReceivePoItem, Long> {
    List<ReceivePoItem> findByReceivePoId(Long receivePoId);
}
