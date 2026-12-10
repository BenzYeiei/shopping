package com.kritsanas.shopping.supplier.service;

import com.kritsanas.shopping.supplier.dto.request.SupplierRequest;
import com.kritsanas.shopping.supplier.dto.response.SupplierResponse;
import com.kritsanas.shopping.supplier.jpa.SupplierRepository;
import com.kritsanas.shopping.model.supplier.Supplier;
import com.kritsanas.shopping.shared.service.tool.CreateTool;
import com.kritsanas.shopping.shared.service.tool.DeleteTool;
import com.kritsanas.shopping.shared.service.tool.UpdateTool;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SupplierService {

    private final SupplierRepository supplierRepository;
    private final CreateTool createTool;
    private final UpdateTool updateTool;
    private final DeleteTool deleteTool;

    public List<SupplierResponse> readAll() {
        return supplierRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    public SupplierResponse readOne(Long id) {
        return toResponse(findById(id));
    }

    public SupplierResponse create(SupplierRequest request) {
        Supplier supplier = Supplier.builder()
                .code(request.getCode())
                .name(request.getName())
                .contact(request.getContact())
                .address(request.getAddress())
                .taxId(request.getTaxId())
                .paymentTerms(request.getPaymentTerms())
                .build();
        createTool.stamp(supplier);
        return toResponse(supplierRepository.save(supplier));
    }

    public void update(Long id, SupplierRequest request) {
        Supplier supplier = findById(id);
        supplier.setCode(request.getCode());
        supplier.setName(request.getName());
        supplier.setContact(request.getContact());
        supplier.setAddress(request.getAddress());
        supplier.setTaxId(request.getTaxId());
        supplier.setPaymentTerms(request.getPaymentTerms());
        updateTool.stamp(supplier);
        supplierRepository.save(supplier);
    }

    public void delete(Long id) {
        Supplier supplier = findById(id);
        deleteTool.stamp(supplier);
        supplierRepository.save(supplier);
    }

    public Supplier findById(Long id) {
        return supplierRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Supplier not found: " + id));
    }

    private SupplierResponse toResponse(Supplier supplier) {
        return SupplierResponse.builder()
                .id(supplier.getId())
                .code(supplier.getCode())
                .name(supplier.getName())
                .contact(supplier.getContact())
                .address(supplier.getAddress())
                .taxId(supplier.getTaxId())
                .paymentTerms(supplier.getPaymentTerms())
                .activeFlag(supplier.getActiveFlag())
                .build();
    }
}
