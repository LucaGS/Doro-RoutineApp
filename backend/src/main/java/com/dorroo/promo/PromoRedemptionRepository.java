package com.dorroo.promo;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PromoRedemptionRepository extends JpaRepository<PromoRedemption, Integer> {
    boolean existsByPromoCode_IdAndUser_Id(Integer promoCodeId, Integer userId);

    List<PromoRedemption> findTop50ByPromoCode_IdOrderByRedeemedAtDesc(Integer promoCodeId);

    void deleteAllByPromoCode_Id(Integer promoCodeId);
}
