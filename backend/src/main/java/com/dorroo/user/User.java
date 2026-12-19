package com.dorroo.user;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.List;

@Entity
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "_user")
public class User implements UserDetails {
    @Id
    @GeneratedValue
    private Integer id;
    private String firstname;
    private String lastname;
    @Column(unique = true)
    private String email;
    private  String password;
    @Enumerated(EnumType.STRING)
    private Role role;
    /**
     * Wird bei Logout erhöht. Tokens mit älterer Version sind ungültig.
     */
    private Integer tokenVersion;

    /** Zeitpunkt der Registrierung (bei älteren Konten leer). */
    private Instant createdAt;
    /** Letzte Anmeldung oder letzter Token-Refresh der App. */
    private Instant lastSeenAt;
    /** Abo-Stufe; leer = FREE. */
    @Enumerated(EnumType.STRING)
    private Plan plan;
    /** Premium gilt bis zu diesem Zeitpunkt; leer = unbegrenzt. */
    private Instant premiumUntil;
    /** Vom Admin gesperrt: keine Anmeldung, bestehende Tokens ungültig. */
    private Boolean disabled;

    public Plan currentPlan() {
        return plan == null ? Plan.FREE : plan;
    }

    /** Premium ist aktiv, wenn der Plan PREMIUM ist und nicht abgelaufen. */
    public boolean isPremiumActive() {
        return currentPlan() == Plan.PREMIUM && (premiumUntil == null || premiumUntil.isAfter(Instant.now()));
    }

    /** Verlängert Premium ab dem späteren von heute und dem bisherigen Ablauf; unbegrenzt bleibt unbegrenzt. */
    public void extendPremium(int days) {
        Instant now = Instant.now();
        if (currentPlan() == Plan.PREMIUM && premiumUntil == null) {
            return;
        }
        Instant base = isPremiumActive() && premiumUntil != null && premiumUntil.isAfter(now) ? premiumUntil : now;
        plan = Plan.PREMIUM;
        premiumUntil = base.plus(Duration.ofDays(days));
    }

    public boolean isDisabled() {
        return Boolean.TRUE.equals(disabled);
    }

    public int currentTokenVersion() {
        return tokenVersion == null ? 0 : tokenVersion;
    }
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return !isDisabled();
    }
}
