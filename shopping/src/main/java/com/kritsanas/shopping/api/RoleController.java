package com.kritsanas.shopping.api;

import com.kritsanas.shopping.dto.response.RoleResponse;
import com.kritsanas.shopping.service.RoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/v1/roles")
@RequiredArgsConstructor
public class RoleController {

    private final RoleService roleService;

    @GetMapping
    public List<RoleResponse> readAll() {
        return roleService.readAll();
    }

    @GetMapping("/{id}")
    public RoleResponse readOne(@PathVariable Long id) {
        return roleService.readOne(id);
    }
}
