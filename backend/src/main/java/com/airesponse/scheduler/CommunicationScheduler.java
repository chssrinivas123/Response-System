package com.airesponse.scheduler;

import com.airesponse.service.CommunicationService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
@RequiredArgsConstructor
public class CommunicationScheduler {
    private final CommunicationService communicationService;

    @Scheduled(fixedDelayString = "${app.scheduler.fixed-delay-ms:30000}")
    public void processDueCommunications() {
        communicationService.processScheduled(Instant.now());
        communicationService.processQueued();
    }
}
