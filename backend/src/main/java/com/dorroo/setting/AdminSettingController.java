package com.dorroo.setting;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** App-Einstellungen, die das Admin-Dashboard ändern kann. Zugriff nur mit Admin-Token (siehe SecurityConfiguration). */
@RestController
@RequestMapping("/api/v1/admin/settings")
@RequiredArgsConstructor
public class AdminSettingController {
    private final AppSettingService settingService;

    @GetMapping
    public List<AppSettingService.SettingView> settings() {
        return settingService.list();
    }

    @PutMapping
    public List<AppSettingService.SettingView> updateSettings(@RequestBody Map<String, String> changes) {
        return settingService.update(changes);
    }
}
