package com.kritsanas.shopping.order.service;

import com.kritsanas.shopping.order.dto.request.OrderRequest;
import com.kritsanas.shopping.order.dto.response.OrderResponse;
import com.kritsanas.shopping.order.jpa.OrderDetailRepository;
import com.kritsanas.shopping.order.jpa.OrderRepository;
import com.kritsanas.shopping.user.jpa.UserRepository;
import com.kritsanas.shopping.model.lookup.LookupStatusMaster;
import com.kritsanas.shopping.model.order.Order;
import com.kritsanas.shopping.model.user.User;
import com.kritsanas.shopping.shared.service.tool.CreateTool;
import com.kritsanas.shopping.shared.service.tool.DeleteTool;
import com.kritsanas.shopping.shared.service.tool.UpdateTool;
import com.kritsanas.shopping.lookup.service.LookupStatusMasterService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock private OrderRepository orderRepository;
    @Mock private UserRepository userRepository;
    @Mock private OrderDetailRepository orderDetailRepository;
    @Mock private LookupStatusMasterService lookupService;
    @Mock private CreateTool createTool;
    @Mock private UpdateTool updateTool;
    @Mock private DeleteTool deleteTool;

    @InjectMocks
    private OrderService orderService;

    private Authentication auth;

    @BeforeEach
    void setUp() {
        auth = mock(Authentication.class);
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    // --- readAll ---

    @Test
    void readAll_returnsEmptyList_whenNoOrders() {
        when(orderRepository.findAll()).thenReturn(List.of());

        assertThat(orderService.readAll()).isEmpty();
    }

    @Test
    void readAll_returnsMappedResponses() {
        Order o = order(1L, "ORDERCODE01");
        when(orderRepository.findAll()).thenReturn(List.of(o));
        when(orderDetailRepository.findByOrderId(1L)).thenReturn(List.of());

        List<OrderResponse> result = orderService.readAll();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(1L);
        assertThat(result.get(0).getCode()).isEqualTo("ORDERCODE01");
    }

    @Test
    void readAll_mapsUserFields_whenUserPresent() {
        User user = user(10L, "alice");
        Order o = order(2L, "ORDERCODE02");
        o.setUser(user);
        when(orderRepository.findAll()).thenReturn(List.of(o));
        when(orderDetailRepository.findByOrderId(2L)).thenReturn(List.of());

        OrderResponse result = orderService.readAll().get(0);

        assertThat(result.getUserId()).isEqualTo(10L);
        assertThat(result.getUsername()).isEqualTo("alice");
    }

    // --- readOne ---

    @Test
    void readOne_returnsResponse_whenFound() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order(1L, "ORDERCODE01")));
        when(orderDetailRepository.findByOrderId(1L)).thenReturn(List.of());

        OrderResponse result = orderService.readOne(1L);

        assertThat(result.getId()).isEqualTo(1L);
    }

    @Test
    void readOne_throwsException_whenNotFound() {
        when(orderRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.readOne(99L))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("99");
    }

    // --- readOneByCode ---

    @Test
    void readOneByCode_returnsResponse_whenFound() {
        when(orderRepository.findByCode("ORDERCODE01")).thenReturn(Optional.of(order(1L, "ORDERCODE01")));
        when(orderDetailRepository.findByOrderId(1L)).thenReturn(List.of());

        OrderResponse result = orderService.readOneByCode("ORDERCODE01");

        assertThat(result.getCode()).isEqualTo("ORDERCODE01");
    }

    @Test
    void readOneByCode_throwsException_whenNotFound() {
        when(orderRepository.findByCode("NOTEXIST")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.readOneByCode("NOTEXIST"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("NOTEXIST");
    }

    // --- create ---

    @Test
    void create_setsStatusToConfirmed_whenNotCustomer() {
        LookupStatusMaster confirmed = status("CONFIRMED");
        when(auth.getName()).thenReturn("kcid-admin");
        when(auth.getAuthorities()).thenReturn(List.of()); // no ROLE_CUSTOMER
        when(auth.isAuthenticated()).thenReturn(true);
        when(userRepository.findByKeycloakId("kcid-admin")).thenReturn(Optional.of(user(1L, "admin")));
        when(lookupService.findByCodeAndGroup("CONFIRMED", "ORDER_STATUS")).thenReturn(confirmed);
        when(orderRepository.existsByCode(anyString())).thenReturn(false);
        when(orderRepository.save(any())).thenAnswer(inv -> withId(inv.getArgument(0), 1L));
        when(orderDetailRepository.findByOrderId(anyLong())).thenReturn(List.of());

        orderService.create(new OrderRequest());

        verify(lookupService).findByCodeAndGroup("CONFIRMED", "ORDER_STATUS");
    }

    @Test
    @SuppressWarnings("unchecked")
    void create_setsStatusToDraft_whenCustomer() {
        LookupStatusMaster draft = status("DRAFT");
        when(auth.getName()).thenReturn("kcid-cust");
        doReturn(List.of((GrantedAuthority) () -> "ROLE_CUSTOMER")).when(auth).getAuthorities();
        when(auth.isAuthenticated()).thenReturn(true);
        when(userRepository.findByKeycloakId("kcid-cust")).thenReturn(Optional.of(user(2L, "cust")));
        when(lookupService.findByCodeAndGroup("DRAFT", "ORDER_STATUS")).thenReturn(draft);
        when(orderRepository.existsByCode(anyString())).thenReturn(false);
        when(orderRepository.save(any())).thenAnswer(inv -> withId(inv.getArgument(0), 2L));
        when(orderDetailRepository.findByOrderId(anyLong())).thenReturn(List.of());

        orderService.create(new OrderRequest());

        verify(lookupService).findByCodeAndGroup("DRAFT", "ORDER_STATUS");
    }

    @Test
    void create_stampsWithCreateTool() {
        when(auth.getName()).thenReturn("kcid-admin");
        when(auth.getAuthorities()).thenReturn(List.of());
        when(auth.isAuthenticated()).thenReturn(true);
        when(userRepository.findByKeycloakId("kcid-admin")).thenReturn(Optional.of(user(1L, "admin")));
        when(lookupService.findByCodeAndGroup(anyString(), anyString())).thenReturn(status("CONFIRMED"));
        when(orderRepository.existsByCode(anyString())).thenReturn(false);
        when(orderRepository.save(any())).thenAnswer(inv -> withId(inv.getArgument(0), 1L));
        when(orderDetailRepository.findByOrderId(anyLong())).thenReturn(List.of());

        orderService.create(new OrderRequest());

        verify(createTool).stamp(any(Order.class));
    }

    @Test
    void create_throwsException_whenUserNotFound() {
        when(auth.getName()).thenReturn("kcid-unknown");
        when(userRepository.findByKeycloakId("kcid-unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.create(new OrderRequest()))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("kcid-unknown");
    }

    @Test
    void create_retriesCodeGeneration_whenCodeCollides() {
        when(auth.getName()).thenReturn("kcid-admin");
        when(auth.getAuthorities()).thenReturn(List.of());
        when(auth.isAuthenticated()).thenReturn(true);
        when(userRepository.findByKeycloakId("kcid-admin")).thenReturn(Optional.of(user(1L, "admin")));
        when(lookupService.findByCodeAndGroup(anyString(), anyString())).thenReturn(status("CONFIRMED"));
        when(orderRepository.existsByCode(anyString())).thenReturn(true).thenReturn(false);
        when(orderRepository.save(any())).thenAnswer(inv -> withId(inv.getArgument(0), 1L));
        when(orderDetailRepository.findByOrderId(anyLong())).thenReturn(List.of());

        orderService.create(new OrderRequest());

        verify(orderRepository, atLeast(2)).existsByCode(anyString());
    }

    // --- update ---

    @Test
    void update_updatesUserAndSaves() {
        Order o = order(1L, "ORDERCODE01");
        User newUser = user(5L, "bob");
        when(orderRepository.findById(1L)).thenReturn(Optional.of(o));
        when(userRepository.findById(5L)).thenReturn(Optional.of(newUser));

        OrderRequest req = new OrderRequest();
        req.setUserId(5L);
        orderService.update(1L, req);

        assertThat(o.getUser()).isEqualTo(newUser);
        verify(updateTool).stamp(o);
        verify(orderRepository).save(o);
    }

    @Test
    void update_throwsException_whenNotFound() {
        when(orderRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.update(99L, new OrderRequest()))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("99");
    }

    // --- delete ---

    @Test
    void delete_stampsAndSaves() {
        Order o = order(1L, "ORDERCODE01");
        when(orderRepository.findById(1L)).thenReturn(Optional.of(o));

        orderService.delete(1L);

        verify(deleteTool).stamp(o);
        verify(orderRepository).save(o);
    }

    @Test
    void delete_throwsException_whenNotFound() {
        when(orderRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.delete(99L))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("99");
    }

    // --- helpers ---

    private Order order(Long id, String code) {
        Order o = new Order();
        o.setId(id);
        o.setCode(code);
        return o;
    }

    private User user(Long id, String username) {
        User u = new User();
        u.setId(id);
        u.setUsername(username);
        return u;
    }

    private LookupStatusMaster status(String code) {
        LookupStatusMaster s = new LookupStatusMaster();
        s.setCode(code);
        s.setName(code);
        return s;
    }

    private <T extends com.kritsanas.shopping.model.common.BaseModel> T withId(T entity, Long id) {
        entity.setId(id);
        return entity;
    }
}
