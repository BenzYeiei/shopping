package com.kritsanas.shopping.supplier.api;

import com.kritsanas.shopping.supplier.dto.request.SupplierRequest;
import com.kritsanas.shopping.supplier.dto.response.SupplierResponse;
import com.kritsanas.shopping.supplier.service.SupplierService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/v1/suppliers")
@RequiredArgsConstructor
public class SupplierController {

    private final SupplierService supplierService;

    @GetMapping
    public List<SupplierResponse> readAll() {
        return supplierService.readAll();
    }

    @GetMapping("/{id}")
    public SupplierResponse readOne(@PathVariable Long id) {
        return supplierService.readOne(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SupplierResponse create(@RequestBody SupplierRequest request) {
        return supplierService.create(request);
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(@PathVariable Long id, @RequestBody SupplierRequest request) {
        supplierService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        supplierService.delete(id);
    }
}
