package com.dorroo.admin.audit;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminAuditRepository extends JpaRepository<AdminAuditEntry, Integer> {
    Page<AdminAuditEntry> findAllByOrderByCreatedAtDesc(Pageable pageable);
}
