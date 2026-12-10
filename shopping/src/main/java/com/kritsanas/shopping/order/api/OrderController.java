package com.kritsanas.shopping.order.api;

import com.kritsanas.shopping.order.dto.request.OrderRequest;
import com.kritsanas.shopping.order.dto.response.OrderResponse;
import com.kritsanas.shopping.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/v1/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @GetMapping
    public List<OrderResponse> readAll() {
        return orderService.readAll();
    }

    @GetMapping("/{id}")
    public OrderResponse readOne(@PathVariable Long id) {
        return orderService.readOne(id);
    }

    @GetMapping("/code/{code}")
    public OrderResponse readOneByCode(@PathVariable String code) {
        return orderService.readOneByCode(code);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse create(@RequestBody OrderRequest request) {
        return orderService.create(request);
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(@PathVariable Long id, @RequestBody OrderRequest request) {
        orderService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        orderService.delete(id);
    }
}
