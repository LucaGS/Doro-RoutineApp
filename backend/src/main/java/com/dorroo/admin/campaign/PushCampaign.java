package com.dorroo.admin.campaign;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/** Eine Push-Nachricht an eine Zielgruppe, z. B. Hinweis auf Premium oder Reaktivierung. */
@Entity
@Table(name = "push_campaign")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PushCampaign {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    private String title;
    @Column(length = 500)
    private String body;
    private String segment;
    private Integer users;
    private Integer devices;
    private Integer sent;
    private Integer failed;
    private Instant createdAt;
}
