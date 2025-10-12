package com.hirehack.hirehack.repository;

import com.hirehack.hirehack.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {
    
    @Query(value = "SELECT * FROM chat_messages WHERE interview_id = :interviewId ORDER BY created_at ASC", nativeQuery = true)
    List<ChatMessage> findByInterviewIdOrderByCreatedAtAsc(@Param("interviewId") Long interviewId);
    
    @Query(value = "SELECT * FROM chat_messages WHERE interview_id = :interviewId ORDER BY turn_number DESC LIMIT 1", nativeQuery = true)
    Optional<ChatMessage> findTopByInterviewIdOrderByTurnNumberDesc(@Param("interviewId") Long interviewId);
    
    @Query(value = "SELECT * FROM chat_messages WHERE interview_id = :interviewId AND sender_type = :senderType AND is_coding_challenge = true ORDER BY created_at DESC LIMIT 1", nativeQuery = true)
    Optional<ChatMessage> findTopByInterviewIdAndSenderTypeAndIsCodingChallengeTrueOrderByCreatedAtDesc(
            @Param("interviewId") Long interviewId, 
            @Param("senderType") String senderType);
}