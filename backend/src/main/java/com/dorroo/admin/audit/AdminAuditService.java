package com.dorroo.admin.audit;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class AdminAuditService {
    private final AdminAuditRepository repository;

    private static String actor() {
        var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        return auth != null && auth.getPrincipal() instanceof com.dorroo.admin.auth.AdminAuthService.AdminPrincipal p
                ? p.email() : null;
    }

    public void record(String action, Integer targetUserId, String details) {
        String text = details == null ? null : (details.length() > 1000 ? details.substring(0, 1000) : details);
        repository.save(AdminAuditEntry.builder()
                .actor(actor()).action(action).targetUserId(targetUserId).details(text).createdAt(Instant.now()).build());
    }
}
