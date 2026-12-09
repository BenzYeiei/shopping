package com.kritsanas.shopping.api;

import com.kritsanas.shopping.dto.response.LookupStatusResponse;
import com.kritsanas.shopping.service.LookupStatusMasterService;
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
