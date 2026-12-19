package com.goaps.admin;

import com.goaps.config.InvalidRequestException;
import com.goaps.user.Plan;
import com.goaps.user.User;
import com.goaps.user.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class PromoService {
    private static final Pattern CODE = Pattern.compile("^[A-Z0-9_-]{4,40}$");
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final PromoCodeRepository codeRepository;
    private final PromoRedemptionRepository redemptionRepository;
    private final UserRepository userRepository;
    private final AdminAuditService auditService;

    public record PromoRequest(String code, Integer premiumDays, Integer maxRedemptions, Instant validUntil,
                               Boolean active, String note) {
    }

    public record RedemptionView(Integer userId, String email, Instant redeemedAt) {
    }

    public List<PromoCode> list() {
        return codeRepository.findAllByOrderByCreatedAtDesc();
    }

    public List<RedemptionView> redemptions(Integer id) {
        return redemptionRepository.findTop50ByPromoCode_IdOrderByRedeemedAtDesc(id).stream()
                .map(r -> new RedemptionView(r.getUser().getId(), r.getUser().getEmail(), r.getRedeemedAt()))
                .toList();
    }

    @Transactional
    public PromoCode create(PromoRequest request) {
        String code = request.code() == null || request.code().isBlank()
                ? randomCode() : request.code().trim().toUpperCase(Locale.ROOT);
        if (!CODE.matcher(code).matches()) {
            throw new InvalidRequestException("Code: 4-40 Zeichen, nur A-Z, 0-9, - und _");
        }
        if (codeRepository.findByCodeIgnoreCase(code).isPresent()) {
            throw new InvalidRequestException("Diesen Code gibt es schon");
        }
        PromoCode promo = PromoCode.builder()
                .code(code)
                .redemptions(0)
                .createdAt(Instant.now())
                .active(true)
                .build();
        apply(promo, request);
        PromoCode saved = codeRepository.save(promo);
        auditService.record("promo.create", null, code + " (" + saved.getPremiumDays() + " Tage)");
        return saved;
    }

    @Transactional
    public PromoCode update(Integer id, PromoRequest request) {
        PromoCode promo = codeRepository.findById(id).orElseThrow(EntityNotFoundException::new);
        apply(promo, request);
        auditService.record("promo.update", null, promo.getCode());
        return codeRepository.save(promo);
    }

    @Transactional
    public void delete(Integer id) {
        PromoCode promo = codeRepository.findById(id).orElseThrow(EntityNotFoundException::new);
        redemptionRepository.deleteAllByPromoCode_Id(id);
        codeRepository.delete(promo);
        auditService.record("promo.delete", null, promo.getCode());
    }

    private void apply(PromoCode promo, PromoRequest request) {
        int days = request.premiumDays() == null ? 30 : request.premiumDays();
        if (days < 1 || days > 3650) {
            throw new InvalidRequestException("Premium-Tage: 1 bis 3650");
        }
        if (request.maxRedemptions() != null && request.maxRedemptions() < 1) {
            throw new InvalidRequestException("Max. Einlösungen muss mindestens 1 sein");
        }
        promo.setPremiumDays(days);
        promo.setMaxRedemptions(request.maxRedemptions());
        promo.setValidUntil(request.validUntil());
        if (request.active() != null) {
            promo.setActive(request.active());
        }
        promo.setNote(request.note() == null ? null : request.note().trim());
    }

    /** Löst einen Code für einen App-Benutzer ein und verlängert dessen Premium. */
    @Transactional
    public User redeem(User current, String rawCode) {
        String code = rawCode == null ? "" : rawCode.trim();
        PromoCode promo = codeRepository.findByCodeIgnoreCase(code)
                .orElseThrow(() -> new InvalidRequestException("Code ungültig"));
        Instant now = Instant.now();
        if (!Boolean.TRUE.equals(promo.getActive())
                || (promo.getValidUntil() != null && promo.getValidUntil().isBefore(now))
                || (promo.getMaxRedemptions() != null && promo.getRedemptions() >= promo.getMaxRedemptions())) {
            throw new InvalidRequestException("Code ist nicht mehr gültig");
        }
        User user = userRepository.findById(current.getId()).orElseThrow();
        if (redemptionRepository.existsByPromoCode_IdAndUser_Id(promo.getId(), user.getId())) {
            throw new InvalidRequestException("Code wurde schon eingelöst");
        }
        extendPremium(user, promo.getPremiumDays());
        userRepository.save(user);
        promo.setRedemptions(promo.getRedemptions() + 1);
        codeRepository.save(promo);
        redemptionRepository.save(PromoRedemption.builder().promoCode(promo).user(user).redeemedAt(now).build());
        return user;
    }

    /** Verlängert Premium ab dem späteren von heute und dem bisherigen Ablauf. */
    static void extendPremium(User user, int days) {
        Instant now = Instant.now();
        if (user.currentPlan() == Plan.PREMIUM && user.getPremiumUntil() == null) {
            return; // schon unbegrenzt
        }
        Instant base = user.isPremiumActive() && user.getPremiumUntil() != null && user.getPremiumUntil().isAfter(now)
                ? user.getPremiumUntil() : now;
        user.setPlan(Plan.PREMIUM);
        user.setPremiumUntil(base.plus(Duration.ofDays(days)));
    }

    private static String randomCode() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            if (i == 5) {
                sb.append('-');
            }
            sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}
