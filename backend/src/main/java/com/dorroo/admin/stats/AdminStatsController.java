package com.dorroo.admin.stats;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Statistiken für das Admin-Dashboard. Zugriff nur mit Admin-Token (siehe SecurityConfiguration). */
@RestController
@RequestMapping("/api/v1/admin/stats")
@RequiredArgsConstructor
public class AdminStatsController {
    private final AdminStatsService statsService;

    @GetMapping("/overview")
    public AdminStatsService.Overview overview() {
        return statsService.overview();
    }

    @GetMapping("/timeseries")
    public List<AdminStatsService.DayPoint> timeseries(@RequestParam(defaultValue = "30") int days) {
        return statsService.timeseries(days);
    }

    @GetMapping("/retention")
    public List<AdminStatsService.Cohort> retention(@RequestParam(defaultValue = "8") int weeks) {
        return statsService.retention(weeks);
    }

    @GetMapping("/usage")
    public AdminStatsService.Usage usage() {
        return statsService.usage();
    }
}
