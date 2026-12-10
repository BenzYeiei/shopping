package com.kritsanas.shopping.product.jpa;

import com.kritsanas.shopping.model.product.Product;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class ProductRepositoryTest {

    @Autowired
    private TestEntityManager em;

    @Autowired
    private ProductRepository productRepository;

    // --- findByCode ---

    @Test
    void findByCode_returnsProduct_whenCodeExists() {
        Product product = new Product();
        product.setCode("TESTCODE123");
        em.persist(product);
        em.flush();

        Optional<Product> result = productRepository.findByCode("TESTCODE123");

        assertThat(result).isPresent();
        assertThat(result.get().getCode()).isEqualTo("TESTCODE123");
    }

    @Test
    void findByCode_returnsEmpty_whenCodeNotFound() {
        Optional<Product> result = productRepository.findByCode("NOTEXIST123");

        assertThat(result).isEmpty();
    }

    // --- existsByCode ---

    @Test
    void existsByCode_returnsTrue_whenCodeExists() {
        Product product = new Product();
        product.setCode("EXISTCODE11");
        em.persist(product);
        em.flush();

        assertThat(productRepository.existsByCode("EXISTCODE11")).isTrue();
    }

    @Test
    void existsByCode_returnsFalse_whenCodeNotFound() {
        assertThat(productRepository.existsByCode("MISSING1234")).isFalse();
    }
}
