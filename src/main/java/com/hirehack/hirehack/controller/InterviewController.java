package com.hirehack.hirehack.controller;

import com.hirehack.hirehack.dto.*;
import com.hirehack.hirehack.entity.Interview;
import com.hirehack.hirehack.entity.User;
import com.hirehack.hirehack.service.InterviewService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/interviews")
@RequiredArgsConstructor
@Tag(name = "Interviews", description = "AI-powered interview management endpoints")
@SecurityRequirement(name = "bearerAuth")
public class InterviewController {

    private final InterviewService interviewService;

    @PostMapping("/start")
    public ResponseEntity<InterviewResponseDto> startInterview(@RequestBody InterviewRequestDto requestDto, Authentication authentication) {
        User currentUser = (User) authentication.getPrincipal();
        InterviewResponseDto response = interviewService.startNewInterview(requestDto, currentUser.getId());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{interviewId}/chat")
    public ResponseEntity<Map<String, String>> postChatMessage(
            @PathVariable Long interviewId,
            @RequestBody ChatMessageDto chatMessageDto,
            Authentication authentication) {
        User currentUser = (User) authentication.getPrincipal();
        String aiReply = interviewService.handleUserResponse(interviewId, chatMessageDto.getMessage(), currentUser.getId());
        return ResponseEntity.ok(Map.of("reply", aiReply));
    }

    @PostMapping("/{interviewId}/generate-feedback")
    public ResponseEntity<Map<String, String>> generateFeedback(@PathVariable Long interviewId, Authentication authentication) {
        User currentUser = (User) authentication.getPrincipal();
        String feedback = interviewService.generateFeedback(interviewId, currentUser.getId());
        return ResponseEntity.ok(Map.of("feedback", feedback));
    }

    @GetMapping("/history")
    public ResponseEntity<List<Interview>> getInterviewHistory(Authentication authentication) {
        User currentUser = (User) authentication.getPrincipal();
        return ResponseEntity.ok(interviewService.getInterviewHistoryForUser(currentUser.getId()));
    }

    @PostMapping("/{interviewId}/end")
    public ResponseEntity<Map<String, String>> endInterview(@PathVariable Long interviewId, Authentication authentication) {
        User currentUser = (User) authentication.getPrincipal();
        interviewService.endInterview(interviewId, currentUser.getId());
        return ResponseEntity.ok(Map.of("message", "Interview ended successfully"));
    }

    @GetMapping("/{interviewId}")
    public ResponseEntity<Interview> getInterviewById(@PathVariable Long interviewId, Authentication authentication) {
        User currentUser = (User) authentication.getPrincipal();
        Interview interview = interviewService.getInterviewById(interviewId, currentUser.getId());
        return ResponseEntity.ok(interview);
    }

    // Enhanced endpoints for new features

    @Operation(summary = "Start Enhanced Interview", description = "Start a new AI interview with advanced configuration including focus areas, interviewer persona, and company-specific tracks")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Interview started successfully",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = InterviewResponseDto.class))),
            @ApiResponse(responseCode = "400", description = "Invalid configuration"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    @PostMapping("/start-enhanced")
    public ResponseEntity<InterviewResponseDto> startInterviewWithConfiguration(
            @Parameter(description = "Interview configuration including role, focus areas, duration, and persona", required = true)
            @Valid @RequestBody InterviewConfigurationDto configDto, 
            Authentication authentication) {
        User currentUser = (User) authentication.getPrincipal();
        InterviewResponseDto response = interviewService.startNewInterviewWithConfiguration(configDto, currentUser.getId());
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Submit Answer", description = "Submit an answer to the current interview question. May trigger coding challenges if detected.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Answer processed successfully",
                    content = @Content(mediaType = "application/json",
                            examples = @io.swagger.v3.oas.annotations.media.ExampleObject(value = "{\"reply\": \"Great answer! Let's move to the next question...\"}"))),
            @ApiResponse(responseCode = "400", description = "Invalid interview or answer"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    @PostMapping("/{interviewId}/answer")
    public ResponseEntity<Map<String, String>> submitAnswer(
            @Parameter(description = "Interview ID", required = true)
            @PathVariable Long interviewId,
            @Parameter(description = "Answer to the current question", required = true)
            @RequestBody Map<String, String> request,
            Authentication authentication) {
        User currentUser = (User) authentication.getPrincipal();
        String answer = request.get("answer");
        String aiReply = interviewService.handleUserResponseWithCodingSupport(interviewId, answer, currentUser.getId());
        return ResponseEntity.ok(Map.of("reply", aiReply));
    }

    @Operation(summary = "Submit Code", description = "Submit code solution for a coding challenge. Code will be executed against all test cases using Judge0 API and results will be returned.")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Code executed successfully",
                    content = @Content(mediaType = "application/json",
                            examples = @io.swagger.v3.oas.annotations.media.ExampleObject(value = "{\"status\":\"COMPLETED\",\"results\":{\"passedTests\":3,\"totalTests\":5,\"overallStatus\":\"FAILED\",\"testResults\":[...]},\"message\":\"Code executed successfully\"}"))),
            @ApiResponse(responseCode = "400", description = "Invalid code submission"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    @PostMapping("/{interviewId}/submit-code")
    public ResponseEntity<Map<String, Object>> submitCode(
            @Parameter(description = "Interview ID", required = true)
            @PathVariable Long interviewId,
            @Parameter(description = "Code submission details", required = true)
            @Valid @RequestBody CodeSubmissionDto submissionDto,
            Authentication authentication) {
        User currentUser = (User) authentication.getPrincipal();
        Map<String, Object> result = interviewService.submitCode(submissionDto, interviewId, currentUser.getId());
        return ResponseEntity.ok(result);
    }

    @Operation(summary = "Get Performance Report", description = "Get AI-generated performance report for a completed interview")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Performance report retrieved successfully",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = PerformanceReportDto.class))),
            @ApiResponse(responseCode = "400", description = "Interview not found or not completed"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    @GetMapping("/{interviewId}/report")
    public ResponseEntity<PerformanceReportDto> getPerformanceReport(
            @Parameter(description = "Interview ID", required = true)
            @PathVariable Long interviewId, 
            Authentication authentication) {
        User currentUser = (User) authentication.getPrincipal();
        PerformanceReportDto report = interviewService.generatePerformanceReport(interviewId, currentUser.getId());
        return ResponseEntity.ok(report);
    }

    @Operation(summary = "Get Current Question ID", description = "Get the current coding challenge question ID for an interview")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Current question ID retrieved successfully",
                    content = @Content(mediaType = "application/json",
                            examples = @io.swagger.v3.oas.annotations.media.ExampleObject(value = "{\"questionId\": 123}"))),
            @ApiResponse(responseCode = "400", description = "Interview not found or no coding challenge available"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    @GetMapping("/{interviewId}/current-question")
    public ResponseEntity<Map<String, Long>> getCurrentQuestionId(
            @Parameter(description = "Interview ID", required = true)
            @PathVariable Long interviewId,
            Authentication authentication) {
        User currentUser = (User) authentication.getPrincipal();
        Long questionId = interviewService.getCurrentQuestionId(interviewId, currentUser.getId());
        if (questionId == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(Map.of("questionId", questionId));
    }

    @Operation(summary = "Get Function Signature", description = "Get the function signature for a coding problem based on interview ID, question ID, and language")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Function signature retrieved successfully",
                    content = @Content(mediaType = "application/json",
                            examples = @io.swagger.v3.oas.annotations.media.ExampleObject(value = "{\"functionSignature\": \"def find_max(nums):\", \"language\": \"python\"}"))),
            @ApiResponse(responseCode = "400", description = "Invalid request or question not a coding challenge"),
            @ApiResponse(responseCode = "404", description = "Question not found"),
            @ApiResponse(responseCode = "401", description = "Unauthorized")
    })
    @GetMapping("/{interviewId}/{questionId}/function-signature")
    public ResponseEntity<?> getFunctionSignatureOfCodingProblem(
            @Parameter(description = "Interview ID", required = true)
            @PathVariable Long interviewId,

            @Parameter(description = "Question ID (ChatMessage ID)", required = true)
            @PathVariable Long questionId,

            @Parameter(description = "Programming language", required = true)
            @RequestParam(value = "language") String language,

            Authentication authentication
    ){
        User currentUser = (User) authentication.getPrincipal();
        Map<String, Object> response = interviewService.getFunctionSignature(interviewId, questionId, language, currentUser.getId());
        return ResponseEntity.ok(response);
    }
}