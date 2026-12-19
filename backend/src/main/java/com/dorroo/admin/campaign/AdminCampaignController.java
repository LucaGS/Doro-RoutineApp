package com.dorroo.admin.campaign;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Push-Kampagnen an Benutzergruppen. Zugriff nur mit Admin-Token (siehe SecurityConfiguration). */
@RestController
@RequestMapping("/api/v1/admin/campaigns")
@RequiredArgsConstructor
public class AdminCampaignController {
    private final CampaignService campaignService;

    @GetMapping("/segments")
    public List<CampaignService.SegmentView> segments() {
        return campaignService.segments();
    }

    @GetMapping
    public List<PushCampaign> campaigns() {
        return campaignService.list();
    }

    @PostMapping
    public CampaignService.CampaignResult sendCampaign(@RequestBody CampaignService.CampaignRequest request) {
        return campaignService.send(request);
    }
}
