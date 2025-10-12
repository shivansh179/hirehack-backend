package com.hirehack.hirehack.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hirehack.hirehack.dto.*;
import com.hirehack.hirehack.entity.*;
import com.hirehack.hirehack.factory.InterviewFactory;
import com.hirehack.hirehack.observer.EventPublisher;
import com.hirehack.hirehack.observer.InterviewCompletedEvent;
import com.hirehack.hirehack.repository.*;
import com.hirehack.hirehack.service.interfaces.InterviewServiceInterface;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class InterviewService implements InterviewServiceInterface {

    private final UserRepository userRepository;
    private final InterviewRepository interviewRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final InterviewFocusAreaRepository focusAreaRepository;
    private final CodingSubmissionRepository codingSubmissionRepository;
    private final PerformanceReportRepository performanceReportRepository;
    private final GeminiService geminiService;
    private final Judge0Service judge0Service;
    private final InterviewFactory interviewFactory;
    private final EventPublisher eventPublisher;
    private final ObjectMapper objectMapper;

    @Transactional
    public InterviewResponseDto startNewInterview(InterviewRequestDto requestDto, Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found with ID: " + userId));

        Interview interview = interviewFactory.createInterviewFromRequest(requestDto, user);
        
        // Set scheduled end time based on duration
        if (interview.getInterviewDurationMinutes() != null && interview.getInterviewDurationMinutes() > 0) {
            interview.setScheduledEndAt(
                OffsetDateTime.now().plusMinutes(interview.getInterviewDurationMinutes())
            );
        }
        
        interview = interviewRepository.save(interview);

        String firstQuestion = geminiService.generateInitialQuestion(
                user,
                interview.getRole(),
                interview.getSkills(),
                interview.getInterviewType()
        );

        saveChatMessage(interview, ChatMessage.SenderType.AI, firstQuestion);
        
        InterviewResponseDto responseDto = new InterviewResponseDto();
        responseDto.setInterviewId(interview.getId());
        responseDto.setInitialQuestion(firstQuestion);
        return responseDto;
    }

    @Transactional
    public String handleUserResponse(Long interviewId, String userMessage, Long userId) {
        Interview interview = interviewRepository.findById(interviewId)
                .orElseThrow(() -> new EntityNotFoundException("Interview not found with ID: " + interviewId));

        // Verify that the interview belongs to the authenticated user
        if (!interview.getUser().getId().equals(userId)) {
            throw new EntityNotFoundException("Interview not found or access denied");
        }

        if ("COMPLETED".equals(interview.getStatus())) {
            return "INTERVIEW_ENDED: This interview has already been completed.";
        }

        long minutesElapsed = ChronoUnit.MINUTES.between(interview.getCreatedAt(), OffsetDateTime.now());

        saveChatMessage(interview, ChatMessage.SenderType.USER, userMessage);

        if (minutesElapsed >= interview.getInterviewDurationMinutes()) {
            interview.setStatus("COMPLETED");
            interview.setEndedAt(OffsetDateTime.now());
            interviewRepository.save(interview);
            
            // Publish interview completion event
            eventPublisher.publishEvent(new InterviewCompletedEvent(interview, Map.of(
                    "completionReason", "TIME_LIMIT_REACHED",
                    "durationMinutes", minutesElapsed,
                    "timestamp", interview.getEndedAt()
            )));
            
            String finalMessage = "Thank you for your time. The interview is now complete.";
            saveChatMessage(interview, ChatMessage.SenderType.AI, finalMessage);
            return "INTERVIEW_ENDED: " + finalMessage;
        }

        String chatHistory = getFormattedChatHistory(interviewId);
        String resumeText = interview.getUser().getResumeText() != null ? interview.getUser().getResumeText() : "No resume was provided.";

        String nextAiQuestion = geminiService.generateNextQuestion(
                interview.getRole(),
                interview.getSkills(),
                interview.getInterviewType(),
                resumeText,
                chatHistory
        );

        // Check if AI decided to terminate the interview due to inappropriate behavior
        if (nextAiQuestion.startsWith("TERMINATE_INTERVIEW:")) {
            String terminationMessage = nextAiQuestion.substring("TERMINATE_INTERVIEW:".length()).trim();
            
            // Mark interview as completed
            interview.setStatus("COMPLETED");
            interview.setEndedAt(OffsetDateTime.now());
            
            // Store termination reason in feedback
            interview.setFeedback("Interview terminated due to unprofessional conduct. " + terminationMessage);
            
            // Save the AI's termination message
            saveChatMessage(interview, ChatMessage.SenderType.AI, terminationMessage);
            
            // Save interview
            interviewRepository.save(interview);
            
            // Publish interview completion event
            eventPublisher.publishEvent(new InterviewCompletedEvent(interview, Map.of(
                    "completionReason", "TERMINATED_BY_AI",
                    "reason", "Inappropriate language/behavior",
                    "timestamp", interview.getEndedAt()
            )));
            
            return "INTERVIEW_ENDED: " + terminationMessage;
        }

        saveChatMessage(interview, ChatMessage.SenderType.AI, nextAiQuestion);

        return nextAiQuestion;
    }

    @Transactional
    public String generateFeedback(Long interviewId, Long userId) {
        Interview interview = interviewRepository.findById(interviewId)
                .orElseThrow(() -> new EntityNotFoundException("Interview not found with ID: " + interviewId));
        
        // Verify that the interview belongs to the authenticated user
        if (!interview.getUser().getId().equals(userId)) {
            throw new EntityNotFoundException("Interview not found or access denied");
        }
        
        if (!"COMPLETED".equals(interview.getStatus())) {
             interview.setStatus("COMPLETED");
             interview.setEndedAt(OffsetDateTime.now());
             
             // Publish interview completion event
             eventPublisher.publishEvent(new InterviewCompletedEvent(interview, Map.of(
                     "completionReason", "MANUAL_COMPLETION",
                     "timestamp", interview.getEndedAt()
             )));
        }

        User user = interview.getUser();
        String chatHistory = getFormattedChatHistory(interviewId);
        String resumeText = user.getResumeText() != null ? user.getResumeText() : "No resume was provided.";

        String feedback = geminiService.generateFeedback(
                chatHistory,
                resumeText,
                interview.getRole(),
                interview.getSkills()
        );

        interview.setFeedback(feedback);
        interviewRepository.save(interview);
        return feedback;
    }

    @Transactional(readOnly = true)
    public List<Interview> getInterviewHistoryForUser(Long userId) {
        return interviewRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional
    public void endInterview(Long interviewId, Long userId) {
        Interview interview = interviewRepository.findById(interviewId)
                .orElseThrow(() -> new EntityNotFoundException("Interview not found with ID: " + interviewId));
        
        // Verify that the interview belongs to the authenticated user
        if (!interview.getUser().getId().equals(userId)) {
            throw new EntityNotFoundException("Interview not found or access denied");
        }
        
        if ("COMPLETED".equals(interview.getStatus())) {
            throw new IllegalStateException("Interview is already completed");
        }
        
        // Mark interview as completed
        interview.setStatus("COMPLETED");
        interview.setEndedAt(OffsetDateTime.now());
        
        long minutesElapsed = ChronoUnit.MINUTES.between(interview.getCreatedAt(), OffsetDateTime.now());
        
        // Save final AI message
        String finalMessage = "Thank you for your time. The interview has been manually ended.";
        saveChatMessage(interview, ChatMessage.SenderType.AI, finalMessage);
        
        // Save interview
        interviewRepository.save(interview);
        
        // Publish interview completion event
        eventPublisher.publishEvent(new InterviewCompletedEvent(interview, Map.of(
            "completionReason", "MANUAL_END",
            "durationMinutes", minutesElapsed,
            "timestamp", interview.getEndedAt()
        )));
    }

    @Transactional(readOnly = true)
    public Interview getInterviewById(Long interviewId, Long userId) {
        Interview interview = interviewRepository.findById(interviewId)
                .orElseThrow(() -> new EntityNotFoundException("Interview not found with ID: " + interviewId));
        
        // Verify that the interview belongs to the authenticated user
        if (!interview.getUser().getId().equals(userId)) {
            throw new EntityNotFoundException("Interview not found or access denied");
        }
        
        return interview;
    }

    private void saveChatMessage(Interview interview, ChatMessage.SenderType sender, String message) {
        ChatMessage chatMessage = new ChatMessage();
        chatMessage.setInterview(interview);
        chatMessage.setSenderType(sender);
        chatMessage.setMessageText(message);
        chatMessageRepository.save(chatMessage);
    }

    private String getFormattedChatHistory(Long interviewId) {
        List<ChatMessage> messages = chatMessageRepository.findByInterviewIdOrderByCreatedAtAsc(interviewId);
        return messages.stream()
                .map(msg -> msg.getSenderType().name() + ": " + msg.getMessageText())
                .collect(Collectors.joining("\n"));
    }

    // Enhanced methods for new features

    @Transactional
    public InterviewResponseDto startNewInterviewWithConfiguration(InterviewConfigurationDto configDto, Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found with ID: " + userId));

        // Create interview with enhanced configuration
        Interview interview = new Interview();
        interview.setUser(user);
        interview.setRole(configDto.getRole());
        interview.setInterviewDurationMinutes(configDto.getDurationMinutes());
        interview.setInterviewerPersona(configDto.getInterviewerPersona());
        interview.setCompany(configDto.getCompany());
        interview.setStatus("IN_PROGRESS");
        interview.setInterviewType("TECHNICAL"); // Default type
        
        // Set scheduled end time
        interview.setScheduledEndAt(OffsetDateTime.now().plusMinutes(configDto.getDurationMinutes()));


        interview = interviewRepository.save(interview);

        // Save focus areas
        for (InterviewConfigurationDto.FocusAreaDto focusAreaDto : configDto.getFocusAreas()) {
            InterviewFocusArea focusArea = new InterviewFocusArea();
            focusArea.setInterview(interview);
            focusArea.setAreaName(focusAreaDto.getAreaName());
            focusArea.setWeightPercentage(focusAreaDto.getWeightPercentage());
            focusAreaRepository.save(focusArea);
        }

        // Generate initial question with persona
        String firstQuestion = geminiService.generateInitialQuestionWithPersona(user, interview);
        
        // Save initial AI message with turn number
        ChatMessage initialMessage = new ChatMessage();
        initialMessage.setInterview(interview);
        initialMessage.setSenderType(ChatMessage.SenderType.AI);
        initialMessage.setMessageText(firstQuestion);
        initialMessage.setTurnNumber(1);

        // Check for coding challenge trigger in initial question
        if (geminiService.containsCodingChallengeTrigger(firstQuestion)) {
            CodingChallengeDto challenge = geminiService.extractCodingChallenge(firstQuestion);
            if (challenge != null) {
                initialMessage.setIsCodingChallenge(true);
                @SuppressWarnings("unchecked")
                Map<String, Object> codingData = objectMapper.convertValue(challenge, Map.class);
                initialMessage.setCodingProblemData(codingData);
            }
        }

        chatMessageRepository.save(initialMessage);

        InterviewResponseDto responseDto = new InterviewResponseDto();
        responseDto.setInterviewId(interview.getId());
        responseDto.setInitialQuestion(firstQuestion);
        responseDto.setCurrentQuestionId(initialMessage.getId());
        return responseDto;
    }

    @Transactional
    public String handleUserResponseWithCodingSupport(Long interviewId, String userMessage, Long userId) {
        Interview interview = interviewRepository.findById(interviewId)
                .orElseThrow(() -> new EntityNotFoundException("Interview not found with ID: " + interviewId));

        if (!interview.getUser().getId().equals(userId)) {
            throw new EntityNotFoundException("Interview not found or access denied");
        }

        if ("COMPLETED".equals(interview.getStatus())) {
            return "INTERVIEW_ENDED: This interview has already been completed.";
        }

        // Check time limit
        if (interview.getScheduledEndAt() != null && OffsetDateTime.now().isAfter(interview.getScheduledEndAt())) {
            return endInterviewDueToTimeLimit(interview);
        }

        // Get next turn number
        Integer nextTurnNumber = getNextTurnNumber(interviewId);

        // Save user message
        ChatMessage userMessageEntity = new ChatMessage();
        userMessageEntity.setInterview(interview);
        userMessageEntity.setSenderType(ChatMessage.SenderType.USER);
        userMessageEntity.setMessageText(userMessage);
        userMessageEntity.setTurnNumber(nextTurnNumber);
        chatMessageRepository.save(userMessageEntity);

        // Generate AI response with persona
        String chatHistory = getFormattedChatHistory(interviewId);
        String aiResponse = geminiService.generateNextQuestionWithPersona(interview, chatHistory);

        // Check for coding challenge trigger
        if (geminiService.containsCodingChallengeTrigger(aiResponse)) {
            CodingChallengeDto challenge = geminiService.extractCodingChallenge(aiResponse);
            if (challenge != null) {
                // Save AI message with coding challenge data
                ChatMessage aiMessage = new ChatMessage();
                aiMessage.setInterview(interview);
                aiMessage.setSenderType(ChatMessage.SenderType.AI);
                aiMessage.setMessageText(aiResponse);
                aiMessage.setTurnNumber(nextTurnNumber + 1);
                aiMessage.setIsCodingChallenge(true);
                @SuppressWarnings("unchecked")
                Map<String, Object> codingData = objectMapper.convertValue(challenge, Map.class);
                aiMessage.setCodingProblemData(codingData);
                chatMessageRepository.save(aiMessage);

                // Return response with question ID for coding challenges
                return aiResponse + "\n\n[CODING_CHALLENGE_ID:" + aiMessage.getId() + "]";
            }
        }

        // Save regular AI message
        ChatMessage aiMessage = new ChatMessage();
        aiMessage.setInterview(interview);
        aiMessage.setSenderType(ChatMessage.SenderType.AI);
        aiMessage.setMessageText(aiResponse);
        aiMessage.setTurnNumber(nextTurnNumber + 1);
        chatMessageRepository.save(aiMessage);

        return aiResponse;
    }

    @Transactional
    public Map<String, Object> submitCode(CodeSubmissionDto submissionDto, Long interviewId, Long userId) {
        Interview interview = interviewRepository.findById(interviewId)
                .orElseThrow(() -> new EntityNotFoundException("Interview not found"));

        if (!interview.getUser().getId().equals(userId)) {
            throw new EntityNotFoundException("Access denied");
        }

        ChatMessage question = chatMessageRepository.findById(submissionDto.getQuestionId())
                .orElseThrow(() -> new EntityNotFoundException("Question not found"));

        if (!Boolean.TRUE.equals(question.getIsCodingChallenge())) {
            throw new IllegalArgumentException("This is not a coding challenge question");
        }

        // Create coding submission
        CodingSubmission submission = new CodingSubmission();
        submission.setQuestion(question);
        submission.setUserCode(submissionDto.getCode());
        submission.setLanguage(submissionDto.getLanguage());
        submission.setStatus("PROCESSING");
        CodingSubmission savedSubmission = codingSubmissionRepository.save(submission);

        // Extract coding challenge data
        Object codingProblemData = question.getCodingProblemData();
        if (codingProblemData == null) {
            throw new IllegalArgumentException("Coding problem data is missing from the question");
        }

        CodingChallengeDto challenge = objectMapper.convertValue(
            codingProblemData,
            CodingChallengeDto.class
        );

        try {
            // Submit to Judge0 and wait for results
            Map<String, Object> results = judge0Service.submitCode(savedSubmission, challenge).get();
            
            // Update submission with results
            savedSubmission.setJudge0Results(results);
            savedSubmission.setStatus("COMPLETED");
            codingSubmissionRepository.save(savedSubmission);
            
            // Generate AI feedback based on results asynchronously
            CompletableFuture.runAsync(() -> {
                try {
                    generateCodingFeedback(interview, savedSubmission, results);
                } catch (Exception e) {
                    log.error("Error generating coding feedback: {}", e.getMessage(), e);
                }
            });
            
            // Return results to frontend
            Map<String, Object> response = new HashMap<>();
            response.put("submissionId", savedSubmission.getId().toString());
            response.put("status", "COMPLETED");
            response.put("results", results);
            response.put("message", "Code executed successfully");
            
            return response;
            
        } catch (Exception e) {
            log.error("Error processing coding submission: {}", e.getMessage(), e);
            savedSubmission.setStatus("FAILED");
            codingSubmissionRepository.save(savedSubmission);
            
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("submissionId", savedSubmission.getId().toString());
            errorResponse.put("status", "FAILED");
            errorResponse.put("message", "Failed to execute code: " + e.getMessage());
            errorResponse.put("error", e.getMessage());
            
            return errorResponse;
        }
    }

    @Transactional
    public PerformanceReportDto generatePerformanceReport(Long interviewId, Long userId) {
        Interview interview = interviewRepository.findById(interviewId)
                .orElseThrow(() -> new EntityNotFoundException("Interview not found with ID: " + interviewId));

        if (!interview.getUser().getId().equals(userId)) {
            throw new EntityNotFoundException("Access denied");
        }

        // Check if report already exists
        if (performanceReportRepository.existsByInterviewId(interviewId)) {
            PerformanceReport existingReport = performanceReportRepository.findByInterviewId(interviewId)
                .orElseThrow(() -> new EntityNotFoundException("Report not found"));
            
            PerformanceReportDto dto = new PerformanceReportDto();
            dto.setId(existingReport.getId());
            dto.setInterviewId(existingReport.getInterview().getId());
            dto.setReportData(existingReport.getReportData());
            dto.setGeneratedAt(existingReport.getGeneratedAt().toString());
            return dto;
        }

        // Generate new report
        String chatHistory = getFormattedChatHistory(interviewId);
        String reportJson = geminiService.generatePerformanceReport(interview, chatHistory);

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> reportData = objectMapper.readValue(reportJson, Map.class);
            
            PerformanceReport report = new PerformanceReport();
            report.setInterview(interview);
            report.setReportData(reportData);
            report = performanceReportRepository.save(report);

            PerformanceReportDto dto = new PerformanceReportDto();
            dto.setId(report.getId());
            dto.setInterviewId(report.getInterview().getId());
            dto.setReportData(report.getReportData());
            dto.setGeneratedAt(report.getGeneratedAt().toString());
            return dto;

        } catch (Exception e) {
            log.error("Error parsing performance report JSON: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to generate performance report");
        }
    }

    private String endInterviewDueToTimeLimit(Interview interview) {
        interview.setStatus("COMPLETED");
        interview.setEndedAt(OffsetDateTime.now());
        interviewRepository.save(interview);

        eventPublisher.publishEvent(new InterviewCompletedEvent(interview, Map.of(
            "completionReason", "TIME_LIMIT_REACHED",
            "timestamp", interview.getEndedAt()
        )));

        String finalMessage = "Thank you for your time. The interview time limit has been reached.";
        
        ChatMessage finalChatMessage = new ChatMessage();
        finalChatMessage.setInterview(interview);
        finalChatMessage.setSenderType(ChatMessage.SenderType.AI);
        finalChatMessage.setMessageText(finalMessage);
        finalChatMessage.setTurnNumber(getNextTurnNumber(interview.getId()));
        chatMessageRepository.save(finalChatMessage);

        return "INTERVIEW_ENDED: " + finalMessage;
    }

    private Integer getNextTurnNumber(Long interviewId) {
        return chatMessageRepository.findTopByInterviewIdOrderByTurnNumberDesc(interviewId)
            .map(message -> message.getTurnNumber() + 1)
            .orElse(1);
    }

    private void generateCodingFeedback(Interview interview, CodingSubmission submission, Map<String, Object> results) {
        String chatHistory = getFormattedChatHistory(interview.getId());
        String codingResults = String.format(
            "Coding Challenge Results: %d/%d tests passed. Overall Status: %s",
            (Integer) results.get("passedTests"),
            (Integer) results.get("totalTests"),
            results.get("overallStatus")
        );

        String feedback = geminiService.generateFeedbackWithCodingResults(interview, chatHistory, codingResults);
        
        ChatMessage feedbackMessage = new ChatMessage();
        feedbackMessage.setInterview(interview);
        feedbackMessage.setSenderType(ChatMessage.SenderType.AI);
        feedbackMessage.setMessageText(feedback);
        feedbackMessage.setTurnNumber(getNextTurnNumber(interview.getId()));
        chatMessageRepository.save(feedbackMessage);
    }

    @Transactional(readOnly = true)
    public Long getCurrentQuestionId(Long interviewId, Long userId) {
        Interview interview = interviewRepository.findById(interviewId)
                .orElseThrow(() -> new EntityNotFoundException("Interview not found with ID: " + interviewId));

        // Verify that the interview belongs to the authenticated user
        if (!interview.getUser().getId().equals(userId)) {
            throw new EntityNotFoundException("Interview not found or access denied");
        }

        // Get the most recent AI message that is a coding challenge
        return chatMessageRepository.findTopByInterviewIdAndSenderTypeAndIsCodingChallengeTrueOrderByCreatedAtDesc(
                interviewId, ChatMessage.SenderType.AI.name())
                .map(ChatMessage::getId)
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getFunctionSignature(Long interviewId, Long questionId, String language, Long userId) {
        // Verify the interview belongs to the authenticated user
        Interview interview = interviewRepository.findById(interviewId)
                .orElseThrow(() -> new EntityNotFoundException("Interview not found with ID: " + interviewId));

        if (!interview.getUser().getId().equals(userId)) {
            throw new EntityNotFoundException("Interview not found or access denied");
        }

        // Get the chat message (question)
        ChatMessage question = chatMessageRepository.findById(questionId)
                .orElseThrow(() -> new EntityNotFoundException("Question not found with ID: " + questionId));

        // Verify the question belongs to the specified interview
        if (!question.getInterview().getId().equals(interviewId)) {
            throw new IllegalArgumentException("Question does not belong to the specified interview");
        }

        // Verify it's a coding challenge
        if (!Boolean.TRUE.equals(question.getIsCodingChallenge())) {
            throw new IllegalArgumentException("This is not a coding challenge question");
        }

        // Extract coding problem data
        Map<String, Object> codingProblemData = question.getCodingProblemData();
        if (codingProblemData == null || codingProblemData.isEmpty()) {
            throw new IllegalStateException("Coding problem data not found");
        }

        // Get problem statement
        String problemStatement = (String) codingProblemData.getOrDefault("description", "");
        if (problemStatement.isEmpty()) {
            throw new IllegalStateException("Problem statement not found in coding problem data");
        }

        // Generate function signature using Gemini for the requested language
        String functionSignature = geminiService.generateFunctionSignature(problemStatement, language);

        // Return the function signature with additional metadata
        return Map.of(
                "functionSignature", functionSignature,
                "language", language,
                "problemStatement", problemStatement,
                "questionId", questionId
        );
    }
}