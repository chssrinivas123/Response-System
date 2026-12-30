package com.airesponse.dto;

import com.airesponse.enums.CommunicationChannel;
import com.airesponse.enums.CommunicationStatus;

import java.time.Instant;

public record CommunicationResponse(Long id, Long customerId, Long campaignId, CommunicationChannel channel,
                                    CommunicationStatus status, String destination, String subject, String content,
                                    String providerMessageId, String errorMessage, int attemptCount,
                                    Instant scheduledAt, Instant sentAt, Instant deliveredAt) {}
