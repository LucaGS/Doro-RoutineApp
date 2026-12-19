package com.dorroo.admin.user;

import com.dorroo.push.PushService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;

/** Benutzerverwaltung im Admin-Dashboard. Zugriff nur mit Admin-Token (siehe SecurityConfiguration). */
@RestController
@RequestMapping("/api/v1/admin/users")
@RequiredArgsConstructor
public class AdminUserController {
    private final AdminUserService userService;

    @GetMapping
    public AdminUserService.PageResult<AdminUserService.UserSummary> users(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String plan,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "25") int size,
            @RequestParam(defaultValue = "createdAt") String sort,
            @RequestParam(defaultValue = "desc") String dir) {
        return userService.search(q, plan, status, page, size, sort, dir);
    }

    @GetMapping(value = "/export", produces = "text/csv")
    public ResponseEntity<String> exportUsers(@RequestParam(required = false) String q,
                                              @RequestParam(required = false) String plan,
                                              @RequestParam(required = false) String status) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"dorroo-benutzer.csv\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(UserCsvExport.toCsv(userService.all(q, plan, status)));
    }

    @GetMapping("/{id}")
    public AdminUserService.UserDetail user(@PathVariable Integer id) {
        return userService.detail(id);
    }

    @PutMapping("/{id}/plan")
    public AdminUserService.UserDetail setPlan(@PathVariable Integer id, @RequestBody AdminUserService.PlanRequest request) {
        return userService.setPlan(id, request);
    }

    public record RoleRequest(com.dorroo.user.Role role) {
    }

    @PutMapping("/{id}/role")
    public AdminUserService.UserDetail setRole(@PathVariable Integer id, @RequestBody RoleRequest request) {
        return userService.setRole(id, request.role());
    }

    @PostMapping("/{id}/block")
    public AdminUserService.UserDetail block(@PathVariable Integer id) {
        return userService.setBlocked(id, true);
    }

    @PostMapping("/{id}/unblock")
    public AdminUserService.UserDetail unblock(@PathVariable Integer id) {
        return userService.setBlocked(id, false);
    }

    @PostMapping("/{id}/logout")
    public AdminUserService.UserDetail logout(@PathVariable Integer id) {
        return userService.logoutEverywhere(id);
    }

    public record PushRequest(@NotBlank @Size(max = 100) String title, @NotBlank @Size(max = 500) String body) {
    }

    @PostMapping("/{id}/push")
    public PushService.Result push(@PathVariable Integer id, @Valid @RequestBody PushRequest request) {
        return userService.push(id, request.title(), request.body());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Integer id) {
        userService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
