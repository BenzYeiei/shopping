package com.kritsanas.shopping.purchase.service;

import com.kritsanas.shopping.purchase.dto.request.PurchaseOrderItemRequest;
import com.kritsanas.shopping.purchase.dto.request.PurchaseOrderRequest;
import com.kritsanas.shopping.purchase.dto.request.ReceivePurchaseOrderRequest;
import com.kritsanas.shopping.purchase.dto.response.*;
import com.kritsanas.shopping.product.jpa.ProductRepository;
import com.kritsanas.shopping.purchase.jpa.PurchaseOrderItemRepository;
import com.kritsanas.shopping.purchase.jpa.PurchaseOrderRepository;
import com.kritsanas.shopping.purchase.jpa.ReceivePoItemRepository;
import com.kritsanas.shopping.purchase.jpa.ReceivePoRepository;
import com.kritsanas.shopping.user.jpa.UserRepository;
import com.kritsanas.shopping.model.product.Product;
import com.kritsanas.shopping.model.purchase.PurchaseOrder;
import com.kritsanas.shopping.model.purchase.PurchaseOrderItem;
import com.kritsanas.shopping.model.purchase.ReceivePo;
import com.kritsanas.shopping.model.purchase.ReceivePoItem;
import com.kritsanas.shopping.shared.service.tool.CreateTool;
import com.kritsanas.shopping.shared.service.tool.DeleteTool;
import com.kritsanas.shopping.shared.service.tool.UpdateTool;
import com.kritsanas.shopping.supplier.service.SupplierService;
import com.kritsanas.shopping.lookup.service.LookupStatusMasterService;
import com.kritsanas.shopping.product.dto.response.ProductResponse;
import com.kritsanas.shopping.supplier.dto.response.SupplierResponse;
import com.kritsanas.shopping.lookup.dto.response.LookupStatusResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PurchaseOrderService {

    private static final String CODE_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789_-";
    private static final int CODE_LENGTH = 11;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final PurchaseOrderRepository purchaseOrderRepository;
    private final PurchaseOrderItemRepository purchaseOrderItemRepository;
    private final ReceivePoRepository receivePoRepository;
    private final ReceivePoItemRepository receivePoItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final SupplierService supplierService;
    private final LookupStatusMasterService lookupService;
    private final CreateTool createTool;
    private final UpdateTool updateTool;
    private final DeleteTool deleteTool;

    public List<PurchaseOrderResponse> readAll() {
        return purchaseOrderRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    public PurchaseOrderResponse readOne(Long id) {
        return toResponse(findById(id));
    }

    public List<ReceivePoResponse> getReceives(Long poId) {
        findById(poId);
        return receivePoRepository.findByPurchaseOrderIdOrderByCreatedDateDesc(poId)
                .stream()
                .map(this::toReceivePoResponse)
                .toList();
    }

    @Transactional
    public PurchaseOrderResponse create(PurchaseOrderRequest request) {
        PurchaseOrder po = PurchaseOrder.builder()
                .code(generateCode())
                .supplier(supplierService.findById(request.getSupplierId()))
                .status(lookupService.findByCodeAndGroup("PENDING", "PO_STATUS"))
                .totalAmount(BigDecimal.ZERO)
                .totalQuantity(0)
                .build();
        createTool.stamp(po);
        po = purchaseOrderRepository.save(po);

        List<PurchaseOrderItem> items = saveItems(request.getItems(), po);

        po.setTotalAmount(calcTotalAmount(items));
        po.setTotalQuantity(calcTotalQuantity(items));
        purchaseOrderRepository.save(po);

        return toResponse(po);
    }

    @Transactional
    public PurchaseOrderResponse receive(Long id, ReceivePurchaseOrderRequest request) {
        PurchaseOrder po = findById(id);

        String currentStatus = po.getStatus().getCode();
        if ("RECEIVED".equals(currentStatus) || "CANCELLED".equals(currentStatus)) {
            throw new RuntimeException("Cannot receive PO with status: " + currentStatus);
        }

        ReceivePo receivePo = ReceivePo.builder()
                .code(generateReceiveCode())
                .purchaseOrder(po)
                .notes(request.getNotes())
                .build();
        createTool.stamp(receivePo);
        final ReceivePo savedReceivePo = receivePoRepository.save(receivePo);

        request.getItems().forEach(itemReq -> {
            if (itemReq.getQuantityReceived() == null || itemReq.getQuantityReceived() <= 0) return;

            PurchaseOrderItem item = purchaseOrderItemRepository.findById(itemReq.getItemId())
                    .orElseThrow(() -> new RuntimeException("PO item not found: " + itemReq.getItemId()));

            if (!item.getPurchaseOrder().getId().equals(id)) {
                throw new RuntimeException("Item " + itemReq.getItemId() + " does not belong to PO " + id);
            }

            int remaining = item.getOrderedQuantity() - item.getReceivedQuantity();
            if (itemReq.getQuantityReceived() > remaining) {
                throw new RuntimeException("Quantity " + itemReq.getQuantityReceived()
                        + " exceeds remaining " + remaining + " for item " + itemReq.getItemId());
            }

            ReceivePoItem receivePoItem = ReceivePoItem.builder()
                    .receivePo(savedReceivePo)
                    .purchaseOrderItem(item)
                    .quantityReceived(itemReq.getQuantityReceived())
                    .build();
            createTool.stamp(receivePoItem);
            receivePoItemRepository.save(receivePoItem);

            Product product = item.getProduct();
            product.setStock(product.getStock() + itemReq.getQuantityReceived());
            productRepository.save(product);

            item.setReceivedQuantity(item.getReceivedQuantity() + itemReq.getQuantityReceived());
            updateTool.stamp(item);
            purchaseOrderItemRepository.save(item);
        });

        List<PurchaseOrderItem> allItems = purchaseOrderItemRepository.findByPurchaseOrderId(id);
        boolean allReceived = allItems.stream()
                .allMatch(i -> i.getReceivedQuantity().equals(i.getOrderedQuantity()));

        String newStatus = allReceived ? "RECEIVED" : "PARTIAL";
        po.setStatus(lookupService.findByCodeAndGroup(newStatus, "PO_STATUS"));
        updateTool.stamp(po);
        purchaseOrderRepository.save(po);

        return toResponse(po);
    }

    public void delete(Long id) {
        PurchaseOrder po = findById(id);
        deleteTool.stamp(po);
        purchaseOrderRepository.save(po);
    }

    public PurchaseOrder findById(Long id) {
        return purchaseOrderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("PurchaseOrder not found: " + id));
    }

    private List<PurchaseOrderItem> saveItems(List<PurchaseOrderItemRequest> requests, PurchaseOrder po) {
        return requests.stream().map(req -> {
            Product product = productRepository.findById(req.getProductId())
                    .orElseThrow(() -> new RuntimeException("Product not found: " + req.getProductId()));
            BigDecimal subtotal = req.getUnitCost().multiply(BigDecimal.valueOf(req.getOrderedQuantity()));
            PurchaseOrderItem item = PurchaseOrderItem.builder()
                    .purchaseOrder(po)
                    .product(product)
                    .orderedQuantity(req.getOrderedQuantity())
                    .receivedQuantity(0)
                    .unitCost(req.getUnitCost())
                    .subtotal(subtotal)
                    .build();
            createTool.stamp(item);
            return purchaseOrderItemRepository.save(item);
        }).toList();
    }

    private BigDecimal calcTotalAmount(List<PurchaseOrderItem> items) {
        return items.stream()
                .map(PurchaseOrderItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private int calcTotalQuantity(List<PurchaseOrderItem> items) {
        return items.stream().mapToInt(PurchaseOrderItem::getOrderedQuantity).sum();
    }

    private String generateCode() {
        String code;
        do {
            StringBuilder sb = new StringBuilder(CODE_LENGTH);
            for (int i = 0; i < CODE_LENGTH; i++) {
                sb.append(CODE_CHARS.charAt(RANDOM.nextInt(CODE_CHARS.length())));
            }
            code = sb.toString();
        } while (purchaseOrderRepository.existsByCode(code));
        return code;
    }

    private String generateReceiveCode() {
        String code;
        do {
            StringBuilder sb = new StringBuilder(CODE_LENGTH);
            for (int i = 0; i < CODE_LENGTH; i++) {
                sb.append(CODE_CHARS.charAt(RANDOM.nextInt(CODE_CHARS.length())));
            }
            code = sb.toString();
        } while (receivePoRepository.existsByCode(code));
        return code;
    }

    private ReceivePoResponse toReceivePoResponse(ReceivePo rp) {
        String username = rp.getCreatedBy() != null
                ? userRepository.findById(rp.getCreatedBy()).map(u -> u.getUsername()).orElse(null)
                : null;
        List<ReceivePoItemResponse> items = receivePoItemRepository.findByReceivePoId(rp.getId())
                .stream()
                .map(this::toReceivePoItemResponse)
                .toList();
        return ReceivePoResponse.builder()
                .id(rp.getId())
                .code(rp.getCode())
                .receivedDate(rp.getCreatedDate())
                .receivedByUsername(username)
                .notes(rp.getNotes())
                .items(items)
                .build();
    }

    private ReceivePoItemResponse toReceivePoItemResponse(ReceivePoItem rpi) {
        return ReceivePoItemResponse.builder()
                .id(rpi.getId())
                .product(rpi.getPurchaseOrderItem() != null
                        ? toProductResponse(rpi.getPurchaseOrderItem().getProduct())
                        : null)
                .quantityReceived(rpi.getQuantityReceived())
                .build();
    }

    private PurchaseOrderResponse toResponse(PurchaseOrder po) {
        List<PurchaseOrderItem> items = purchaseOrderItemRepository.findByPurchaseOrderId(po.getId());
        return PurchaseOrderResponse.builder()
                .id(po.getId())
                .code(po.getCode())
                .status(lookupService.toResponse(po.getStatus()))
                .supplier(toSupplierResponse(po.getSupplier()))
                .totalAmount(po.getTotalAmount())
                .totalQuantity(po.getTotalQuantity())
                .items(items.stream().map(this::toItemResponse).toList())
                .activeFlag(po.getActiveFlag())
                .build();
    }

    private PurchaseOrderItemResponse toItemResponse(PurchaseOrderItem item) {
        return PurchaseOrderItemResponse.builder()
                .id(item.getId())
                .product(toProductResponse(item.getProduct()))
                .orderedQuantity(item.getOrderedQuantity())
                .receivedQuantity(item.getReceivedQuantity())
                .unitCost(item.getUnitCost())
                .subtotal(item.getSubtotal())
                .activeFlag(item.getActiveFlag())
                .build();
    }

    private SupplierResponse toSupplierResponse(com.kritsanas.shopping.model.supplier.Supplier s) {
        if (s == null) return null;
        return SupplierResponse.builder()
                .id(s.getId())
                .code(s.getCode())
                .name(s.getName())
                .contact(s.getContact())
                .address(s.getAddress())
                .taxId(s.getTaxId())
                .paymentTerms(s.getPaymentTerms())
                .activeFlag(s.getActiveFlag())
                .build();
    }

    private ProductResponse toProductResponse(Product p) {
        if (p == null) return null;
        return ProductResponse.builder()
                .id(p.getId())
                .code(p.getCode())
                .name(p.getName())
                .price(p.getPrice())
                .stock(p.getStock())
                .activeFlag(p.getActiveFlag())
                .build();
    }
}
