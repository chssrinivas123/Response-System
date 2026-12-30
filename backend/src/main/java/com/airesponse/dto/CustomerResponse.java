package com.airesponse.dto;

import com.airesponse.enums.CommunicationChannel;
import com.airesponse.enums.CustomerStatus;

import java.time.Instant;

public record CustomerResponse(
    Long id,
    String externalId,
    String firstName,
    String lastName,
    String email,
    String phone,
    String whatsappNumber,
    CustomerStatus status,
    CommunicationChannel preferredChannel,
    String tags,
    String notes,
    boolean consentGiven,
    Instant consentAt,
    Instant createdAt,
    Instant updatedAt
) {}
