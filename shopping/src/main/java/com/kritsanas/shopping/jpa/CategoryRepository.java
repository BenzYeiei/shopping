package com.kritsanas.shopping.jpa;

import com.kritsanas.shopping.model.category.Category;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, Long> {
}
