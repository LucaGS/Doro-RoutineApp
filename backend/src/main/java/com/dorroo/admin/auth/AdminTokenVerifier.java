package com.dorroo.admin.auth;

import com.dorroo.security.JwtService;
import com.dorroo.user.Role;
import com.dorroo.user.UserRepository;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Prüft einen Admin-Token gegen den aktuellen Stand des Kontos: Rolle ADMIN, nicht
 * gesperrt, Token-Version aktuell. Eigene Komponente, damit der JWT-Filter nicht von
 * AdminAuthService (und damit vom AuthenticationManager) abhängt.
 */
@Component
@RequiredArgsConstructor
public class AdminTokenVerifier {
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public Optional<AdminAuthService.AdminPrincipal> verify(Claims claims) {
        Integer version = JwtService.tokenVersion(claims);
        return userRepository.findByEmail(JwtService.adminEmail(claims))
                .filter(u -> u.getRole() == Role.ADMIN && u.isEnabled())
                .filter(u -> version != null && version == u.currentTokenVersion())
                .map(u -> new AdminAuthService.AdminPrincipal(u.getId(), u.getEmail()));
    }
}
