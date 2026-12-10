package com.kritsanas.shopping.purchase.service;

import com.kritsanas.shopping.purchase.dto.request.PurchaseOrderItemRequest;
import com.kritsanas.shopping.purchase.dto.request.PurchaseOrderRequest;
import com.kritsanas.shopping.purchase.dto.request.ReceiveItemRequest;
import com.kritsanas.shopping.purchase.dto.request.ReceivePurchaseOrderRequest;
import com.kritsanas.shopping.purchase.dto.response.PurchaseOrderResponse;
import com.kritsanas.shopping.product.jpa.ProductRepository;
import com.kritsanas.shopping.purchase.jpa.PurchaseOrderItemRepository;
import com.kritsanas.shopping.purchase.jpa.PurchaseOrderRepository;
import com.kritsanas.shopping.purchase.jpa.ReceivePoItemRepository;
import com.kritsanas.shopping.purchase.jpa.ReceivePoRepository;
import com.kritsanas.shopping.user.jpa.UserRepository;
import com.kritsanas.shopping.model.lookup.LookupStatusMaster;
import com.kritsanas.shopping.model.product.Product;
import com.kritsanas.shopping.model.purchase.PurchaseOrder;
import com.kritsanas.shopping.model.purchase.PurchaseOrderItem;
import com.kritsanas.shopping.model.supplier.Supplier;
import com.kritsanas.shopping.shared.service.tool.CreateTool;
import com.kritsanas.shopping.shared.service.tool.DeleteTool;
import com.kritsanas.shopping.shared.service.tool.UpdateTool;
import com.kritsanas.shopping.supplier.service.SupplierService;
import com.kritsanas.shopping.lookup.service.LookupStatusMasterService;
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
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PurchaseOrderServiceTest {

    @Mock private PurchaseOrderRepository purchaseOrderRepository;
    @Mock private PurchaseOrderItemRepository purchaseOrderItemRepository;
    @Mock private ReceivePoRepository receivePoRepository;
    @Mock private ReceivePoItemRepository receivePoItemRepository;
    @Mock private ProductRepository productRepository;
    @Mock private UserRepository userRepository;
    @Mock private SupplierService supplierService;
    @Mock private LookupStatusMasterService lookupService;
    @Mock private CreateTool createTool;
    @Mock private UpdateTool updateTool;
    @Mock private DeleteTool deleteTool;

    @InjectMocks
    private PurchaseOrderService purchaseOrderService;

    // --- readAll ---

    @Test
    void readAll_returnsEmptyList_whenNoPos() {
        when(purchaseOrderRepository.findAll()).thenReturn(List.of());

        assertThat(purchaseOrderService.readAll()).isEmpty();
    }

    @Test
    void readAll_returnsMappedResponses() {
        PurchaseOrder po = po(1L, "ABCDEFGHIJK");
        when(purchaseOrderRepository.findAll()).thenReturn(List.of(po));
        when(purchaseOrderItemRepository.findByPurchaseOrderId(1L)).thenReturn(List.of());

        List<PurchaseOrderResponse> result = purchaseOrderService.readAll();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(1L);
        assertThat(result.get(0).getCode()).isEqualTo("ABCDEFGHIJK");
    }

    // --- readOne ---

    @Test
    void readOne_returnsResponse_whenFound() {
        when(purchaseOrderRepository.findById(2L)).thenReturn(Optional.of(po(2L, "TESTPOCOD11")));
        when(purchaseOrderItemRepository.findByPurchaseOrderId(2L)).thenReturn(List.of());

        PurchaseOrderResponse result = purchaseOrderService.readOne(2L);

        assertThat(result.getId()).isEqualTo(2L);
        assertThat(result.getCode()).isEqualTo("TESTPOCOD11");
    }

    @Test
    void readOne_throwsException_whenNotFound() {
        when(purchaseOrderRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> purchaseOrderService.readOne(99L))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("99");
    }

    // --- getReceives ---

    @Test
    void getReceives_throwsException_whenPoNotFound() {
        when(purchaseOrderRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> purchaseOrderService.getReceives(99L))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("99");
    }

    @Test
    void getReceives_returnsEmptyList_whenNoReceives() {
        when(purchaseOrderRepository.findById(1L)).thenReturn(Optional.of(po(1L, "ABCDEFGHIJK")));
        when(receivePoRepository.findByPurchaseOrderIdOrderByCreatedDateDesc(1L)).thenReturn(List.of());

        assertThat(purchaseOrderService.getReceives(1L)).isEmpty();
    }

    // --- create ---

    @Test
    void create_savesPoWithPendingStatus() {
        LookupStatusMaster pending = status("PENDING");
        when(supplierService.findById(1L)).thenReturn(supplier(1L));
        when(lookupService.findByCodeAndGroup("PENDING", "PO_STATUS")).thenReturn(pending);
        when(purchaseOrderRepository.existsByCode(anyString())).thenReturn(false);
        when(purchaseOrderRepository.save(any())).thenAnswer(inv -> withId(inv.getArgument(0), 1L));
        when(productRepository.findById(10L)).thenReturn(Optional.of(product(10L, 50)));
        when(purchaseOrderItemRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(purchaseOrderItemRepository.findByPurchaseOrderId(anyLong())).thenReturn(List.of());

        purchaseOrderService.create(request(1L, List.of(itemReq(10L, 5, "100.00"))));

        ArgumentCaptor<PurchaseOrder> captor = ArgumentCaptor.forClass(PurchaseOrder.class);
        verify(purchaseOrderRepository, atLeastOnce()).save(captor.capture());
        assertThat(captor.getAllValues()).anyMatch(p -> pending.equals(p.getStatus()));
    }

    @Test
    void create_calculatesCorrectTotals() {
        when(supplierService.findById(1L)).thenReturn(supplier(1L));
        when(lookupService.findByCodeAndGroup("PENDING", "PO_STATUS")).thenReturn(status("PENDING"));
        when(purchaseOrderRepository.existsByCode(anyString())).thenReturn(false);
        when(purchaseOrderRepository.save(any())).thenAnswer(inv -> withId(inv.getArgument(0), 1L));
        when(productRepository.findById(10L)).thenReturn(Optional.of(product(10L, 50)));
        when(productRepository.findById(20L)).thenReturn(Optional.of(product(20L, 30)));
        when(purchaseOrderItemRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(purchaseOrderItemRepository.findByPurchaseOrderId(anyLong())).thenReturn(List.of());

        // 3 × 100.00 + 2 × 50.00 = 400.00, totalQty = 5
        purchaseOrderService.create(request(1L, List.of(
                itemReq(10L, 3, "100.00"),
                itemReq(20L, 2, "50.00")
        )));

        ArgumentCaptor<PurchaseOrder> captor = ArgumentCaptor.forClass(PurchaseOrder.class);
        verify(purchaseOrderRepository, atLeastOnce()).save(captor.capture());
        List<PurchaseOrder> allSaved = captor.getAllValues();
        PurchaseOrder last = allSaved.get(allSaved.size() - 1);
        assertThat(last.getTotalAmount()).isEqualByComparingTo("400.00");
        assertThat(last.getTotalQuantity()).isEqualTo(5);
    }

    @Test
    void create_stampsPoAndAllItemsWithCreateTool() {
        when(supplierService.findById(1L)).thenReturn(supplier(1L));
        when(lookupService.findByCodeAndGroup("PENDING", "PO_STATUS")).thenReturn(status("PENDING"));
        when(purchaseOrderRepository.existsByCode(anyString())).thenReturn(false);
        when(purchaseOrderRepository.save(any())).thenAnswer(inv -> withId(inv.getArgument(0), 1L));
        when(productRepository.findById(10L)).thenReturn(Optional.of(product(10L, 50)));
        when(productRepository.findById(20L)).thenReturn(Optional.of(product(20L, 30)));
        when(purchaseOrderItemRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(purchaseOrderItemRepository.findByPurchaseOrderId(anyLong())).thenReturn(List.of());

        purchaseOrderService.create(request(1L, List.of(
                itemReq(10L, 3, "100.00"),
                itemReq(20L, 2, "50.00")
        )));

        // 1 PO + 2 items = 3 createTool.stamp calls
        verify(createTool, times(3)).stamp(any());
    }

    @Test
    void create_retriesCodeGeneration_whenCodeCollides() {
        when(supplierService.findById(1L)).thenReturn(supplier(1L));
        when(lookupService.findByCodeAndGroup("PENDING", "PO_STATUS")).thenReturn(status("PENDING"));
        when(purchaseOrderRepository.existsByCode(anyString())).thenReturn(true).thenReturn(false);
        when(purchaseOrderRepository.save(any())).thenAnswer(inv -> withId(inv.getArgument(0), 1L));
        when(productRepository.findById(10L)).thenReturn(Optional.of(product(10L, 50)));
        when(purchaseOrderItemRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(purchaseOrderItemRepository.findByPurchaseOrderId(anyLong())).thenReturn(List.of());

        purchaseOrderService.create(request(1L, List.of(itemReq(10L, 1, "10.00"))));

        verify(purchaseOrderRepository, atLeast(2)).existsByCode(anyString());
    }

    @Test
    void create_throwsException_whenProductNotFound() {
        when(supplierService.findById(1L)).thenReturn(supplier(1L));
        when(lookupService.findByCodeAndGroup("PENDING", "PO_STATUS")).thenReturn(status("PENDING"));
        when(purchaseOrderRepository.existsByCode(anyString())).thenReturn(false);
        when(purchaseOrderRepository.save(any())).thenAnswer(inv -> withId(inv.getArgument(0), 1L));
        when(productRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> purchaseOrderService.create(request(1L, List.of(itemReq(99L, 1, "10.00")))))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("99");
    }

    // --- receive ---

    @Test
    void receive_throwsException_whenStatusIsReceived() {
        PurchaseOrder po = po(1L, "ABCDEFGHIJK");
        po.setStatus(status("RECEIVED"));
        when(purchaseOrderRepository.findById(1L)).thenReturn(Optional.of(po));

        assertThatThrownBy(() -> purchaseOrderService.receive(1L, receiveReq(List.of())))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("RECEIVED");
    }

    @Test
    void receive_throwsException_whenStatusIsCancelled() {
        PurchaseOrder po = po(1L, "ABCDEFGHIJK");
        po.setStatus(status("CANCELLED"));
        when(purchaseOrderRepository.findById(1L)).thenReturn(Optional.of(po));

        assertThatThrownBy(() -> purchaseOrderService.receive(1L, receiveReq(List.of())))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("CANCELLED");
    }

    @Test
    void receive_throwsException_whenItemNotFound() {
        PurchaseOrder po = po(1L, "ABCDEFGHIJK");
        po.setStatus(status("PENDING"));
        when(purchaseOrderRepository.findById(1L)).thenReturn(Optional.of(po));
        when(receivePoRepository.existsByCode(anyString())).thenReturn(false);
        when(receivePoRepository.save(any())).thenAnswer(inv -> withId(inv.getArgument(0), 1L));
        when(purchaseOrderItemRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> purchaseOrderService.receive(1L, receiveReq(List.of(receiveItem(99L, 5)))))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("99");
    }

    @Test
    void receive_throwsException_whenItemBelongsToDifferentPo() {
        PurchaseOrder po = po(1L, "ABCDEFGHIJK");
        po.setStatus(status("PENDING"));
        PurchaseOrder otherPo = po(2L, "OTHERPOCOD1");
        PurchaseOrderItem item = item(10L, otherPo, 5, 0);

        when(purchaseOrderRepository.findById(1L)).thenReturn(Optional.of(po));
        when(receivePoRepository.existsByCode(anyString())).thenReturn(false);
        when(receivePoRepository.save(any())).thenAnswer(inv -> withId(inv.getArgument(0), 1L));
        when(purchaseOrderItemRepository.findById(10L)).thenReturn(Optional.of(item));

        assertThatThrownBy(() -> purchaseOrderService.receive(1L, receiveReq(List.of(receiveItem(10L, 3)))))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("10");
    }

    @Test
    void receive_throwsException_whenQuantityExceedsRemaining() {
        PurchaseOrder po = po(1L, "ABCDEFGHIJK");
        po.setStatus(status("PENDING"));
        PurchaseOrderItem item = item(10L, po, 5, 2); // remaining = 3

        when(purchaseOrderRepository.findById(1L)).thenReturn(Optional.of(po));
        when(receivePoRepository.existsByCode(anyString())).thenReturn(false);
        when(receivePoRepository.save(any())).thenAnswer(inv -> withId(inv.getArgument(0), 1L));
        when(purchaseOrderItemRepository.findById(10L)).thenReturn(Optional.of(item));

        assertThatThrownBy(() -> purchaseOrderService.receive(1L, receiveReq(List.of(receiveItem(10L, 4)))))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("remaining");
    }

    @Test
    void receive_setsStatusToPartial_whenNotAllItemsFullyReceived() {
        PurchaseOrder po = po(1L, "ABCDEFGHIJK");
        po.setStatus(status("PENDING"));
        PurchaseOrderItem item1 = item(10L, po, 10, 0);
        PurchaseOrderItem item2 = item(20L, po, 10, 0);
        item1.setProduct(product(100L, 50));
        LookupStatusMaster partialStatus = status("PARTIAL");

        when(purchaseOrderRepository.findById(1L)).thenReturn(Optional.of(po));
        when(receivePoRepository.existsByCode(anyString())).thenReturn(false);
        when(receivePoRepository.save(any())).thenAnswer(inv -> withId(inv.getArgument(0), 1L));
        when(purchaseOrderItemRepository.findById(10L)).thenReturn(Optional.of(item1));
        // item2 stays at 0 → not all received
        when(purchaseOrderItemRepository.findByPurchaseOrderId(1L)).thenReturn(List.of(item1, item2));
        when(lookupService.findByCodeAndGroup("PARTIAL", "PO_STATUS")).thenReturn(partialStatus);
        when(purchaseOrderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        purchaseOrderService.receive(1L, receiveReq(List.of(receiveItem(10L, 5))));

        ArgumentCaptor<PurchaseOrder> captor = ArgumentCaptor.forClass(PurchaseOrder.class);
        verify(purchaseOrderRepository, atLeastOnce()).save(captor.capture());
        List<PurchaseOrder> allSaved = captor.getAllValues();
        assertThat(allSaved.get(allSaved.size() - 1).getStatus()).isEqualTo(partialStatus);
    }

    @Test
    void receive_setsStatusToReceived_whenAllItemsFullyReceived() {
        PurchaseOrder po = po(1L, "ABCDEFGHIJK");
        po.setStatus(status("PENDING"));
        PurchaseOrderItem item = item(10L, po, 5, 0);
        item.setProduct(product(100L, 50));
        LookupStatusMaster receivedStatus = status("RECEIVED");

        when(purchaseOrderRepository.findById(1L)).thenReturn(Optional.of(po));
        when(receivePoRepository.existsByCode(anyString())).thenReturn(false);
        when(receivePoRepository.save(any())).thenAnswer(inv -> withId(inv.getArgument(0), 1L));
        when(purchaseOrderItemRepository.findById(10L)).thenReturn(Optional.of(item));
        // The service mutates item.receivedQuantity in-place before calling findByPurchaseOrderId
        when(purchaseOrderItemRepository.findByPurchaseOrderId(1L)).thenReturn(List.of(item));
        when(lookupService.findByCodeAndGroup("RECEIVED", "PO_STATUS")).thenReturn(receivedStatus);
        when(purchaseOrderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        purchaseOrderService.receive(1L, receiveReq(List.of(receiveItem(10L, 5))));

        ArgumentCaptor<PurchaseOrder> captor = ArgumentCaptor.forClass(PurchaseOrder.class);
        verify(purchaseOrderRepository, atLeastOnce()).save(captor.capture());
        List<PurchaseOrder> allSaved = captor.getAllValues();
        assertThat(allSaved.get(allSaved.size() - 1).getStatus()).isEqualTo(receivedStatus);
    }

    @Test
    void receive_incrementsProductStock() {
        PurchaseOrder po = po(1L, "ABCDEFGHIJK");
        po.setStatus(status("PENDING"));
        PurchaseOrderItem item = item(10L, po, 10, 0);
        Product product = product(100L, 20);
        item.setProduct(product);

        when(purchaseOrderRepository.findById(1L)).thenReturn(Optional.of(po));
        when(receivePoRepository.existsByCode(anyString())).thenReturn(false);
        when(receivePoRepository.save(any())).thenAnswer(inv -> withId(inv.getArgument(0), 1L));
        when(purchaseOrderItemRepository.findById(10L)).thenReturn(Optional.of(item));
        when(purchaseOrderItemRepository.findByPurchaseOrderId(1L)).thenReturn(List.of(item));
        when(lookupService.findByCodeAndGroup(anyString(), eq("PO_STATUS"))).thenReturn(status("PARTIAL"));
        when(purchaseOrderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        purchaseOrderService.receive(1L, receiveReq(List.of(receiveItem(10L, 7))));

        assertThat(product.getStock()).isEqualTo(27); // 20 + 7
        verify(productRepository).save(product);
    }

    @Test
    void receive_skipsItems_whenQuantityIsZeroOrNull() {
        PurchaseOrder po = po(1L, "ABCDEFGHIJK");
        po.setStatus(status("PENDING"));

        when(purchaseOrderRepository.findById(1L)).thenReturn(Optional.of(po));
        when(receivePoRepository.existsByCode(anyString())).thenReturn(false);
        when(receivePoRepository.save(any())).thenAnswer(inv -> withId(inv.getArgument(0), 1L));
        when(purchaseOrderItemRepository.findByPurchaseOrderId(1L)).thenReturn(List.of());

        ReceiveItemRequest zero = new ReceiveItemRequest();
        zero.setItemId(10L);
        zero.setQuantityReceived(0);

        purchaseOrderService.receive(1L, receiveReq(List.of(zero)));

        verify(purchaseOrderItemRepository, never()).findById(any());
        verify(productRepository, never()).save(any());
    }

    @Test
    void receive_createsReceivePoWithNotes() {
        PurchaseOrder po = po(1L, "ABCDEFGHIJK");
        po.setStatus(status("PENDING"));
        PurchaseOrderItem item = item(10L, po, 5, 0);
        item.setProduct(product(100L, 10));

        when(purchaseOrderRepository.findById(1L)).thenReturn(Optional.of(po));
        when(receivePoRepository.existsByCode(anyString())).thenReturn(false);
        when(receivePoRepository.save(any())).thenAnswer(inv -> withId(inv.getArgument(0), 1L));
        when(purchaseOrderItemRepository.findById(10L)).thenReturn(Optional.of(item));
        when(purchaseOrderItemRepository.findByPurchaseOrderId(1L)).thenReturn(List.of(item));
        when(lookupService.findByCodeAndGroup(anyString(), eq("PO_STATUS"))).thenReturn(status("RECEIVED"));
        when(purchaseOrderRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ReceivePurchaseOrderRequest req = receiveReq(List.of(receiveItem(10L, 5)));
        req.setNotes("test note");
        purchaseOrderService.receive(1L, req);

        ArgumentCaptor<com.kritsanas.shopping.model.purchase.ReceivePo> captor =
                ArgumentCaptor.forClass(com.kritsanas.shopping.model.purchase.ReceivePo.class);
        verify(receivePoRepository).save(captor.capture());
        assertThat(captor.getValue().getNotes()).isEqualTo("test note");
    }

    // --- delete ---

    @Test
    void delete_stampsAndSaves() {
        PurchaseOrder po = po(1L, "ABCDEFGHIJK");
        when(purchaseOrderRepository.findById(1L)).thenReturn(Optional.of(po));

        purchaseOrderService.delete(1L);

        verify(deleteTool).stamp(po);
        verify(purchaseOrderRepository).save(po);
    }

    @Test
    void delete_throwsException_whenNotFound() {
        when(purchaseOrderRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> purchaseOrderService.delete(99L))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("99");
    }

    // --- helpers ---

    private PurchaseOrder po(Long id, String code) {
        PurchaseOrder po = new PurchaseOrder();
        po.setId(id);
        po.setCode(code);
        po.setTotalAmount(BigDecimal.ZERO);
        po.setTotalQuantity(0);
        return po;
    }

    private PurchaseOrderItem item(Long id, PurchaseOrder po, int ordered, int received) {
        PurchaseOrderItem item = new PurchaseOrderItem();
        item.setId(id);
        item.setPurchaseOrder(po);
        item.setOrderedQuantity(ordered);
        item.setReceivedQuantity(received);
        item.setUnitCost(BigDecimal.TEN);
        item.setSubtotal(BigDecimal.TEN.multiply(BigDecimal.valueOf(ordered)));
        return item;
    }

    private Product product(Long id, int stock) {
        Product p = new Product();
        p.setId(id);
        p.setCode("PROD" + id + "COD");
        p.setStock(stock);
        return p;
    }

    private Supplier supplier(Long id) {
        Supplier s = new Supplier();
        s.setId(id);
        s.setName("Test Supplier");
        return s;
    }

    private LookupStatusMaster status(String code) {
        LookupStatusMaster s = new LookupStatusMaster();
        s.setCode(code);
        s.setName(code);
        return s;
    }

    private PurchaseOrderRequest request(Long supplierId, List<PurchaseOrderItemRequest> items) {
        PurchaseOrderRequest req = new PurchaseOrderRequest();
        req.setSupplierId(supplierId);
        req.setItems(items);
        return req;
    }

    private PurchaseOrderItemRequest itemReq(Long productId, int qty, String unitCost) {
        PurchaseOrderItemRequest req = new PurchaseOrderItemRequest();
        req.setProductId(productId);
        req.setOrderedQuantity(qty);
        req.setUnitCost(new BigDecimal(unitCost));
        return req;
    }

    private ReceivePurchaseOrderRequest receiveReq(List<ReceiveItemRequest> items) {
        ReceivePurchaseOrderRequest req = new ReceivePurchaseOrderRequest();
        req.setItems(items);
        return req;
    }

    private ReceiveItemRequest receiveItem(Long itemId, int qty) {
        ReceiveItemRequest req = new ReceiveItemRequest();
        req.setItemId(itemId);
        req.setQuantityReceived(qty);
        return req;
    }

    @SuppressWarnings("unchecked")
    private <T extends com.kritsanas.shopping.model.common.BaseModel> T withId(T entity, Long id) {
        entity.setId(id);
        return entity;
    }
}
