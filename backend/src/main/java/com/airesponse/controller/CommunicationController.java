package com.airesponse.controller;

import com.airesponse.dto.CommunicationRequest;
import com.airesponse.dto.CommunicationResponse;
import com.airesponse.service.CommunicationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/communications")
@RequiredArgsConstructor
public class CommunicationController {
    private final CommunicationService communicationService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CommunicationResponse schedule(@Valid @RequestBody CommunicationRequest request) {
        return communicationService.schedule(request);
    }

    @PostMapping("/{id}/send")
    public CommunicationResponse sendNow(@PathVariable Long id) {
        return communicationService.sendNow(id);
    }

    @PostMapping("/{id}/analyze")
    public CommunicationResponse analyze(@PathVariable Long id, @RequestParam(required = false) String prompt) {
        return communicationService.analyzeAndSave(id, prompt == null ? "" : prompt);
    }

    @PostMapping("/{id}/generate")
    public CommunicationResponse generate(@PathVariable Long id, @RequestParam(required = false) String prompt) {
        return communicationService.generateAndSave(id, prompt == null ? "Generate a friendly customer response" : prompt);
    }

    @GetMapping("/analytics")
    public java.util.Map<String, Long> analytics() {
        return communicationService.analytics();
    }

    @PostMapping("/{id}/cancel")
    public CommunicationResponse cancel(@PathVariable Long id) {
        return communicationService.cancel(id);
    }
}
