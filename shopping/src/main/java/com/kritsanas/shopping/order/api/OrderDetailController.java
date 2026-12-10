package com.kritsanas.shopping.order.api;

import com.kritsanas.shopping.order.dto.request.OrderDetailRequest;
import com.kritsanas.shopping.order.dto.response.OrderDetailResponse;
import com.kritsanas.shopping.order.service.OrderDetailService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/v1/order-details")
@RequiredArgsConstructor
public class OrderDetailController {

    private final OrderDetailService orderDetailService;

    @GetMapping
    public List<OrderDetailResponse> readAll() {
        return orderDetailService.readAll();
    }

    @GetMapping("/{id}")
    public OrderDetailResponse readOne(@PathVariable Long id) {
        return orderDetailService.readOne(id);
    }

    @GetMapping("/order/{orderId}")
    public List<OrderDetailResponse> readByOrder(@PathVariable Long orderId) {
        return orderDetailService.readByOrder(orderId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public void create(@RequestBody OrderDetailRequest request) {
        orderDetailService.create(request);
    }

    @PutMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(@PathVariable Long id, @RequestBody OrderDetailRequest request) {
        orderDetailService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        orderDetailService.delete(id);
    }
}
