package com.hirehack.hirehack.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.Data;
import java.time.OffsetDateTime;

@Data
@Entity
@Table(name = "interview_focus_areas")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class InterviewFocusArea {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "interview_id", nullable = false)
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    private Interview interview;

    @Column(name = "area_name", nullable = false)
    private String areaName;

    @Column(name = "weight_percentage", nullable = false)
    private Integer weightPercentage = 0;

    @Column(name = "created_at", updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();
}


