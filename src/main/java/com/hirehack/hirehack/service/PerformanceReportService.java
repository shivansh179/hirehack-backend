package com.hirehack.hirehack.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hirehack.hirehack.entity.Interview;
import com.hirehack.hirehack.entity.PerformanceReport;
import com.hirehack.hirehack.repository.PerformanceReportRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Slf4j
@Service
@RequiredArgsConstructor
public class PerformanceReportService {

    private final GeminiService geminiService;
    private final PerformanceReportRepository performanceReportRepository;
    private final ObjectMapper objectMapper;

    @Async
    public CompletableFuture<PerformanceReport> generateReportAsync(Interview interview, String chatHistory) {
        try {
            log.info("Starting asynchronous performance report generation for interview: {}", interview.getId());
            
            // Generate the report using Gemini
            String reportJson = geminiService.generatePerformanceReport(interview, chatHistory);
            
            // Parse the JSON response
            Map<String, Object> reportData = objectMapper.readValue(reportJson, Map.class);
            
            // Create and save the performance report
            PerformanceReport report = new PerformanceReport();
            report.setInterview(interview);
            report.setReportData(reportData);
            report = performanceReportRepository.save(report);
            
            log.info("Successfully generated performance report for interview: {}", interview.getId());
            return CompletableFuture.completedFuture(report);
            
        } catch (Exception e) {
            log.error("Error generating performance report for interview {}: {}", interview.getId(), e.getMessage(), e);
            return CompletableFuture.failedFuture(e);
        }
    }

    public PerformanceReport generateReportSync(Interview interview, String chatHistory) {
        try {
            log.info("Generating performance report for interview: {}", interview.getId());
            
            // Generate the report using Gemini
            String reportJson = geminiService.generatePerformanceReport(interview, chatHistory);
            
            // Parse the JSON response
            Map<String, Object> reportData = objectMapper.readValue(reportJson, Map.class);
            
            // Create and save the performance report
            PerformanceReport report = new PerformanceReport();
            report.setInterview(interview);
            report.setReportData(reportData);
            report = performanceReportRepository.save(report);
            
            log.info("Successfully generated performance report for interview: {}", interview.getId());
            return report;
            
        } catch (Exception e) {
            log.error("Error generating performance report for interview {}: {}", interview.getId(), e.getMessage(), e);
            throw new RuntimeException("Failed to generate performance report", e);
        }
    }
}



