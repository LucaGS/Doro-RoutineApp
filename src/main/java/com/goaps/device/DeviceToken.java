package com.goaps.device;

import com.goaps.user.User;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "device_token",
        uniqueConstraints = @UniqueConstraint(name = "uk_device_token_token", columnNames = "token"),
        indexes = {
                @Index(name = "idx_device_token_user", columnList = "user_id"),
                @Index(name = "idx_device_token_enabled", columnList = "enabled")
        }
)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeviceToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(nullable = false, length = 255)
    private String token;

    @Column(length = 50)
    private String platform;

    private LocalDateTime lastSeen;

    @Builder.Default
    private boolean enabled = true;
}
