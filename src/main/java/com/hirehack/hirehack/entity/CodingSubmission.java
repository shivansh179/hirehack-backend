package com.hirehack.hirehack.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

@Data
@Entity
@Table(name = "coding_submissions")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class CodingSubmission {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id", nullable = false)
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    private ChatMessage question;

    @Column(name = "user_code", columnDefinition = "TEXT", nullable = false)
    private String userCode;

    @Column(name = "language", nullable = false)
    private String language;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "judge0_results", columnDefinition = "jsonb")
    private Map<String, Object> judge0Results;

    @Column(name = "status", nullable = false)
    private String status = "PENDING";

    @Column(name = "submitted_at", updatable = false)
    private OffsetDateTime submittedAt = OffsetDateTime.now();

    public enum SubmissionStatus {
        PENDING,
        PROCESSING,
        COMPLETED,
        FAILED,
        TIMEOUT
    }
}


