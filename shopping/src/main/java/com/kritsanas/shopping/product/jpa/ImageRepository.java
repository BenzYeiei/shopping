package com.kritsanas.shopping.product.jpa;

import com.kritsanas.shopping.model.image.Image;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ImageRepository extends JpaRepository<Image, Long> {
}
