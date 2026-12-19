package com.dorroo.promo;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/** Gutscheincode, der Premium für eine Anzahl Tage freischaltet. */
@Entity
@Table(name = "promo_code")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PromoCode {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @Column(unique = true, nullable = false, length = 40)
    private String code;
    private Integer premiumDays;
    /** Maximale Einlösungen; leer = unbegrenzt. */
    private Integer maxRedemptions;
    private Integer redemptions;
    private Instant validUntil;
    private Boolean active;
    private String note;
    private Instant createdAt;
}
