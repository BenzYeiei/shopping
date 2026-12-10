package com.kritsanas.shopping.order.service;

import com.kritsanas.shopping.order.dto.request.OrderDetailRequest;
import com.kritsanas.shopping.product.dto.response.CategoryResponse;
import com.kritsanas.shopping.order.dto.response.OrderDetailResponse;
import com.kritsanas.shopping.product.dto.response.ProductResponse;
import com.kritsanas.shopping.order.jpa.OrderDetailRepository;
import com.kritsanas.shopping.order.jpa.OrderRepository;
import com.kritsanas.shopping.product.jpa.ProductRepository;
import com.kritsanas.shopping.model.order.Order;
import com.kritsanas.shopping.model.order.OrderDetail;
import com.kritsanas.shopping.model.product.Product;
import com.kritsanas.shopping.shared.service.tool.CreateTool;
import com.kritsanas.shopping.shared.service.tool.DeleteTool;
import com.kritsanas.shopping.shared.service.tool.UpdateTool;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderDetailService {

    private final OrderDetailRepository orderDetailRepository;
    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final CreateTool createTool;
    private final UpdateTool updateTool;
    private final DeleteTool deleteTool;

    public List<OrderDetailResponse> readAll() {
        return orderDetailRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    public OrderDetailResponse readOne(Long id) {
        OrderDetail detail = orderDetailRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("OrderDetail not found: " + id));
        return toResponse(detail);
    }

    public List<OrderDetailResponse> readByOrder(Long orderId) {
        return orderDetailRepository.findByOrderId(orderId).stream()
                .map(this::toResponse)
                .toList();
    }

    public void create(OrderDetailRequest request) {
        Product product = findProduct(request.getProductId());
        if (product.getStock() < request.getQuantity()) {
            throw new RuntimeException("Insufficient stock for product: " + product.getName());
        }
        OrderDetail detail = OrderDetail.builder()
                .order(findOrder(request.getOrderId()))
                .product(product)
                .quantity(request.getQuantity())
                .unitPrice(request.getUnitPrice())
                .subtotal(request.getSubtotal())
                .build();
        createTool.stamp(detail);
        orderDetailRepository.save(detail);
        product.setStock(product.getStock() - request.getQuantity());
        productRepository.save(product);
        recalculateOrder(request.getOrderId());
    }

    public void update(Long id, OrderDetailRequest request) {
        OrderDetail detail = orderDetailRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("OrderDetail not found: " + id));
        detail.setOrder(findOrder(request.getOrderId()));
        detail.setProduct(findProduct(request.getProductId()));
        detail.setQuantity(request.getQuantity());
        detail.setUnitPrice(request.getUnitPrice());
        detail.setSubtotal(request.getSubtotal());
        updateTool.stamp(detail);
        orderDetailRepository.save(detail);
        recalculateOrder(request.getOrderId());
    }

    public void delete(Long id) {
        OrderDetail detail = orderDetailRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("OrderDetail not found: " + id));
        Long orderId = detail.getOrder() != null ? detail.getOrder().getId() : null;
        deleteTool.stamp(detail);
        orderDetailRepository.save(detail);
        if (orderId != null) recalculateOrder(orderId);
    }

    private void recalculateOrder(Long orderId) {
        List<OrderDetail> active = orderDetailRepository.findByOrderIdAndActiveFlagTrue(orderId);
        BigDecimal totalAmount = active.stream()
                .map(d -> d.getSubtotal() != null ? d.getSubtotal() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        int totalQuantity = active.stream()
                .mapToInt(d -> d.getQuantity() != null ? d.getQuantity() : 0)
                .sum();
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));
        order.setTotalAmount(totalAmount);
        order.setTotalQuantity(totalQuantity);
        updateTool.stamp(order);
        orderRepository.save(order);
    }

    private Order findOrder(Long orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found: " + orderId));
    }

    private Product findProduct(Long productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Product not found: " + productId));
    }

    private OrderDetailResponse toResponse(OrderDetail detail) {
        return OrderDetailResponse.builder()
                .id(detail.getId())
                .quantity(detail.getQuantity())
                .unitPrice(detail.getUnitPrice())
                .subtotal(detail.getSubtotal())
                .product(detail.getProduct() != null ? toProductResponse(detail.getProduct()) : null)
                .activeFlag(detail.getActiveFlag())
                .build();
    }

    private ProductResponse toProductResponse(Product product) {
        return ProductResponse.builder()
                .id(product.getId())
                .code(product.getCode())
                .name(product.getName())
                .description(product.getDescription())
                .price(product.getPrice())
                .stock(product.getStock())
                .imageUrl(product.getImageUrl())
                .category(product.getCategory() != null
                        ? CategoryResponse.builder()
                            .id(product.getCategory().getId())
                            .name(product.getCategory().getName())
                            .build()
                        : null)
                .activeFlag(product.getActiveFlag())
                .build();
    }
}
