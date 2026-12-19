package com.dorroo.admin.audit;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class AdminAuditService {
    private final AdminAuditRepository repository;

    public void record(String action, Integer targetUserId, String details) {
        String text = details == null ? null : (details.length() > 1000 ? details.substring(0, 1000) : details);
        repository.save(AdminAuditEntry.builder()
                .action(action).targetUserId(targetUserId).details(text).createdAt(Instant.now()).build());
    }
}
