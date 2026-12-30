package com.airesponse.service;

import com.airesponse.dto.CommunicationRequest;
import com.airesponse.dto.CommunicationResponse;
import com.airesponse.entity.AiAnalysis;
import com.airesponse.entity.Communication;
import com.airesponse.entity.Customer;
import com.airesponse.enums.CommunicationChannel;
import com.airesponse.enums.CommunicationStatus;
import com.airesponse.enums.CustomerStatus;
import com.airesponse.exception.BusinessException;
import com.airesponse.exception.ResourceNotFoundException;
import com.airesponse.integration.ChannelDelivery;
import com.airesponse.integration.ChannelProvider;
import com.airesponse.integration.model.AiModelClient;
import com.airesponse.repository.AiAnalysisRepository;
import com.airesponse.repository.CommunicationRepository;
import com.airesponse.repository.CustomerRepository;
import com.airesponse.repository.CampaignRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Value;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class CommunicationService {
    private final CommunicationRepository communicationRepository;
    private final CustomerRepository customerRepository;
    private final CampaignRepository campaignRepository;
    private final CampaignService campaignService;
    private final AiAnalysisRepository aiAnalysisRepository;
    private final AiModelClient aiModelClient;
    private final List<ChannelProvider> channelProviders;

    @Value("${app.queue.max-attempts:3}")
    private int maxAttempts;
    @Value("${app.queue.retry-delay-ms:60000}")
    private long retryDelayMs;

    @Transactional
    public CommunicationResponse schedule(CommunicationRequest request) {
        Customer customer = customerRepository.findById(request.customerId())
            .orElseThrow(() -> new ResourceNotFoundException("Customer not found: " + request.customerId()));
        if (!customer.isConsentGiven()) throw new BusinessException("Customer has not provided communication consent");

        String destination = destination(customer, request.channel());
        if (destination == null) throw new BusinessException("Customer has no destination for " + request.channel());

        Communication communication = Communication.builder()
            .customer(customer)
            .campaign(request.campaignId() == null ? null : campaignService.findEntity(request.campaignId()))
            .channel(request.channel())
            .direction("OUTBOUND")
            .status(request.scheduledAt() == null ? CommunicationStatus.QUEUED : CommunicationStatus.SCHEDULED)
            .destination(destination)
            .subject(request.subject())
            .content(request.content())
            .scheduledAt(request.scheduledAt())
            .build();
        return toResponse(communicationRepository.save(communication));
    }

    @Transactional
    public CommunicationResponse sendNow(Long id) {
        Communication communication = communicationRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Communication not found: " + id));
        if (!communication.getCustomer().isConsentGiven()) {
            throw new BusinessException("Customer has opted out of communication");
        }
        if (communication.getStatus() == CommunicationStatus.CANCELLED) {
            throw new BusinessException("Communication has been cancelled");
        }
        if (communicationRepository.findFirstByStatusOrderByIdAsc(CommunicationStatus.ACTIVE).isPresent()) {
            throw new BusinessException("Another communication is currently active");
        }
        communication.setStatus(CommunicationStatus.QUEUED);
        communication.setAttemptCount(communication.getAttemptCount() + 1);
        return toResponse(deliver(communication));
    }

    @Transactional
    public void processScheduled(Instant dueBefore) {
        for (Communication communication : communicationRepository.findByStatusAndScheduledAtLessThanEqual(
            CommunicationStatus.SCHEDULED, dueBefore)) {
            communication.setStatus(CommunicationStatus.QUEUED);
            communicationRepository.save(communication);
        }
    }

    @Transactional
    public void processQueued() {
        if (communicationRepository.findFirstByStatusOrderByIdAsc(CommunicationStatus.ACTIVE).isPresent()) {
            return;
        }
        Communication communication = communicationRepository
            .findFirstByStatusOrderByIdAsc(CommunicationStatus.QUEUED).orElse(null);
        if (communication == null) return;
        if (!communication.getCustomer().isConsentGiven()) {
            communication.setStatus(CommunicationStatus.CANCELLED);
            communication.setErrorMessage("Customer opted out");
            communicationRepository.save(communication);
            return;
        }
        communication.setStatus(CommunicationStatus.ACTIVE);
        communication.setAttemptCount(communication.getAttemptCount() + 1);
        communicationRepository.save(communication);
        deliver(communication);
    }

    @Transactional
    public CommunicationResponse analyzeAndSave(Long id, String prompt) {
        Communication communication = communicationRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Communication not found: " + id));
        AiModelClient.AiResponse ai = aiModelClient.analyze(communication.getCustomer(), prompt);

        CommunicationChannel suggested = null;
        if (ai.suggestedChannel() != null) {
            try {
                suggested = CommunicationChannel.valueOf(ai.suggestedChannel().toUpperCase());
            } catch (IllegalArgumentException ignored) {
                suggested = null;
            }
        }
        AiAnalysis analysis = AiAnalysis.builder()
            .customer(communication.getCustomer())
            .communication(communication)
            .modelName(ai.modelName())
            .requestPayload(prompt)
            .responsePayload(ai.rawResponse())
            .requirementSummary(ai.requirementSummary())
            .suggestedChannel(suggested)
            .confidenceScore(BigDecimal.valueOf(ai.confidenceScore()))
            .build();
        aiAnalysisRepository.save(analysis);
        return toResponse(communication);
    }

    @Transactional
    public CommunicationResponse generateAndSave(Long id, String prompt) {
        Communication communication = communicationRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Communication not found: " + id));
        String content = aiModelClient.generate(communication.getCustomer(), prompt);
        communication.setContent(content);
        return toResponse(communicationRepository.save(communication));
    }

    @Transactional
    public CommunicationResponse cancel(Long id) {
        Communication communication = communicationRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Communication not found: " + id));
        if (communication.getStatus() == CommunicationStatus.COMPLETED
            || communication.getStatus() == CommunicationStatus.FAILED) {
            throw new BusinessException("Completed or failed communications cannot be cancelled");
        }
        communication.setStatus(CommunicationStatus.CANCELLED);
        communication.setErrorMessage("Cancelled by user");
        return toResponse(communicationRepository.save(communication));
    }

    @Transactional(readOnly = true)
    public Map<String, Long> analytics() {
        Map<String, Long> values = new java.util.LinkedHashMap<>();
        for (CommunicationStatus status : CommunicationStatus.values()) {
            values.put(status.name().toLowerCase(java.util.Locale.ROOT), communicationRepository.countByStatus(status));
        }
        return values;
    }

    @Transactional
    public int startCampaign(Long campaignId) {
        com.airesponse.entity.Campaign campaign = campaignRepository.findById(campaignId)
            .orElseThrow(() -> new ResourceNotFoundException("Campaign not found: " + campaignId));
        if (campaign.getStatus() == com.airesponse.enums.CampaignStatus.CANCELLED) {
            throw new BusinessException("Cancelled campaigns cannot be started");
        }
        if (campaign.getStatus() == com.airesponse.enums.CampaignStatus.RUNNING) {
            throw new BusinessException("Campaign is already running");
        }
        campaign.setStatus(com.airesponse.enums.CampaignStatus.RUNNING);

        int count = 0;
        for (Customer customer : customerRepository.findByConsentGivenTrueAndStatus(CustomerStatus.ACTIVE)) {
            String destination = destination(customer, campaign.getChannel());
            if (destination == null) continue;
            if (communicationRepository.existsByCustomerIdAndCampaignIdAndStatusIn(
                customer.getId(), campaignId, List.of(
                    CommunicationStatus.QUEUED, CommunicationStatus.ACTIVE,
                    CommunicationStatus.SCHEDULED))) {
                continue;
            }
            String content = campaign.getAiPromptTemplate();
            if (content == null || content.isBlank()) content = "Hello " + customer.getFirstName();
            Communication communication = Communication.builder()
                .customer(customer)
                .campaign(campaign)
                .channel(campaign.getChannel())
                .direction("OUTBOUND")
                .status(CommunicationStatus.QUEUED)
                .destination(destination)
                .content(content)
                .scheduledAt(Instant.now())
                .build();
            communicationRepository.save(communication);
            count++;
        }
        campaignRepository.save(campaign);
        return count;
    }

    private Communication deliver(Communication communication) {
        ChannelProvider provider = channelProviders.stream()
            .filter(item -> item.channel() == communication.getChannel())
            .findFirst()
            .orElseThrow(() -> new BusinessException("No provider configured for " + communication.getChannel()));
        ChannelDelivery delivery = provider.send(
            communication.getDestination(), communication.getSubject(), communication.getContent());
        if (delivery.success()) {
            communication.setStatus(CommunicationStatus.COMPLETED);
            communication.setProviderMessageId(delivery.providerMessageId());
            communication.setSentAt(Instant.now());
            communication.setErrorMessage(null);
        } else {
            communication.setErrorMessage(delivery.errorMessage());
            String error = delivery.errorMessage() == null ? "" : delivery.errorMessage().toLowerCase(Locale.ROOT);
            if (error.contains("no answer") || error.contains("no-answer")) {
                if (communication.getAttemptCount() < maxAttempts) {
                    communication.setStatus(CommunicationStatus.QUEUED);
                    communication.setScheduledAt(Instant.now().plusMillis(retryDelayMs));
                } else {
                    communication.setStatus(CommunicationStatus.NO_ANSWER);
                }
            } else if (communication.getAttemptCount() < maxAttempts) {
                communication.setStatus(CommunicationStatus.QUEUED);
                communication.setScheduledAt(Instant.now().plusMillis(retryDelayMs));
            } else {
                communication.setStatus(CommunicationStatus.FAILED);
            }
        }
        return communicationRepository.save(communication);
    }

    private String destination(Customer customer, CommunicationChannel channel) {
        return switch (channel) {
            case PHONE -> customer.getPhone();
            case SMS -> customer.getPhone();
            case WHATSAPP -> customer.getWhatsappNumber();
        };
    }

    private CommunicationResponse toResponse(Communication communication) {
        return new CommunicationResponse(communication.getId(),
            communication.getCustomer().getId(),
            communication.getCampaign() == null ? null : communication.getCampaign().getId(),
            communication.getChannel(), communication.getStatus(), communication.getDestination(),
            communication.getSubject(), communication.getContent(), communication.getProviderMessageId(),
            communication.getErrorMessage(), communication.getAttemptCount(), communication.getScheduledAt(),
            communication.getSentAt(), communication.getDeliveredAt());
    }
}
