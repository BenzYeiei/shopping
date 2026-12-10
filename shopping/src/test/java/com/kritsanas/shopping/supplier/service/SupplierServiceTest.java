package com.kritsanas.shopping.supplier.service;

import com.kritsanas.shopping.supplier.dto.request.SupplierRequest;
import com.kritsanas.shopping.supplier.dto.response.SupplierResponse;
import com.kritsanas.shopping.supplier.jpa.SupplierRepository;
import com.kritsanas.shopping.model.supplier.Supplier;
import com.kritsanas.shopping.shared.service.tool.CreateTool;
import com.kritsanas.shopping.shared.service.tool.DeleteTool;
import com.kritsanas.shopping.shared.service.tool.UpdateTool;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SupplierServiceTest {

    @Mock private SupplierRepository supplierRepository;
    @Mock private CreateTool createTool;
    @Mock private UpdateTool updateTool;
    @Mock private DeleteTool deleteTool;

    @InjectMocks
    private SupplierService supplierService;

    // --- readAll ---

    @Test
    void readAll_returnsEmptyList_whenNoSuppliers() {
        when(supplierRepository.findAll()).thenReturn(List.of());

        assertThat(supplierService.readAll()).isEmpty();
    }

    @Test
    void readAll_returnsMappedResponses() {
        Supplier s = supplier(1L, "SUP001", "ACME Corp");
        s.setActiveFlag(true);
        when(supplierRepository.findAll()).thenReturn(List.of(s));

        List<SupplierResponse> result = supplierService.readAll();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getId()).isEqualTo(1L);
        assertThat(result.get(0).getCode()).isEqualTo("SUP001");
        assertThat(result.get(0).getName()).isEqualTo("ACME Corp");
        assertThat(result.get(0).getActiveFlag()).isTrue();
    }

    @Test
    void readAll_mapsAllFields() {
        Supplier s = supplier(2L, "SUP002", "BetaCo");
        s.setContact("0812345678");
        s.setAddress("123 Bangkok");
        s.setTaxId("1234567890123");
        s.setPaymentTerms("NET30");
        when(supplierRepository.findAll()).thenReturn(List.of(s));

        SupplierResponse result = supplierService.readAll().get(0);

        assertThat(result.getContact()).isEqualTo("0812345678");
        assertThat(result.getAddress()).isEqualTo("123 Bangkok");
        assertThat(result.getTaxId()).isEqualTo("1234567890123");
        assertThat(result.getPaymentTerms()).isEqualTo("NET30");
    }

    // --- readOne ---

    @Test
    void readOne_returnsResponse_whenFound() {
        when(supplierRepository.findById(1L)).thenReturn(Optional.of(supplier(1L, "SUP001", "ACME")));

        SupplierResponse result = supplierService.readOne(1L);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getCode()).isEqualTo("SUP001");
    }

    @Test
    void readOne_throwsException_whenNotFound() {
        when(supplierRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> supplierService.readOne(99L))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("99");
    }

    // --- create ---

    @Test
    void create_stampsAndSavesSupplier() {
        when(supplierRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        supplierService.create(request("SUP003", "NewCo"));

        verify(createTool).stamp(any(Supplier.class));
        verify(supplierRepository).save(any(Supplier.class));
    }

    @Test
    void create_setsAllFields() {
        when(supplierRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        SupplierRequest req = request("SUP003", "NewCo");
        req.setContact("0899999999");
        req.setAddress("456 Chiang Mai");
        req.setTaxId("9876543210123");
        req.setPaymentTerms("NET60");

        supplierService.create(req);

        verify(supplierRepository).save(argThat(s ->
                "SUP003".equals(s.getCode()) &&
                "NewCo".equals(s.getName()) &&
                "0899999999".equals(s.getContact()) &&
                "456 Chiang Mai".equals(s.getAddress()) &&
                "9876543210123".equals(s.getTaxId()) &&
                "NET60".equals(s.getPaymentTerms())
        ));
    }

    @Test
    void create_returnsResponseWithSavedData() {
        when(supplierRepository.save(any())).thenAnswer(inv -> {
            Supplier s = inv.getArgument(0);
            s.setId(5L);
            return s;
        });

        SupplierResponse result = supplierService.create(request("SUP005", "FiveCo"));

        assertThat(result.getId()).isEqualTo(5L);
        assertThat(result.getCode()).isEqualTo("SUP005");
        assertThat(result.getName()).isEqualTo("FiveCo");
    }

    // --- update ---

    @Test
    void update_updatesAllFieldsAndSaves() {
        Supplier existing = supplier(1L, "OLD001", "Old Name");
        when(supplierRepository.findById(1L)).thenReturn(Optional.of(existing));

        SupplierRequest req = request("NEW001", "New Name");
        req.setContact("0811111111");
        req.setAddress("789 Phuket");
        req.setTaxId("1111111111111");
        req.setPaymentTerms("NET45");

        supplierService.update(1L, req);

        assertThat(existing.getCode()).isEqualTo("NEW001");
        assertThat(existing.getName()).isEqualTo("New Name");
        assertThat(existing.getContact()).isEqualTo("0811111111");
        assertThat(existing.getAddress()).isEqualTo("789 Phuket");
        assertThat(existing.getTaxId()).isEqualTo("1111111111111");
        assertThat(existing.getPaymentTerms()).isEqualTo("NET45");
        verify(updateTool).stamp(existing);
        verify(supplierRepository).save(existing);
    }

    @Test
    void update_throwsException_whenNotFound() {
        when(supplierRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> supplierService.update(99L, request("X", "Y")))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("99");
    }

    // --- delete ---

    @Test
    void delete_stampsAndSaves() {
        Supplier s = supplier(1L, "SUP001", "ACME");
        when(supplierRepository.findById(1L)).thenReturn(Optional.of(s));

        supplierService.delete(1L);

        verify(deleteTool).stamp(s);
        verify(supplierRepository).save(s);
    }

    @Test
    void delete_throwsException_whenNotFound() {
        when(supplierRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> supplierService.delete(99L))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("99");
    }

    // --- helpers ---

    private Supplier supplier(Long id, String code, String name) {
        Supplier s = new Supplier();
        s.setId(id);
        s.setCode(code);
        s.setName(name);
        return s;
    }

    private SupplierRequest request(String code, String name) {
        SupplierRequest req = new SupplierRequest();
        req.setCode(code);
        req.setName(name);
        return req;
    }
}
