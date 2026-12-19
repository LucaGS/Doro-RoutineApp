package com.dorroo.account;

import com.dorroo.promo.PromoService;
import com.dorroo.setting.AppSettingService;
import com.dorroo.user.CurrentUser;
import com.dorroo.user.User;
import com.dorroo.user.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;

/**
 * Endpunkte für die App, damit sie später Plan, Limits und Gutscheine nutzen kann.
 * Die App braucht sie heute noch nicht.
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class AccountController {
    private final AppSettingService settingService;
    private final PromoService promoService;
    private final UserRepository userRepository;

    public record PlanView(String plan, boolean premium, Instant premiumUntil) {
        static PlanView of(User user) {
            return new PlanView(user.isPremiumActive() ? "PREMIUM" : "FREE", user.isPremiumActive(), user.getPremiumUntil());
        }
    }

    public record AppConfig(PlanView plan, Map<String, String> settings) {
    }

    @GetMapping("/app-config")
    public AppConfig appConfig() {
        User user = userRepository.findById(CurrentUser.get().getId()).orElseThrow();
        return new AppConfig(PlanView.of(user), settingService.values());
    }

    public record RedeemRequest(@NotBlank @Size(max = 40) String code) {
    }

    @PostMapping("/promo/redeem")
    public PlanView redeem(@Valid @RequestBody RedeemRequest request) {
        return PlanView.of(promoService.redeem(CurrentUser.get(), request.code()));
    }
}
