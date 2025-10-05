package com.hirehack.hirehack.entity;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.JdbcTypeCode;
import java.time.OffsetDateTime;
import java.util.Map;

@Data
@Entity
@Table(name = "chat_messages")
public class ChatMessage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "interview_id", nullable = false)
    private Interview interview;

    @Enumerated(EnumType.STRING)
    private SenderType senderType;

    @Column(columnDefinition = "TEXT")
    private String messageText;

    @Column(name = "is_coding_challenge")
    private Boolean isCodingChallenge = false;

    @Column(name = "turn_number")
    private Integer turnNumber;

    @JdbcTypeCode(org.hibernate.type.SqlTypes.JSON)
    @Column(name = "coding_problem_data", columnDefinition = "jsonb")
    private Map<String, Object> codingProblemData;

    private OffsetDateTime createdAt = OffsetDateTime.now();

    public enum SenderType {
        USER, AI
    }
}