package com.kritsanas.shopping.purchase.api;

import com.kritsanas.shopping.purchase.dto.request.PurchaseOrderRequest;
import com.kritsanas.shopping.purchase.dto.request.ReceivePurchaseOrderRequest;
import com.kritsanas.shopping.purchase.dto.response.PurchaseOrderResponse;
import com.kritsanas.shopping.purchase.dto.response.ReceivePoResponse;
import com.kritsanas.shopping.purchase.service.PurchaseOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/v1/purchase-orders")
@RequiredArgsConstructor
public class PurchaseOrderController {

    private final PurchaseOrderService purchaseOrderService;

    @GetMapping
    public List<PurchaseOrderResponse> readAll() {
        return purchaseOrderService.readAll();
    }

    @GetMapping("/{id}")
    public PurchaseOrderResponse readOne(@PathVariable Long id) {
        return purchaseOrderService.readOne(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PurchaseOrderResponse create(@RequestBody PurchaseOrderRequest request) {
        return purchaseOrderService.create(request);
    }

    @GetMapping("/{id}/receives")
    public List<ReceivePoResponse> getReceives(@PathVariable Long id) {
        return purchaseOrderService.getReceives(id);
    }

    @PostMapping("/{id}/receive")
    public PurchaseOrderResponse receive(@PathVariable Long id, @RequestBody ReceivePurchaseOrderRequest request) {
        return purchaseOrderService.receive(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        purchaseOrderService.delete(id);
    }
}
