package com.goaps.admin;

import com.goaps.push.PushService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/** Alle Endpunkte des Admin-Dashboards. Zugriff nur mit Admin-Token (siehe SecurityConfiguration). */
@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminController {
    private final AdminStatsService statsService;
    private final AdminUserService userService;
    private final CampaignService campaignService;
    private final PromoService promoService;
    private final AppSettingService settingService;
    private final AdminAuditRepository auditRepository;

    // ---- Statistiken ----

    @GetMapping("/stats/overview")
    public AdminStatsService.Overview overview() {
        return statsService.overview();
    }

    @GetMapping("/stats/timeseries")
    public List<AdminStatsService.DayPoint> timeseries(@RequestParam(defaultValue = "30") int days) {
        return statsService.timeseries(days);
    }

    @GetMapping("/stats/retention")
    public List<AdminStatsService.Cohort> retention(@RequestParam(defaultValue = "8") int weeks) {
        return statsService.retention(weeks);
    }

    @GetMapping("/stats/usage")
    public AdminStatsService.Usage usage() {
        return statsService.usage();
    }

    // ---- Benutzer ----

    @GetMapping("/users")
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

    @GetMapping(value = "/users/export", produces = "text/csv")
    public ResponseEntity<String> exportUsers(@RequestParam(required = false) String q,
                                              @RequestParam(required = false) String plan,
                                              @RequestParam(required = false) String status) {
        StringBuilder csv = new StringBuilder("\uFEFFid;vorname;nachname;email;registriert;zuletzt_aktiv;plan;premium_bis;gesperrt;routinen;durchlaeufe;letzter_durchlauf;geraete\n");
        for (var u : userService.all(q, plan, status)) {
            csv.append(String.join(";", String.valueOf(u.id()), csvCell(u.firstname()), csvCell(u.lastname()),
                    csvCell(u.email()), str(u.createdAt()), str(u.lastSeenAt()), u.premiumActive() ? "PREMIUM" : "FREE",
                    str(u.premiumUntil()), u.blocked() ? "ja" : "nein", String.valueOf(u.routines()),
                    String.valueOf(u.runs()), str(u.lastRunAt()), String.valueOf(u.devices()))).append('\n');
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"dorroo-benutzer.csv\"")
                .contentType(new MediaType("text", "csv", java.nio.charset.StandardCharsets.UTF_8))
                .body(csv.toString());
    }

    private static String str(Instant t) {
        return t == null ? "" : t.toString();
    }

    /** Schützt vor Formel-Injection in Excel und maskiert Anführungszeichen. */
    static String csvCell(String value) {
        if (value == null) {
            return "";
        }
        String v = value;
        if (!v.isEmpty() && "=+-@\t\r".indexOf(v.charAt(0)) >= 0) {
            v = "'" + v;
        }
        return "\"" + v.replace("\"", "\"\"") + "\"";
    }

    @GetMapping("/users/{id}")
    public AdminUserService.UserDetail user(@PathVariable Integer id) {
        return userService.detail(id);
    }

    @PutMapping("/users/{id}/plan")
    public AdminUserService.UserDetail setPlan(@PathVariable Integer id, @RequestBody AdminUserService.PlanRequest request) {
        return userService.setPlan(id, request);
    }

    @PostMapping("/users/{id}/block")
    public AdminUserService.UserDetail block(@PathVariable Integer id) {
        return userService.setBlocked(id, true);
    }

    @PostMapping("/users/{id}/unblock")
    public AdminUserService.UserDetail unblock(@PathVariable Integer id) {
        return userService.setBlocked(id, false);
    }

    @PostMapping("/users/{id}/logout")
    public AdminUserService.UserDetail logout(@PathVariable Integer id) {
        return userService.logoutEverywhere(id);
    }

    public record PushRequest(@NotBlank @Size(max = 100) String title, @NotBlank @Size(max = 500) String body) {
    }

    @PostMapping("/users/{id}/push")
    public PushService.Result push(@PathVariable Integer id, @Valid @RequestBody PushRequest request) {
        return userService.push(id, request.title(), request.body());
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<Void> deleteUser(@PathVariable Integer id) {
        userService.delete(id);
        return ResponseEntity.noContent().build();
    }

    // ---- Push-Kampagnen ----

    @GetMapping("/campaigns/segments")
    public List<CampaignService.SegmentView> segments() {
        return campaignService.segments();
    }

    @GetMapping("/campaigns")
    public List<PushCampaign> campaigns() {
        return campaignService.list();
    }

    @PostMapping("/campaigns")
    public CampaignService.CampaignResult sendCampaign(@RequestBody CampaignService.CampaignRequest request) {
        return campaignService.send(request);
    }

    // ---- Gutscheincodes ----

    @GetMapping("/promo-codes")
    public List<PromoCode> promoCodes() {
        return promoService.list();
    }

    @PostMapping("/promo-codes")
    public PromoCode createPromo(@RequestBody PromoService.PromoRequest request) {
        return promoService.create(request);
    }

    @PutMapping("/promo-codes/{id}")
    public PromoCode updatePromo(@PathVariable Integer id, @RequestBody PromoService.PromoRequest request) {
        return promoService.update(id, request);
    }

    @DeleteMapping("/promo-codes/{id}")
    public ResponseEntity<Void> deletePromo(@PathVariable Integer id) {
        promoService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/promo-codes/{id}/redemptions")
    public List<PromoService.RedemptionView> promoRedemptions(@PathVariable Integer id) {
        return promoService.redemptions(id);
    }

    // ---- Einstellungen ----

    @GetMapping("/settings")
    public List<AppSettingService.SettingView> settings() {
        return settingService.list();
    }

    @PutMapping("/settings")
    public List<AppSettingService.SettingView> updateSettings(@RequestBody Map<String, String> changes) {
        return settingService.update(changes);
    }

    // ---- Protokoll ----

    @GetMapping("/audit")
    public List<AdminAuditEntry> audit(@RequestParam(defaultValue = "0") int page) {
        return auditRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(Math.max(0, page), 100)).getContent();
    }
}
