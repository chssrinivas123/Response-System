package com.airesponse.entity;

import com.airesponse.enums.CommunicationChannel;
import com.airesponse.enums.CommunicationStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "communications")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Communication {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id")
    private Customer customer;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "campaign_id")
    private Campaign campaign;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CommunicationChannel channel;
    @Column(nullable = false)
    private String direction;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CommunicationStatus status;
    @Column(nullable = false)
    private String destination;
    private String subject;
    @Column(columnDefinition = "TEXT")
    private String content;
    @Column(name = "provider_message_id")
    private String providerMessageId;
    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;
    @Column(name = "attempt_count", nullable = false)
    private int attemptCount;
    @Column(name = "scheduled_at")
    private Instant scheduledAt;
    @Column(name = "sent_at")
    private Instant sentAt;
    @Column(name = "delivered_at")
    private Instant deliveredAt;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
        if (status == null) status = CommunicationStatus.SCHEDULED;
        if (direction == null) direction = "OUTBOUND";
    }
    @PreUpdate
    void onUpdate() { updatedAt = Instant.now(); }
}
