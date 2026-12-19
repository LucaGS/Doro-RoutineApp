package com.dorroo.promo;

import com.dorroo.user.User;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "promo_redemption", uniqueConstraints = @UniqueConstraint(columnNames = {"promo_code_id", "user_id"}))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PromoRedemption {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @ManyToOne(optional = false)
    @JoinColumn(name = "promo_code_id")
    private PromoCode promoCode;
    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id")
    private User user;
    private Instant redeemedAt;
}
