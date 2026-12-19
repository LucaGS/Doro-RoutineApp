package com.dorroo.promo;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Gutscheincodes verwalten. Zugriff nur mit Admin-Token (siehe SecurityConfiguration). */
@RestController
@RequestMapping("/api/v1/admin/promo-codes")
@RequiredArgsConstructor
public class AdminPromoController {
    private final PromoService promoService;

    @GetMapping
    public List<PromoCode> promoCodes() {
        return promoService.list();
    }

    @PostMapping
    public PromoCode createPromo(@RequestBody PromoService.PromoRequest request) {
        return promoService.create(request);
    }

    @PutMapping("/{id}")
    public PromoCode updatePromo(@PathVariable Integer id, @RequestBody PromoService.PromoRequest request) {
        return promoService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePromo(@PathVariable Integer id) {
        promoService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/redemptions")
    public List<PromoService.RedemptionView> promoRedemptions(@PathVariable Integer id) {
        return promoService.redemptions(id);
    }
}
