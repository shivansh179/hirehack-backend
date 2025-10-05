package com.hirehack.hirehack.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.OffsetDateTime;
import java.util.Map;

@Data
@Entity
@Table(name = "performance_reports")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class PerformanceReport {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "interview_id", nullable = false)
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    private Interview interview;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "report_data", columnDefinition = "jsonb", nullable = false)
    private Map<String, Object> reportData;

    @Column(name = "generated_at", updatable = false)
    private OffsetDateTime generatedAt = OffsetDateTime.now();
}


