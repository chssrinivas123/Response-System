package com.airesponse.dto;

import com.airesponse.enums.CommunicationChannel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record CommunicationRequest(
    @NotNull Long customerId,
    Long campaignId,
    @NotNull CommunicationChannel channel,
    @NotBlank String content,
    String subject,
    Instant scheduledAt
) {}
