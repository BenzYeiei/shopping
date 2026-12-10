package com.kritsanas.shopping.product.service;

import com.kritsanas.shopping.product.dto.request.ProductRequest;
import com.kritsanas.shopping.product.dto.response.ProductResponse;
import com.kritsanas.shopping.product.jpa.CategoryRepository;
import com.kritsanas.shopping.product.jpa.ProductRepository;
import com.kritsanas.shopping.model.category.Category;
import com.kritsanas.shopping.model.product.Product;
import com.kritsanas.shopping.shared.service.tool.CreateTool;
import com.kritsanas.shopping.shared.service.tool.DeleteTool;
import com.kritsanas.shopping.shared.service.tool.UpdateTool;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock private ProductRepository productRepository;
    @Mock private CategoryRepository categoryRepository;
    @Mock private CreateTool createTool;
    @Mock private UpdateTool updateTool;
    @Mock private DeleteTool deleteTool;

    @InjectMocks
    private ProductService productService;

    // --- readAll ---

    @Test
    void readAll_returnsEmptyList_whenNoProducts() {
        when(productRepository.findAll()).thenReturn(List.of());

        assertThat(productService.readAll()).isEmpty();
    }

    @Test
    void readAll_returnsMappedResponses() {
        Product p = product(1L, "ABCDE123456", "Widget");
        p.setActiveFlag(true);
        when(productRepository.findAll()).thenReturn(List.of(p));

        List<ProductResponse> result = productService.readAll();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(1L);
        assertThat(result.get(0).getCode()).isEqualTo("ABCDE123456");
        assertThat(result.get(0).getName()).isEqualTo("Widget");
        assertThat(result.get(0).getActiveFlag()).isTrue();
        assertThat(result.get(0).getCategory()).isNull();
    }

    @Test
    void readAll_mapsCategory_whenPresent() {
        Category cat = category(10L, "Electronics");
        Product p = product(2L, "PHONECODE11", "Phone");
        p.setCategory(cat);
        when(productRepository.findAll()).thenReturn(List.of(p));

        ProductResponse result = productService.readAll().get(0);

        assertThat(result.getCategory()).isNotNull();
        assertThat(result.getCategory().getId()).isEqualTo(10L);
        assertThat(result.getCategory().getName()).isEqualTo("Electronics");
    }

    // --- readOne ---

    @Test
    void readOne_returnsResponse_whenFound() {
        when(productRepository.findByCode("TESTCODE123")).thenReturn(Optional.of(product(3L, "TESTCODE123", "Test")));

        ProductResponse result = productService.readOne("TESTCODE123");

        assertThat(result.getId()).isEqualTo(3L);
        assertThat(result.getCode()).isEqualTo("TESTCODE123");
    }

    @Test
    void readOne_throwsException_whenNotFound() {
        when(productRepository.findByCode("NOTEXIST123")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.readOne("NOTEXIST123"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("NOTEXIST123");
    }

    // --- create ---

    @Test
    void create_stampsAndSavesProduct() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category(1L, "Food")));
        when(productRepository.existsByCode(anyString())).thenReturn(false);

        productService.create(request("New Product", 1L));

        verify(createTool).stamp(any(Product.class));
        verify(productRepository).save(any(Product.class));
    }

    @Test
    void create_retriesCodeGeneration_whenCodeAlreadyExists() {
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category(1L, "Food")));
        when(productRepository.existsByCode(anyString())).thenReturn(true).thenReturn(false);

        productService.create(request("Product", 1L));

        verify(productRepository, atLeast(2)).existsByCode(anyString());
        verify(productRepository).save(any(Product.class));
    }

    @Test
    void create_throwsException_whenCategoryNotFound() {
        when(productRepository.existsByCode(anyString())).thenReturn(false);
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.create(request("Product", 99L)))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("99");
    }

    // --- update ---

    @Test
    void update_updatesAllFieldsAndSaves() {
        Product existing = product(5L, "OLDCODE1234", "Old Name");
        when(productRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(categoryRepository.findById(2L)).thenReturn(Optional.of(category(2L, "Tools")));

        ProductRequest req = request("New Name", 2L);
        req.setDescription("New Desc");
        req.setPrice(new BigDecimal("199.00"));
        req.setStock(5);

        productService.update(5L, req);

        assertThat(existing.getName()).isEqualTo("New Name");
        assertThat(existing.getDescription()).isEqualTo("New Desc");
        assertThat(existing.getPrice()).isEqualByComparingTo("199.00");
        assertThat(existing.getStock()).isEqualTo(5);
        verify(updateTool).stamp(existing);
        verify(productRepository).save(existing);
    }

    @Test
    void update_throwsException_whenNotFound() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.update(99L, new ProductRequest()))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("99");
    }

    // --- delete ---

    @Test
    void delete_stampsAndSaves() {
        Product p = product(6L, "DELCODE1234", "To Delete");
        when(productRepository.findById(6L)).thenReturn(Optional.of(p));

        productService.delete(6L);

        verify(deleteTool).stamp(p);
        verify(productRepository).save(p);
    }

    @Test
    void delete_throwsException_whenNotFound() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.delete(99L))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("99");
    }

    // --- setActive ---

    @Test
    void setActive_disablesProduct() {
        Product p = product(7L, "ACTIVECODE1", "Active");
        p.setActiveFlag(true);
        when(productRepository.findById(7L)).thenReturn(Optional.of(p));

        productService.setActive(7L, false);

        assertThat(p.getActiveFlag()).isFalse();
        verify(updateTool).stamp(p);
        verify(productRepository).save(p);
    }

    @Test
    void setActive_enablesProduct() {
        Product p = product(8L, "INACTIVEC01", "Inactive");
        p.setActiveFlag(false);
        when(productRepository.findById(8L)).thenReturn(Optional.of(p));

        productService.setActive(8L, true);

        assertThat(p.getActiveFlag()).isTrue();
        verify(updateTool).stamp(p);
        verify(productRepository).save(p);
    }

    @Test
    void setActive_throwsException_whenNotFound() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.setActive(99L, true))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("99");
    }

    // --- helpers ---

    private Product product(Long id, String code, String name) {
        Product p = new Product();
        p.setId(id);
        p.setCode(code);
        p.setName(name);
        p.setActiveFlag(true);
        return p;
    }

    private Category category(Long id, String name) {
        Category c = new Category();
        c.setId(id);
        c.setName(name);
        return c;
    }

    private ProductRequest request(String name, Long categoryId) {
        ProductRequest r = new ProductRequest();
        r.setName(name);
        r.setCategoryId(categoryId);
        return r;
    }
}
