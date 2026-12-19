package com.dorroo.admin.audit;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/** Protokoll der Aktionen im Admin-Dashboard. */
@Entity
@Table(name = "admin_audit")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminAuditEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    /** E-Mail des Admins, der die Aktion ausgeführt hat. */
    private String actor;
    private String action;
    private Integer targetUserId;
    @Column(length = 1000)
    private String details;
    private Instant createdAt;
}
