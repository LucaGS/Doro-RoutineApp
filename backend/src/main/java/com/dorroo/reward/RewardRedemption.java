package com.dorroo.reward;

import com.dorroo.user.User;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/** Eine eingelöste Belohnung. Name und Kosten werden als Kopie gespeichert. */
@Entity
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RewardRedemption {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    private String rewardName;
    private String rewardIcon;
    private Integer cost;
    private Instant redeemedAt;
}
