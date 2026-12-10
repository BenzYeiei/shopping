package com.kritsanas.shopping.order.jpa;

import com.kritsanas.shopping.model.order.Order;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {
    Optional<Order> findByCode(String code);
    boolean existsByCode(String code);
}
