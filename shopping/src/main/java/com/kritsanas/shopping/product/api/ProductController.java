package com.kritsanas.shopping.product.api;

import com.kritsanas.shopping.product.dto.request.ProductRequest;
import com.kritsanas.shopping.product.dto.response.ProductResponse;
import com.kritsanas.shopping.product.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/v1/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @GetMapping
    public List<ProductResponse> readAll() {
        return productService.readAll();
    }

    @GetMapping("/{code}")
    public ProductResponse readOne(@PathVariable String code) {
        return productService.readOne(code);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void create(@RequestBody ProductRequest request) {
        productService.create(request);
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(@PathVariable Long id, @RequestBody ProductRequest request) {
        productService.update(id, request);
    }

    @PatchMapping("/{id}/active")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setActive(@PathVariable Long id, @RequestBody Boolean active) {
        productService.setActive(id, active);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        productService.delete(id);
    }
}
