package com.kritsanas.shopping.product.jpa;

import com.kritsanas.shopping.model.product.Product;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {
    java.util.Optional<Product> findByCode(String code);
    boolean existsByCode(String code);
}
