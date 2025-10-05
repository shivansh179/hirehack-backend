package com.hirehack.hirehack.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.Data;
import java.time.OffsetDateTime;

@Data
@Entity
@Table(name = "interviews")
@JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
public class Interview {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "user_id", nullable = false)
    @JsonIgnoreProperties({"password", "resumeText", "hibernateLazyInitializer", "handler"})
    private User user;

    private Integer interviewDurationMinutes;
    private String status;

    @Column(updatable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    private OffsetDateTime endedAt;
    private OffsetDateTime scheduledEndAt;
    private String role;
    private String skills;
    private String interviewType;
    private String interviewerPersona = "FRIENDLY";
    private String company;

    @Column(columnDefinition = "TEXT")
    private String feedback;
}