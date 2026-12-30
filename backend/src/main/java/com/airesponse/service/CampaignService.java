package com.airesponse.service;

import com.airesponse.dto.CampaignRequest;
import com.airesponse.dto.CampaignResponse;
import com.airesponse.entity.Campaign;
import com.airesponse.enums.CampaignStatus;
import com.airesponse.exception.ResourceNotFoundException;
import com.airesponse.repository.CampaignRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import com.airesponse.enums.CommunicationStatus;
import com.airesponse.repository.CommunicationRepository;

@Service
@RequiredArgsConstructor
public class CampaignService {
    private final CampaignRepository campaignRepository;
    private final CommunicationRepository communicationRepository;

    @Transactional
    public CampaignResponse create(CampaignRequest request) {
        Campaign campaign = Campaign.builder()
            .name(request.name().trim())
            .description(request.description())
            .channel(request.channel())
            .status(request.status() == null ? CampaignStatus.DRAFT : request.status())
            .scheduledAt(request.scheduledAt())
            .aiPromptTemplate(request.aiPromptTemplate())
            .build();
        if (campaign.getScheduledAt() != null && campaign.getStatus() == CampaignStatus.DRAFT) {
            campaign.setStatus(CampaignStatus.SCHEDULED);
        }
        return toResponse(campaignRepository.save(campaign));
    }

    @Transactional(readOnly = true)
    public CampaignResponse get(Long id) {
        return toResponse(campaignRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Campaign not found: " + id)));
    }

    @Transactional(readOnly = true)
    public Page<CampaignResponse> list(Pageable pageable) {
        return campaignRepository.findAll(pageable).map(this::toResponse);
    }

    @Transactional
    public CampaignResponse update(Long id, CampaignRequest request) {
        Campaign campaign = findEntity(id);
        if (campaign.getStatus() == CampaignStatus.CANCELLED
            || campaign.getStatus() == CampaignStatus.COMPLETED) {
            throw new com.airesponse.exception.BusinessException(
                "Completed or cancelled campaigns cannot be updated");
        }
        campaign.setName(request.name().trim());
        campaign.setDescription(request.description());
        campaign.setChannel(request.channel());
        campaign.setScheduledAt(request.scheduledAt());
        campaign.setAiPromptTemplate(request.aiPromptTemplate());
        if (request.status() != null) campaign.setStatus(request.status());
        return toResponse(campaignRepository.save(campaign));
    }

    @Transactional
    public CampaignResponse cancel(Long id) {
        Campaign campaign = findEntity(id);
        campaign.setStatus(CampaignStatus.CANCELLED);
        for (com.airesponse.entity.Communication communication :
            communicationRepository.findAll()) {
            if (communication.getCampaign() != null
                && communication.getCampaign().getId().equals(id)
                && communication.getStatus() != CommunicationStatus.COMPLETED
                && communication.getStatus() != CommunicationStatus.FAILED) {
                communication.setStatus(CommunicationStatus.CANCELLED);
                communicationRepository.save(communication);
            }
        }
        return toResponse(campaignRepository.save(campaign));
    }

    public Campaign findEntity(Long id) {
        return campaignRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Campaign not found: " + id));
    }

    private CampaignResponse toResponse(Campaign campaign) {
        return new CampaignResponse(campaign.getId(), campaign.getName(), campaign.getDescription(),
            campaign.getStatus(), campaign.getChannel(), campaign.getScheduledAt(),
            campaign.getAiPromptTemplate(), campaign.getCreatedAt(), campaign.getUpdatedAt());
    }
}
