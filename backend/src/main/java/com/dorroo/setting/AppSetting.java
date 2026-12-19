package com.dorroo.setting;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/** Ein im Dashboard änderbarer Wert (Preise, Limits, Feature-Schalter, Hinweise). */
@Entity
@Table(name = "app_setting")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AppSetting {
    @Id
    @Column(name = "setting_key", length = 100)
    private String key;
    @Column(name = "setting_value", length = 2000)
    private String value;
    private Instant updatedAt;
}
