package com.dorroo.reward;

import com.dorroo.user.User;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Eine selbst gewählte Belohnung, die man sich mit Sternen aus erledigten
 * Schritten gönnen kann (z. B. "Folge meiner Serie", 20 Sterne).
 */
@Entity
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Reward {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    private String name;
    private String icon;
    private Integer cost;
}
