package com.kritsanas.shopping.lookup.api;

import com.kritsanas.shopping.lookup.dto.response.LookupStatusResponse;
import com.kritsanas.shopping.lookup.service.LookupStatusMasterService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/v1/lookup")
@RequiredArgsConstructor
public class LookupController {

    private final LookupStatusMasterService service;

    @GetMapping("/{parentCode}")
    public ResponseEntity<List<LookupStatusResponse>> getByParentCode(@PathVariable String parentCode) {
        return ResponseEntity.ok(service.getByParentCode(parentCode));
    }
}
