package com.hirehack.hirehack.scheduler;

import com.hirehack.hirehack.entity.ChatMessage;
import com.hirehack.hirehack.entity.Interview;
import com.hirehack.hirehack.observer.EventPublisher;
import com.hirehack.hirehack.observer.InterviewCompletedEvent;
import com.hirehack.hirehack.repository.ChatMessageRepository;
import com.hirehack.hirehack.repository.InterviewRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

/**
 * Scheduled task to automatically end interviews that have reached their scheduled end time.
 * Runs every minute to check for interviews that need to be ended.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class InterviewScheduler {

    private final InterviewRepository interviewRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final EventPublisher eventPublisher;

    /**
     * Checks for interviews that have passed their scheduled end time and automatically ends them.
     * Runs every minute (60000 milliseconds).
     */
    @Scheduled(fixedRate = 60000) // Run every minute
    @Transactional
    public void endScheduledInterviews() {
        OffsetDateTime now = OffsetDateTime.now();
        
        // Find all interviews that are not completed and have passed their scheduled end time
        List<Interview> interviewsToEnd = interviewRepository.findByStatusNotAndScheduledEndAtBefore(
            "COMPLETED", 
            now
        );
        
        if (!interviewsToEnd.isEmpty()) {
            log.info("Found {} interviews to auto-end", interviewsToEnd.size());
            
            for (Interview interview : interviewsToEnd) {
                try {
                    // Mark interview as completed
                    interview.setStatus("COMPLETED");
                    interview.setEndedAt(now);
                    
                    long minutesElapsed = ChronoUnit.MINUTES.between(interview.getCreatedAt(), now);
                    
                    // Save final AI message
                    String finalMessage = "Thank you for your time. The interview has been automatically completed.";
                    ChatMessage chatMessage = new ChatMessage();
                    chatMessage.setInterview(interview);
                    chatMessage.setSenderType(ChatMessage.SenderType.AI);
                    chatMessage.setMessageText(finalMessage);
                    chatMessageRepository.save(chatMessage);
                    
                    // Save interview
                    interviewRepository.save(interview);
                    
                    // Publish interview completion event
                    eventPublisher.publishEvent(new InterviewCompletedEvent(interview, Map.of(
                        "completionReason", "AUTO_SCHEDULED_END",
                        "durationMinutes", minutesElapsed,
                        "timestamp", interview.getEndedAt(),
                        "scheduledEndAt", interview.getScheduledEndAt()
                    )));
                    
                    log.info("Auto-ended interview ID: {} for user ID: {}", 
                        interview.getId(), interview.getUser().getId());
                        
                } catch (Exception e) {
                    log.error("Error ending interview ID: {}", interview.getId(), e);
                }
            }
        }
    }
}
