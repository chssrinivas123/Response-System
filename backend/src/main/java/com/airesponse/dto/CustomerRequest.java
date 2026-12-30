package com.airesponse.dto;

import com.airesponse.enums.CommunicationChannel;
import com.airesponse.enums.CustomerStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CustomerRequest(
    String externalId,
    @NotBlank(message = "First name is required") String firstName,
    String lastName,
    @Email(message = "Email must be valid") String email,
    @Pattern(regexp = "^\\+?[0-9]{7,15}$", message = "Phone must contain 7 to 15 digits") String phone,
    @Pattern(regexp = "^\\+?[0-9]{7,15}$", message = "WhatsApp number must contain 7 to 15 digits") String whatsappNumber,
    CustomerStatus status,
    CommunicationChannel preferredChannel,
    String tags,
    String notes,
    boolean consentGiven
) {}
