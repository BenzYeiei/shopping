package com.kritsanas.shopping.shared.config;

import com.kritsanas.shopping.lookup.jpa.LookupStatusMasterRepository;
import com.kritsanas.shopping.model.lookup.LookupStatusMaster;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private final LookupStatusMasterRepository repo;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedOrderStatuses();
        seedPoStatuses();
    }

    private void seedOrderStatuses() {
        if (repo.findByCodeAndParent_Code("DRAFT", "ORDER_STATUS").isPresent()) return;

        LookupStatusMaster parent = repo.findByCode("ORDER_STATUS")
                .orElseGet(() -> repo.save(group("ORDER_STATUS", "สถานะออเดอร์")));

        repo.save(status("DRAFT",     "รอยืนยัน",   1, parent));
        repo.save(status("CONFIRMED", "ยืนยันแล้ว",  2, parent));
        repo.save(status("CANCELLED", "ยกเลิก",      3, parent));
    }

    private void seedPoStatuses() {
        if (repo.findByCodeAndParent_Code("PENDING", "PO_STATUS").isPresent()) return;

        LookupStatusMaster parent = repo.save(group("PO_STATUS", "สถานะใบสั่งซื้อ"));

        repo.save(status("PENDING",   "รอรับสินค้า", 1, parent));
        repo.save(status("PARTIAL",   "รับบางส่วน",  2, parent));
        repo.save(status("RECEIVED",  "รับครบแล้ว",  3, parent));
        repo.save(status("CANCELLED", "ยกเลิก",      4, parent));
    }

    private LookupStatusMaster group(String code, String name) {
        return LookupStatusMaster.builder()
                .code(code)
                .name(name)
                .activeFlag(true)
                .deleteFlag(false)
                .build();
    }

    private LookupStatusMaster status(String code, String name, int sortOrder, LookupStatusMaster parent) {
        return LookupStatusMaster.builder()
                .code(code)
                .name(name)
                .sortOrder(sortOrder)
                .parent(parent)
                .activeFlag(true)
                .deleteFlag(false)
                .build();
    }
}
