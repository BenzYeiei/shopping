package com.kritsanas.shopping.order.service;

import com.kritsanas.shopping.order.dto.request.OrderDetailRequest;
import com.kritsanas.shopping.order.dto.response.OrderDetailResponse;
import com.kritsanas.shopping.order.jpa.OrderDetailRepository;
import com.kritsanas.shopping.order.jpa.OrderRepository;
import com.kritsanas.shopping.product.jpa.ProductRepository;
import com.kritsanas.shopping.model.order.Order;
import com.kritsanas.shopping.model.order.OrderDetail;
import com.kritsanas.shopping.model.product.Product;
import com.kritsanas.shopping.shared.service.tool.CreateTool;
import com.kritsanas.shopping.shared.service.tool.DeleteTool;
import com.kritsanas.shopping.shared.service.tool.UpdateTool;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderDetailServiceTest {

    @Mock private OrderDetailRepository orderDetailRepository;
    @Mock private OrderRepository orderRepository;
    @Mock private ProductRepository productRepository;
    @Mock private CreateTool createTool;
    @Mock private UpdateTool updateTool;
    @Mock private DeleteTool deleteTool;

    @InjectMocks
    private OrderDetailService orderDetailService;

    // --- readAll ---

    @Test
    void readAll_returnsEmptyList_whenNoDetails() {
        when(orderDetailRepository.findAll()).thenReturn(List.of());

        assertThat(orderDetailService.readAll()).isEmpty();
    }

    @Test
    void readAll_returnsMappedResponses() {
        OrderDetail d = detail(1L, 3, "150.00", "450.00");
        when(orderDetailRepository.findAll()).thenReturn(List.of(d));

        List<OrderDetailResponse> result = orderDetailService.readAll();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(1L);
        assertThat(result.get(0).getQuantity()).isEqualTo(3);
        assertThat(result.get(0).getSubtotal()).isEqualByComparingTo("450.00");
    }

    // --- readOne ---

    @Test
    void readOne_returnsResponse_whenFound() {
        when(orderDetailRepository.findById(1L)).thenReturn(Optional.of(detail(1L, 2, "100.00", "200.00")));

        OrderDetailResponse result = orderDetailService.readOne(1L);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getQuantity()).isEqualTo(2);
    }

    @Test
    void readOne_throwsException_whenNotFound() {
        when(orderDetailRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderDetailService.readOne(99L))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("99");
    }

    // --- readByOrder ---

    @Test
    void readByOrder_returnsDetailsForOrder() {
        OrderDetail d1 = detail(1L, 1, "50.00", "50.00");
        OrderDetail d2 = detail(2L, 2, "75.00", "150.00");
        when(orderDetailRepository.findByOrderId(10L)).thenReturn(List.of(d1, d2));

        List<OrderDetailResponse> result = orderDetailService.readByOrder(10L);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getId()).isEqualTo(1L);
        assertThat(result.get(1).getId()).isEqualTo(2L);
    }

    // --- create ---

    @Test
    void create_throwsException_whenInsufficientStock() {
        Product p = product(10L, 2); // stock = 2
        when(productRepository.findById(10L)).thenReturn(Optional.of(p));

        OrderDetailRequest req = request(1L, 10L, 5, "100.00", "500.00"); // qty = 5

        assertThatThrownBy(() -> orderDetailService.create(req))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Insufficient stock");
    }

    @Test
    void create_throwsException_whenProductNotFound() {
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderDetailService.create(request(1L, 99L, 1, "100.00", "100.00")))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("99");
    }

    @Test
    void create_throwsException_whenOrderNotFound() {
        Product p = product(10L, 10);
        when(productRepository.findById(10L)).thenReturn(Optional.of(p));
        when(orderRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderDetailService.create(request(99L, 10L, 1, "100.00", "100.00")))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("99");
    }

    @Test
    void create_stampsAndSavesDetail() {
        Product p = product(10L, 20);
        Order o = order(1L);
        when(productRepository.findById(10L)).thenReturn(Optional.of(p));
        when(orderRepository.findById(1L)).thenReturn(Optional.of(o));
        when(orderDetailRepository.findByOrderIdAndActiveFlagTrue(1L)).thenReturn(List.of());

        orderDetailService.create(request(1L, 10L, 3, "100.00", "300.00"));

        verify(createTool).stamp(any(OrderDetail.class));
        verify(orderDetailRepository).save(any(OrderDetail.class));
    }

    @Test
    void create_deductsProductStock() {
        Product p = product(10L, 20);
        Order o = order(1L);
        when(productRepository.findById(10L)).thenReturn(Optional.of(p));
        when(orderRepository.findById(1L)).thenReturn(Optional.of(o));
        when(orderDetailRepository.findByOrderIdAndActiveFlagTrue(1L)).thenReturn(List.of());

        orderDetailService.create(request(1L, 10L, 5, "100.00", "500.00"));

        assertThat(p.getStock()).isEqualTo(15); // 20 - 5
        verify(productRepository).save(p);
    }

    @Test
    void create_recalculatesOrderTotals() {
        Product p = product(10L, 20);
        Order o = order(1L);
        OrderDetail existing = detail(5L, 2, "50.00", "100.00");
        existing.setActiveFlag(true);

        when(productRepository.findById(10L)).thenReturn(Optional.of(p));
        when(orderRepository.findById(1L)).thenReturn(Optional.of(o));
        when(orderDetailRepository.findByOrderIdAndActiveFlagTrue(1L)).thenReturn(List.of(existing));

        orderDetailService.create(request(1L, 10L, 3, "100.00", "300.00"));

        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(captor.capture());
        assertThat(captor.getValue().getTotalAmount()).isEqualByComparingTo("100.00");
        assertThat(captor.getValue().getTotalQuantity()).isEqualTo(2);
    }

    // --- update ---

    @Test
    void update_throwsException_whenNotFound() {
        when(orderDetailRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderDetailService.update(99L, request(1L, 10L, 1, "10.00", "10.00")))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("99");
    }

    @Test
    void update_updatesAllFieldsAndSaves() {
        OrderDetail d = detail(1L, 1, "10.00", "10.00");
        Product newProduct = product(20L, 15);
        Order newOrder = order(2L);

        when(orderDetailRepository.findById(1L)).thenReturn(Optional.of(d));
        when(orderRepository.findById(2L)).thenReturn(Optional.of(newOrder));
        when(productRepository.findById(20L)).thenReturn(Optional.of(newProduct));
        when(orderDetailRepository.findByOrderIdAndActiveFlagTrue(2L)).thenReturn(List.of());

        orderDetailService.update(1L, request(2L, 20L, 5, "200.00", "1000.00"));

        assertThat(d.getQuantity()).isEqualTo(5);
        assertThat(d.getUnitPrice()).isEqualByComparingTo("200.00");
        assertThat(d.getSubtotal()).isEqualByComparingTo("1000.00");
        assertThat(d.getProduct()).isEqualTo(newProduct);
        assertThat(d.getOrder()).isEqualTo(newOrder);
        verify(updateTool).stamp(d);
        verify(orderDetailRepository).save(d);
    }

    // --- delete ---

    @Test
    void delete_throwsException_whenNotFound() {
        when(orderDetailRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderDetailService.delete(99L))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("99");
    }

    @Test
    void delete_stampsAndSaves() {
        Order o = order(1L);
        OrderDetail d = detail(1L, 1, "10.00", "10.00");
        d.setOrder(o);
        when(orderDetailRepository.findById(1L)).thenReturn(Optional.of(d));
        when(orderDetailRepository.findByOrderIdAndActiveFlagTrue(1L)).thenReturn(List.of());
        when(orderRepository.findById(1L)).thenReturn(Optional.of(o));

        orderDetailService.delete(1L);

        verify(deleteTool).stamp(d);
        verify(orderDetailRepository).save(d);
    }

    @Test
    void delete_recalculatesOrder_whenOrderIdPresent() {
        Order o = order(5L);
        OrderDetail d = detail(1L, 2, "50.00", "100.00");
        d.setOrder(o);
        OrderDetail remaining = detail(2L, 1, "30.00", "30.00");
        remaining.setActiveFlag(true);

        when(orderDetailRepository.findById(1L)).thenReturn(Optional.of(d));
        when(orderDetailRepository.findByOrderIdAndActiveFlagTrue(5L)).thenReturn(List.of(remaining));
        when(orderRepository.findById(5L)).thenReturn(Optional.of(o));

        orderDetailService.delete(1L);

        ArgumentCaptor<Order> captor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(captor.capture());
        assertThat(captor.getValue().getTotalAmount()).isEqualByComparingTo("30.00");
        assertThat(captor.getValue().getTotalQuantity()).isEqualTo(1);
    }

    @Test
    void delete_skipsRecalculate_whenNoOrderOnDetail() {
        OrderDetail d = detail(1L, 1, "10.00", "10.00");
        // d.order = null
        when(orderDetailRepository.findById(1L)).thenReturn(Optional.of(d));

        orderDetailService.delete(1L);

        verify(orderRepository, never()).findById(any());
        verify(orderDetailRepository, never()).findByOrderIdAndActiveFlagTrue(any());
    }

    // --- helpers ---

    private Order order(Long id) {
        Order o = new Order();
        o.setId(id);
        return o;
    }

    private Product product(Long id, int stock) {
        Product p = new Product();
        p.setId(id);
        p.setCode("PROD" + id + "COD");
        p.setStock(stock);
        return p;
    }

    private OrderDetail detail(Long id, int qty, String unitPrice, String subtotal) {
        OrderDetail d = new OrderDetail();
        d.setId(id);
        d.setQuantity(qty);
        d.setUnitPrice(new BigDecimal(unitPrice));
        d.setSubtotal(new BigDecimal(subtotal));
        return d;
    }

    private OrderDetailRequest request(Long orderId, Long productId, int qty, String unitPrice, String subtotal) {
        OrderDetailRequest req = new OrderDetailRequest();
        req.setOrderId(orderId);
        req.setProductId(productId);
        req.setQuantity(qty);
        req.setUnitPrice(new BigDecimal(unitPrice));
        req.setSubtotal(new BigDecimal(subtotal));
        return req;
    }
}
