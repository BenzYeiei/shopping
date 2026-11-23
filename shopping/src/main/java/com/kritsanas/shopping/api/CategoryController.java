package com.kritsanas.shopping.api;

import com.kritsanas.shopping.dto.response.CategoryResponse;
import com.kritsanas.shopping.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/v1/category")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    @GetMapping
    public List<CategoryResponse> readAll() {
        return categoryService.readAll();
    }

    @GetMapping("/{id}")
    public CategoryResponse readOne(@PathVariable Long id) {
        return categoryService.readOne(id);
    }
}
