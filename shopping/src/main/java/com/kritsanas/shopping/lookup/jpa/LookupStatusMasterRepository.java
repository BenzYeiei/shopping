package com.kritsanas.shopping.lookup.jpa;

import com.kritsanas.shopping.model.lookup.LookupStatusMaster;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LookupStatusMasterRepository extends JpaRepository<LookupStatusMaster, Long> {
    Optional<LookupStatusMaster> findByCode(String code);
    Optional<LookupStatusMaster> findByCodeAndParent_Code(String code, String parentCode);
    List<LookupStatusMaster> findByParent_CodeAndActiveFlag(String parentCode, Boolean activeFlag);
}
