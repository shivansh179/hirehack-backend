package com.hirehack.hirehack.service;

import com.hirehack.hirehack.dto.CodingChallengeDto;
import com.hirehack.hirehack.entity.CodingSubmission;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
@RequiredArgsConstructor
public class Judge0Service {

    private final RestTemplate restTemplate;

    @Value("${judge0.api.url:https://judge0-ce.p.rapidapi.com}")
    private String judge0ApiUrl;

    @Value("${judge0.api.key:}")
    private String judge0ApiKey;

    @Value("${judge0.api.host:judge0-ce.p.rapidapi.com}")
    private String judge0ApiHost;

    public CompletableFuture<Map<String, Object>> submitCode(CodingSubmission submission, CodingChallengeDto challenge) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                // Validate challenge is not null
                if (challenge == null) {
                    throw new IllegalArgumentException("Coding challenge cannot be null");
                }
                
                // Create batch submission
                Map<String, Object> batchSubmission = createBatchSubmission(submission, challenge);
                
                // Submit to Judge0
                String submissionId = submitToJudge0(batchSubmission);
                
                // Poll for results
                return pollForResults(submissionId);
                
            } catch (Exception e) {
                log.error("Error processing code submission: {}", e.getMessage(), e);
                return createErrorResult(e.getMessage());
            }
        });
    }

    private Map<String, Object> createBatchSubmission(CodingSubmission submission, CodingChallengeDto challenge) {
        List<Map<String, Object>> submissions = new ArrayList<>();
        
        for (CodingChallengeDto.TestCaseDto testCase : challenge.getTestCases()) {
            Map<String, Object> submissionData = new HashMap<>();
            submissionData.put("source_code", submission.getUserCode());
            submissionData.put("language_id", getLanguageId(submission.getLanguage()));
            submissionData.put("stdin", testCase.getInput());
            submissionData.put("expected_output", testCase.getExpectedOutput());
            submissionData.put("cpu_time_limit", "2.0");
            submissionData.put("memory_limit", 128000);
            submissions.add(submissionData);
        }
        
        Map<String, Object> batchSubmission = new HashMap<>();
        batchSubmission.put("submissions", submissions);
        return batchSubmission;
    }

    private String submitToJudge0(Map<String, Object> batchSubmission) throws Exception {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-RapidAPI-Key", judge0ApiKey);
        headers.set("X-RapidAPI-Host", judge0ApiHost);

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(batchSubmission, headers);
        
        String url = judge0ApiUrl + "/submissions/batch";
        ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
            url, HttpMethod.POST, entity, new ParameterizedTypeReference<Map<String, Object>>() {}
        );
        
        if (response.getStatusCode() == HttpStatus.CREATED && response.getBody() != null) {
            Map<String, Object> responseBody = response.getBody();
            return (String) responseBody.get("token");
        }
        
        throw new RuntimeException("Failed to submit code to Judge0");
    }

    private Map<String, Object> pollForResults(String submissionId) {
        int maxAttempts = 30; // 30 seconds timeout
        int attempt = 0;
        
        while (attempt < maxAttempts) {
            try {
                Map<String, Object> result = getSubmissionResult(submissionId);
                String status = (String) result.get("status");
                
                if ("Completed".equals(status)) {
                    return processResults(result);
                } else if ("Failed".equals(status) || "Error".equals(status)) {
                    return createErrorResult("Code execution failed");
                }
                
                Thread.sleep(1000); // Wait 1 second before next poll
                attempt++;
                
            } catch (Exception e) {
                log.error("Error polling for results: {}", e.getMessage(), e);
                return createErrorResult("Error retrieving results");
            }
        }
        
        return createErrorResult("Timeout waiting for results");
    }

    private Map<String, Object> getSubmissionResult(String submissionId) throws Exception {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-RapidAPI-Key", judge0ApiKey);
        headers.set("X-RapidAPI-Host", judge0ApiHost);

        HttpEntity<String> entity = new HttpEntity<>(headers);
        
        String url = judge0ApiUrl + "/submissions/batch/" + submissionId;
        ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
            url, HttpMethod.GET, entity, new ParameterizedTypeReference<Map<String, Object>>() {}
        );
        
        if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
            return response.getBody();
        }
        
        throw new RuntimeException("Failed to get submission result");
    }

    private Map<String, Object> processResults(Map<String, Object> result) {
        Map<String, Object> processedResult = new HashMap<>();
        
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> submissions = (List<Map<String, Object>>) result.get("submissions");
        List<Map<String, Object>> testResults = new ArrayList<>();
        
        int passedTests = 0;
        int totalTests = submissions.size();
        
        for (Map<String, Object> submission : submissions) {
            Map<String, Object> testResult = new HashMap<>();
            testResult.put("status", submission.get("status"));
            testResult.put("stdout", submission.get("stdout"));
            testResult.put("stderr", submission.get("stderr"));
            testResult.put("time", submission.get("time"));
            testResult.put("memory", submission.get("memory"));
            
            if ("Accepted".equals(submission.get("status"))) {
                passedTests++;
                testResult.put("passed", true);
            } else {
                testResult.put("passed", false);
            }
            
            testResults.add(testResult);
        }
        
        processedResult.put("testResults", testResults);
        processedResult.put("passedTests", passedTests);
        processedResult.put("totalTests", totalTests);
        processedResult.put("overallStatus", passedTests == totalTests ? "PASSED" : "FAILED");
        
        return processedResult;
    }

    private Map<String, Object> createErrorResult(String errorMessage) {
        Map<String, Object> errorResult = new HashMap<>();
        errorResult.put("error", errorMessage);
        errorResult.put("overallStatus", "ERROR");
        return errorResult;
    }

    private int getLanguageId(String language) {
        // Map common languages to Judge0 language IDs
        switch (language.toLowerCase()) {
            case "java": return 62;
            case "python": return 71;
            case "javascript": return 63;
            case "cpp": return 54;
            case "c": return 50;
            case "csharp": return 51;
            case "go": return 60;
            case "rust": return 73;
            case "php": return 68;
            case "ruby": return 72;
            case "swift": return 83;
            case "kotlin": return 78;
            case "scala": return 81;
            case "typescript": return 74;
            default: return 62; // Default to Java
        }
    }
}



