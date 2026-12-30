package com.airesponse.repository;

import com.airesponse.entity.Campaign;
import com.airesponse.enums.CampaignStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface CampaignRepository extends JpaRepository<Campaign, Long> {
    List<Campaign> findByStatusAndScheduledAtLessThanEqual(CampaignStatus status, Instant scheduledAt);
}
