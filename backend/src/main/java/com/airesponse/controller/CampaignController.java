package com.airesponse.controller;

import com.airesponse.dto.CampaignRequest;
import com.airesponse.dto.CampaignResponse;
import com.airesponse.service.CampaignService;
import com.airesponse.service.CommunicationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@RestController
@RequestMapping("/api/v1/campaigns")
@RequiredArgsConstructor
public class CampaignController {
    private final CampaignService campaignService;
    private final CommunicationService communicationService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CampaignResponse create(@Valid @RequestBody CampaignRequest request) {
        return campaignService.create(request);
    }

    @GetMapping("/{id}")
    public CampaignResponse get(@PathVariable Long id) {
        return campaignService.get(id);
    }

    @GetMapping
    public Page<CampaignResponse> list(Pageable pageable) {
        return campaignService.list(pageable);
    }

    @PutMapping("/{id}")
    public CampaignResponse update(@PathVariable Long id, @Valid @RequestBody CampaignRequest request) {
        return campaignService.update(id, request);
    }

    @PostMapping("/{id}/cancel")
    public CampaignResponse cancel(@PathVariable Long id) {
        return campaignService.cancel(id);
    }

    @PostMapping("/{id}/start")
    public java.util.Map<String, Object> start(@PathVariable Long id) {
        int scheduled = communicationService.startCampaign(id);
        return java.util.Map.of("campaignId", id, "scheduledCommunications", scheduled);
    }
}
