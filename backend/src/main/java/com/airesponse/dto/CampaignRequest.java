package com.airesponse.dto;

import com.airesponse.enums.CampaignStatus;
import com.airesponse.enums.CommunicationChannel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record CampaignRequest(
    @NotBlank String name,
    String description,
    @NotNull CommunicationChannel channel,
    CampaignStatus status,
    Instant scheduledAt,
    String aiPromptTemplate
) {}
