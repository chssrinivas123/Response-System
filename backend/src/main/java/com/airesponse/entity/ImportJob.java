package com.airesponse.entity;

import com.airesponse.enums.ImportStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "import_jobs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ImportJob {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "file_name", nullable = false)
    private String fileName;
    @Column(name = "file_type", nullable = false)
    private String fileType;
    @Enumerated(EnumType.STRING)
    private ImportStatus status;
    @Column(name = "total_records")
    private int totalRecords;
    @Column(name = "imported_records")
    private int importedRecords;
    @Column(name = "failed_records")
    private int failedRecords;
    @Column(name = "error_summary", columnDefinition = "TEXT")
    private String errorSummary;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
        if (status == null) status = ImportStatus.PROCESSING;
    }
    @PreUpdate
    void onUpdate() { updatedAt = Instant.now(); }
}
