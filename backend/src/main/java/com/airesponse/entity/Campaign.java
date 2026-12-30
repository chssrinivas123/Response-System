package com.airesponse.entity;

import com.airesponse.enums.CampaignStatus;
import com.airesponse.enums.CommunicationChannel;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "campaigns")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Campaign {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private String name;
    @Column(columnDefinition = "TEXT")
    private String description;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CampaignStatus status;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CommunicationChannel channel;
    @Column(name = "scheduled_at")
    private Instant scheduledAt;
    @Column(name = "ai_prompt_template", columnDefinition = "TEXT")
    private String aiPromptTemplate;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
        if (status == null) status = CampaignStatus.DRAFT;
    }
    @PreUpdate
    void onUpdate() { updatedAt = Instant.now(); }
}
