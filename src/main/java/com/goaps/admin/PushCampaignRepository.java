package com.goaps.admin;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PushCampaignRepository extends JpaRepository<PushCampaign, Integer> {
    List<PushCampaign> findTop100ByOrderByCreatedAtDesc();
}
