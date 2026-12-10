package com.kritsanas.shopping.lookup.service;

import com.kritsanas.shopping.lookup.dto.response.LookupStatusResponse;
import com.kritsanas.shopping.lookup.jpa.LookupStatusMasterRepository;
import com.kritsanas.shopping.model.lookup.LookupStatusMaster;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LookupStatusMasterService {

    private final LookupStatusMasterRepository repo;

    public List<LookupStatusResponse> getByParentCode(String parentCode) {
        return repo.findByParent_CodeAndActiveFlag(parentCode, true)
                .stream()
                .sorted(Comparator.comparingInt(l -> l.getSortOrder() != null ? l.getSortOrder() : 999))
                .map(this::toResponse)
                .toList();
    }

    public LookupStatusMaster findById(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new RuntimeException("Status not found: " + id));
    }

    public LookupStatusMaster findByCode(String code) {
        return repo.findByCode(code)
                .orElseThrow(() -> new RuntimeException("Status not found: " + code));
    }

    public LookupStatusMaster findByCodeAndGroup(String code, String parentCode) {
        return repo.findByCodeAndParent_Code(code, parentCode)
                .orElseThrow(() -> new RuntimeException("Status not found: " + code + " in group " + parentCode));
    }

    public LookupStatusResponse toResponse(LookupStatusMaster status) {
        if (status == null) return null;
        return LookupStatusResponse.builder()
                .id(status.getId())
                .code(status.getCode())
                .name(status.getName())
                .sortOrder(status.getSortOrder())
                .build();
    }
}
