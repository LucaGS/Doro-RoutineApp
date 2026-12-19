package com.dorroo.admin.audit;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Protokoll der Admin-Aktionen. Zugriff nur mit Admin-Token (siehe SecurityConfiguration). */
@RestController
@RequestMapping("/api/v1/admin/audit")
@RequiredArgsConstructor
public class AdminAuditController {
    private final AdminAuditRepository auditRepository;

    @GetMapping
    public List<AdminAuditEntry> audit(@RequestParam(defaultValue = "0") int page) {
        return auditRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(Math.max(0, page), 100)).getContent();
    }
}
