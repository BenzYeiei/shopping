package com.kritsanas.shopping.service;

import com.kritsanas.shopping.dto.request.ProductRequest;
import com.kritsanas.shopping.dto.response.CategoryResponse;
import com.kritsanas.shopping.dto.response.ProductResponse;
import com.kritsanas.shopping.jpa.CategoryRepository;
import com.kritsanas.shopping.jpa.ProductRepository;
import com.kritsanas.shopping.jpa.UserRepository;
import com.kritsanas.shopping.model.category.Category;
import com.kritsanas.shopping.model.product.Product;
import com.kritsanas.shopping.service.tool.CreateTool;
import com.kritsanas.shopping.service.tool.UpdateTool;
import com.kritsanas.shopping.service.tool.DeleteTool;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductService {

    private static final String CODE_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789_-";
    private static final int CODE_LENGTH = 11;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final CreateTool createTool;
    private final UpdateTool updateTool;
    private final DeleteTool deleteTool;

    public List<ProductResponse> readAll() {
        boolean admin = isAdmin();
        return productRepository.findAll().stream()
                .filter(p -> admin || Boolean.TRUE.equals(p.getActiveFlag()))
                .map(this::toResponse)
                .toList();
    }

    public ProductResponse readOne(String code) {
        Product product = productRepository.findByCode(code)
                .orElseThrow(() -> new RuntimeException("Product not found: " + code));
        if (!Boolean.TRUE.equals(product.getActiveFlag()) && !isAdmin()) {
            throw new RuntimeException("Product not found: " + code);
        }
        return toResponse(product);
    }

    public void create(ProductRequest request) {
        Product product = toModel(request);
        createTool.stamp(product);
        productRepository.save(product);
    }

    public void update(Long id, ProductRequest request) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Product not found: " + id));
        product.setName(request.getName());
        product.setDescription(request.getDescription());
        product.setPrice(request.getPrice());
        product.setStock(request.getStock());
        product.setImageUrl(request.getImageUrl());
        product.setCategory(findCategory(request.getCategoryId()));
        updateTool.stamp(product);
        productRepository.save(product);
    }

    public void delete(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Product not found: " + id));
        deleteTool.stamp(product);
        productRepository.save(product);
    }

    private Product toModel(ProductRequest request) {
        return Product.builder()
                .code(generateCode())
                .name(request.getName())
                .description(request.getDescription())
                .price(request.getPrice())
                .stock(request.getStock())
                .imageUrl(request.getImageUrl())
                .category(findCategory(request.getCategoryId()))
                .build();
    }

    private String generateCode() {
        String code;
        do {
            StringBuilder sb = new StringBuilder(CODE_LENGTH);
            for (int i = 0; i < CODE_LENGTH; i++) {
                sb.append(CODE_CHARS.charAt(RANDOM.nextInt(CODE_CHARS.length())));
            }
            code = sb.toString();
        } while (productRepository.existsByCode(code));
        return code;
    }

    public void setActive(Long id, Boolean active) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Product not found: " + id));
        product.setActiveFlag(active);
        updateTool.stamp(product);
        productRepository.save(product);
    }

    private ProductResponse toResponse(Product product) {
        return ProductResponse.builder()
                .id(product.getId())
                .code(product.getCode())
                .name(product.getName())
                .description(product.getDescription())
                .price(product.getPrice())
                .stock(product.getStock())
                .imageUrl(product.getImageUrl())
                .category(product.getCategory() != null ? toCategoryResponse(product.getCategory()) : null)
                .activeFlag(product.getActiveFlag())
                .build();
    }

    private CategoryResponse toCategoryResponse(Category category) {
        return CategoryResponse.builder()
                .id(category.getId())
                .name(category.getName())
                .build();
    }

    private Category findCategory(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new RuntimeException("Category not found: " + categoryId));
    }

    private boolean isAdmin() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return false;
        return userRepository.findByUsername(auth.getName())
                .map(u -> u.getRole() != null && (u.getRole().getId() == 1L || u.getRole().getId() == 2L))
                .orElse(false);
    }
}
