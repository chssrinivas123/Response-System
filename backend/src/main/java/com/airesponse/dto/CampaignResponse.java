package com.airesponse.dto;

import com.airesponse.enums.CampaignStatus;
import com.airesponse.enums.CommunicationChannel;

import java.time.Instant;

public record CampaignResponse(Long id, String name, String description, CampaignStatus status,
                               CommunicationChannel channel, Instant scheduledAt,
                               String aiPromptTemplate, Instant createdAt, Instant updatedAt) {}
