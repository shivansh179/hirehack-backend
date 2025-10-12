package com.hirehack.hirehack.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hirehack.hirehack.dto.CodingChallengeDto;
import com.hirehack.hirehack.entity.CodingSubmission;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class Judge0Service {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${judge0.api.url:https://judge0-ce.p.rapidapi.com}")
    private String judge0ApiUrl;

    @Value("${judge0.api.key:}")
    private String judge0ApiKey;

    @Value("${judge0.api.host:judge0-ce.p.rapidapi.com}")
    private String judge0ApiHost;

    public CompletableFuture<Map<String, Object>> submitCode(CodingSubmission submission, CodingChallengeDto challenge) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                // Create batch submission
                Map<String, Object> batchSubmission = createBatchSubmission(submission, challenge);
                
                // Submit to Judge0
                List<String> submissionTokens = submitToJudge0(batchSubmission);
                
                // Poll for results
                return pollForResults(submissionTokens);
                
            } catch (Exception e) {
                log.error("Error processing code submission: {}", e.getMessage(), e);
                return createErrorResult(e.getMessage());
            }
        });
    }

    private Map<String, Object> createBatchSubmission(CodingSubmission submission, CodingChallengeDto challenge) {
        List<Map<String, Object>> submissions = new ArrayList<>();
        
        // Handle new structure with examples and hidden_test_cases
        if (challenge.getExamples() != null && !challenge.getExamples().isEmpty()) {
            // Add public test cases from examples
            for (CodingChallengeDto.ExampleDto example : challenge.getExamples()) {
                Map<String, Object> submissionData = createSubmissionData(
                    submission.getUserCode(),
                    submission.getLanguage(),
                    convertMapToString(example.getInput()),
                    example.getOutput()
                );
                submissions.add(submissionData);
            }
            
            // Add hidden test cases
            if (challenge.getHiddenTestCases() != null) {
                for (CodingChallengeDto.HiddenTestCaseDto hiddenTest : challenge.getHiddenTestCases()) {
                    Map<String, Object> submissionData = createSubmissionData(
                        submission.getUserCode(),
                        submission.getLanguage(),
                        convertMapToString(hiddenTest.getInput()),
                        hiddenTest.getOutput()
                    );
                    submissions.add(submissionData);
                }
            }
        }
        // Handle legacy structure with testCases (for backward compatibility)
        else if (challenge.getTestCases() != null && !challenge.getTestCases().isEmpty()) {
            for (CodingChallengeDto.TestCaseDto testCase : challenge.getTestCases()) {
                Map<String, Object> submissionData = createSubmissionData(
                    submission.getUserCode(),
                    submission.getLanguage(),
                    testCase.getInput(),
                    testCase.getExpectedOutput()
                );
                submissions.add(submissionData);
            }
        } else {
            throw new IllegalArgumentException("No test cases found in the coding challenge");
        }
        
        Map<String, Object> batchSubmission = new HashMap<>();
        batchSubmission.put("submissions", submissions);
        return batchSubmission;
    }
    
    private Map<String, Object> createSubmissionData(String code, String language, String input, String expectedOutput) {
        Map<String, Object> submissionData = new HashMap<>();
        submissionData.put("source_code", encodeBase64(code));
        submissionData.put("language_id", getLanguageId(language));
        submissionData.put("stdin", encodeBase64(input));
        submissionData.put("expected_output", encodeBase64(expectedOutput));
        submissionData.put("cpu_time_limit", 2.0);
        submissionData.put("memory_limit", 128000);
        return submissionData;
    }
    
    private String convertMapToString(Map<String, Object> inputMap) {
        // Convert the input map to a string format suitable for stdin
        // This will depend on your problem format, but here's a simple approach
        try {
            return objectMapper.writeValueAsString(inputMap);
        } catch (Exception e) {
            log.warn("Failed to convert input map to JSON string, using toString: {}", e.getMessage());
            return inputMap.toString();
        }
    }
    
    private String encodeBase64(String value) {
        if (value == null) {
            return null;
        }
        return Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }
    
    private String decodeBase64(String encodedValue) {
        if (encodedValue == null) {
            return null;
        }
        try {
            return new String(Base64.getDecoder().decode(encodedValue), StandardCharsets.UTF_8);
        } catch (Exception e) {
            log.warn("Failed to decode base64, returning original: {}", e.getMessage());
            return encodedValue;
        }
    }

    private List<String> submitToJudge0(Map<String, Object> batchSubmission) throws Exception {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-RapidAPI-Key", judge0ApiKey);
        headers.set("X-RapidAPI-Host", judge0ApiHost);

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(batchSubmission, headers);
        
        String url = judge0ApiUrl + "/submissions/batch?base64_encoded=true";
        log.info("Submitting batch to Judge0: {}", url);
        
        @SuppressWarnings("rawtypes")
        ResponseEntity<List> response = restTemplate.postForEntity(url, entity, List.class);
        
        if (response.getStatusCode() == HttpStatus.CREATED && response.getBody() != null) {
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> submissions = (List<Map<String, Object>>) response.getBody();
            List<String> tokens = submissions.stream()
                .map(sub -> (String) sub.get("token"))
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
            
            log.info("Received {} tokens from Judge0", tokens.size());
            return tokens;
        }
        
        throw new RuntimeException("Failed to submit code to Judge0");
    }

    private Map<String, Object> pollForResults(List<String> submissionTokens) {
        int maxAttempts = 30; // 30 seconds timeout
        int attempt = 0;
        
        String tokensParam = String.join(",", submissionTokens);
        
        while (attempt < maxAttempts) {
            try {
                List<Map<String, Object>> results = getSubmissionResults(tokensParam);
                
                // Check if all submissions are done processing
                boolean allCompleted = results.stream()
                    .allMatch(result -> {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> status = (Map<String, Object>) result.get("status");
                        if (status != null) {
                            Integer statusId = (Integer) status.get("id");
                            // Status ID 1 = In Queue, 2 = Processing
                            return statusId != null && statusId > 2;
                        }
                        return false;
                    });
                
                if (allCompleted) {
                    log.info("All submissions completed, processing results");
                    return processResults(results);
                }
                
                Thread.sleep(1000); // Wait 1 second before next poll
                attempt++;
                
            } catch (Exception e) {
                log.error("Error polling for results: {}", e.getMessage(), e);
                return createErrorResult("Error retrieving results: " + e.getMessage());
            }
        }
        
        return createErrorResult("Timeout waiting for results");
    }

    private List<Map<String, Object>> getSubmissionResults(String tokensParam) throws Exception {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-RapidAPI-Key", judge0ApiKey);
        headers.set("X-RapidAPI-Host", judge0ApiHost);

        HttpEntity<String> entity = new HttpEntity<>(headers);
        
        String url = judge0ApiUrl + "/submissions/batch?tokens=" + tokensParam + "&base64_encoded=true";
        log.debug("Polling Judge0: {}", url);
        
        @SuppressWarnings("rawtypes")
        ResponseEntity<Map> response = restTemplate.exchange(url, HttpMethod.GET, entity, Map.class);
        
        if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
            @SuppressWarnings("unchecked")
            Map<String, Object> responseBody = (Map<String, Object>) response.getBody();
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> submissions = (List<Map<String, Object>>) responseBody.get("submissions");
            return submissions;
        }
        
        throw new RuntimeException("Failed to get submission results");
    }

    private Map<String, Object> processResults(List<Map<String, Object>> submissions) {
        Map<String, Object> processedResult = new HashMap<>();
        List<Map<String, Object>> testResults = new ArrayList<>();
        
        int passedTests = 0;
        int totalTests = submissions.size();
        
        for (int i = 0; i < submissions.size(); i++) {
            Map<String, Object> submission = submissions.get(i);
            Map<String, Object> testResult = new HashMap<>();
            
            // Get status information
            @SuppressWarnings("unchecked")
            Map<String, Object> statusObj = (Map<String, Object>) submission.get("status");
            Integer statusId = statusObj != null ? (Integer) statusObj.get("id") : null;
            String statusDescription = statusObj != null ? (String) statusObj.get("description") : "Unknown";
            
            testResult.put("testNumber", i + 1);
            testResult.put("statusId", statusId);
            testResult.put("status", statusDescription);
            testResult.put("stdout", decodeBase64((String) submission.get("stdout")));
            testResult.put("stderr", decodeBase64((String) submission.get("stderr")));
            testResult.put("compile_output", decodeBase64((String) submission.get("compile_output")));
            testResult.put("time", submission.get("time"));
            testResult.put("memory", submission.get("memory"));
            
            // Status ID 3 = Accepted
            boolean passed = statusId != null && statusId == 3;
            testResult.put("passed", passed);
            
            if (passed) {
                passedTests++;
            }
            
            testResults.add(testResult);
        }
        
        processedResult.put("testResults", testResults);
        processedResult.put("passedTests", passedTests);
        processedResult.put("totalTests", totalTests);
        processedResult.put("overallStatus", passedTests == totalTests ? "PASSED" : "FAILED");
        processedResult.put("successRate", totalTests > 0 ? (passedTests * 100.0 / totalTests) : 0.0);
        
        log.info("Processing complete: {}/{} tests passed", passedTests, totalTests);
        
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



