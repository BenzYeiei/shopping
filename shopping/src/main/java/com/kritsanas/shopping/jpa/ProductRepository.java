package com.kritsanas.shopping.jpa;

import com.kritsanas.shopping.model.product.Product;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {
}
