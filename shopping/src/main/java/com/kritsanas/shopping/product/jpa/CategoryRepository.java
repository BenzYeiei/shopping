package com.kritsanas.shopping.product.jpa;

import com.kritsanas.shopping.model.category.Category;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, Long> {
}
