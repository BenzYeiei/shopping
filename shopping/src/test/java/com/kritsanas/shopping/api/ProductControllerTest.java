package com.kritsanas.shopping.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kritsanas.shopping.config.JwtAuthFilter;
import com.kritsanas.shopping.dto.request.ProductRequest;
import com.kritsanas.shopping.dto.response.CategoryResponse;
import com.kritsanas.shopping.dto.response.ProductResponse;
import com.kritsanas.shopping.service.JwtService;
import com.kritsanas.shopping.service.ProductService;
import com.kritsanas.shopping.service.UserService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ProductController.class)
class ProductControllerTest {

    @Autowired MockMvc mockMvc;

    @MockitoBean ProductService productService;
    @MockitoBean JwtAuthFilter jwtAuthFilter;
    @MockitoBean JwtService jwtService;
    @MockitoBean UserService userService;
    @MockitoBean PasswordEncoder passwordEncoder;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() throws Exception {
        // mock filter ต้อง pass request ต่อไปยัง controller
        doAnswer(inv -> {
            inv.getArgument(2, FilterChain.class)
               .doFilter(inv.getArgument(0, ServletRequest.class),
                         inv.getArgument(1, ServletResponse.class));
            return null;
        }).when(jwtAuthFilter).doFilter(any(), any(), any());
    }

    // --- GET /v1/products ---

    @Test
    @WithMockUser
    void readAll_returns200WithList() throws Exception {
        ProductResponse product = ProductResponse.builder()
                .id(1L).code("TESTCODE123").name("Widget").activeFlag(true).build();
        when(productService.readAll()).thenReturn(List.of(product));

        mockMvc.perform(get("/v1/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].code").value("TESTCODE123"))
                .andExpect(jsonPath("$[0].activeFlag").value(true));
    }

    @Test
    @WithMockUser
    void readAll_returns200WithEmptyList() throws Exception {
        when(productService.readAll()).thenReturn(List.of());

        mockMvc.perform(get("/v1/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    // --- GET /v1/products/{code} ---

    @Test
    @WithMockUser
    void readOne_returns200_whenFound() throws Exception {
        CategoryResponse cat = CategoryResponse.builder().id(1L).name("Food").build();
        ProductResponse product = ProductResponse.builder()
                .id(2L).code("TESTCODE123").name("Rice")
                .price(new BigDecimal("49.00")).stock(100)
                .category(cat).activeFlag(true).build();
        when(productService.readOne("TESTCODE123")).thenReturn(product);

        mockMvc.perform(get("/v1/products/TESTCODE123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("TESTCODE123"))
                .andExpect(jsonPath("$.name").value("Rice"))
                .andExpect(jsonPath("$.category.name").value("Food"));
    }

    @Test
    @WithMockUser
    void readOne_propagatesException_whenNotFound() {
        when(productService.readOne("NOTEXIST123"))
                .thenThrow(new RuntimeException("Product not found: NOTEXIST123"));

        assertThatThrownBy(() -> mockMvc.perform(get("/v1/products/NOTEXIST123")))
                .isInstanceOf(jakarta.servlet.ServletException.class)
                .cause()
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("NOTEXIST123");
    }

    // --- POST /v1/products ---

    @Test
    @WithMockUser
    void create_returns201() throws Exception {
        ProductRequest request = new ProductRequest();
        request.setName("New Product");
        request.setCategoryId(1L);
        request.setPrice(new BigDecimal("99.00"));
        request.setStock(10);

        mockMvc.perform(post("/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated());

        verify(productService).create(any(ProductRequest.class));
    }

    // --- PUT /v1/products/{id} ---

    @Test
    @WithMockUser
    void update_returns204() throws Exception {
        ProductRequest request = new ProductRequest();
        request.setName("Updated Name");
        request.setCategoryId(1L);

        mockMvc.perform(put("/v1/products/5")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNoContent());

        verify(productService).update(eq(5L), any(ProductRequest.class));
    }

    // --- PATCH /v1/products/{id}/active ---

    @Test
    @WithMockUser
    void setActive_disable_returns204() throws Exception {
        mockMvc.perform(patch("/v1/products/7/active")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("false"))
                .andExpect(status().isNoContent());

        verify(productService).setActive(7L, false);
    }

    @Test
    @WithMockUser
    void setActive_enable_returns204() throws Exception {
        mockMvc.perform(patch("/v1/products/7/active")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("true"))
                .andExpect(status().isNoContent());

        verify(productService).setActive(7L, true);
    }

    // --- DELETE /v1/products/{id} ---

    @Test
    @WithMockUser
    void delete_returns204() throws Exception {
        mockMvc.perform(delete("/v1/products/6"))
                .andExpect(status().isNoContent());

        verify(productService).delete(6L);
    }
}
