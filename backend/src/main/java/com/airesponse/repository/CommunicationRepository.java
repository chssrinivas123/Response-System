package com.airesponse.repository;

import com.airesponse.entity.Communication;
import com.airesponse.enums.CommunicationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface CommunicationRepository extends JpaRepository<Communication, Long> {
    List<Communication> findByStatusAndScheduledAtLessThanEqual(CommunicationStatus status, Instant scheduledAt);
    long countByStatus(CommunicationStatus status);
    Optional<Communication> findFirstByStatusOrderByIdAsc(CommunicationStatus status);
    boolean existsByCustomerIdAndCampaignIdAndStatusIn(Long customerId, Long campaignId, List<CommunicationStatus> statuses);
}
