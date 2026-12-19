package com.dorroo.admin.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/auth")
@RequiredArgsConstructor
public class AdminAuthController {
    private final AdminAuthService adminAuthService;

    public record LoginRequest(@NotBlank @Size(max = 320) String email, @NotBlank @Size(max = 500) String password) {
    }

    @PostMapping("/login")
    public AdminAuthService.LoginResult login(@Valid @RequestBody LoginRequest request) {
        return adminAuthService.login(request.email(), request.password());
    }

    @GetMapping("/me")
    public AdminAuthService.AdminPrincipal me() {
        return current();
    }

    public static AdminAuthService.AdminPrincipal current() {
        return (AdminAuthService.AdminPrincipal) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }
}
