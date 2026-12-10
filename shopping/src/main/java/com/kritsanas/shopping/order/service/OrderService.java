package com.kritsanas.shopping.order.service;

import com.kritsanas.shopping.order.dto.request.OrderRequest;
import com.kritsanas.shopping.order.dto.response.OrderDetailResponse;
import com.kritsanas.shopping.order.dto.response.OrderResponse;
import com.kritsanas.shopping.product.dto.response.CategoryResponse;
import com.kritsanas.shopping.product.dto.response.ProductResponse;
import com.kritsanas.shopping.order.jpa.OrderDetailRepository;
import com.kritsanas.shopping.order.jpa.OrderRepository;
import com.kritsanas.shopping.user.jpa.UserRepository;
import com.kritsanas.shopping.model.order.Order;
import com.kritsanas.shopping.model.order.OrderDetail;
import com.kritsanas.shopping.model.product.Product;
import com.kritsanas.shopping.model.user.User;
import com.kritsanas.shopping.shared.service.tool.CreateTool;
import com.kritsanas.shopping.shared.service.tool.DeleteTool;
import com.kritsanas.shopping.shared.service.tool.UpdateTool;
import com.kritsanas.shopping.lookup.service.LookupStatusMasterService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderService {

    private static final String CODE_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789_-";
    private static final int CODE_LENGTH = 11;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final OrderDetailRepository orderDetailRepository;
    private final LookupStatusMasterService lookupService;
    private final CreateTool createTool;
    private final UpdateTool updateTool;
    private final DeleteTool deleteTool;

    public List<OrderResponse> readAll() {
        return orderRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    public OrderResponse readOne(Long id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Order not found: " + id));
        return toResponse(order);
    }

    public OrderResponse readOneByCode(String code) {
        Order order = orderRepository.findByCode(code)
                .orElseThrow(() -> new RuntimeException("Order not found: " + code));
        return toResponse(order);
    }

    public OrderResponse create(OrderRequest request) {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        User user = userRepository.findByKeycloakId(auth.getName())
                .orElseThrow(() -> new RuntimeException("User not found: " + auth.getName()));
        String statusCode = isCustomer() ? "DRAFT" : "CONFIRMED";
        Order order = Order.builder()
                .code(generateCode())
                .user(user)
                .status(lookupService.findByCodeAndGroup(statusCode, "ORDER_STATUS"))
                .build();
        createTool.stamp(order);
        return toResponse(orderRepository.save(order));
    }

    public void update(Long id, OrderRequest request) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Order not found: " + id));
        order.setUser(findUser(request.getUserId()));
        updateTool.stamp(order);
        orderRepository.save(order);
    }

    public void delete(Long id) {
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Order not found: " + id));
        deleteTool.stamp(order);
        orderRepository.save(order);
    }

    private String generateCode() {
        String code;
        do {
            StringBuilder sb = new StringBuilder(CODE_LENGTH);
            for (int i = 0; i < CODE_LENGTH; i++) {
                sb.append(CODE_CHARS.charAt(RANDOM.nextInt(CODE_CHARS.length())));
            }
            code = sb.toString();
        } while (orderRepository.existsByCode(code));
        return code;
    }

    private boolean isCustomer() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) return false;
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_CUSTOMER"));
    }

    private User findUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found: " + userId));
    }

    private OrderResponse toResponse(Order order) {
        List<OrderDetailResponse> items = orderDetailRepository.findByOrderId(order.getId())
                .stream()
                .map(this::toDetailResponse)
                .toList();

        return OrderResponse.builder()
                .id(order.getId())
                .code(order.getCode())
                .totalAmount(order.getTotalAmount())
                .totalQuantity(order.getTotalQuantity())
                .userId(order.getUser() != null ? order.getUser().getId() : null)
                .username(order.getUser() != null ? order.getUser().getUsername() : null)
                .items(items)
                .status(lookupService.toResponse(order.getStatus()))
                .activeFlag(order.getActiveFlag())
                .build();
    }

    private OrderDetailResponse toDetailResponse(OrderDetail detail) {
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
