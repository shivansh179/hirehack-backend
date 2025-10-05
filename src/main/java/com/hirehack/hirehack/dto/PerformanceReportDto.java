package com.hirehack.hirehack.dto;

import lombok.Data;
import java.util.Map;

@Data
public class PerformanceReportDto {
    private String id;
    private Long interviewId;
    private Map<String, Object> reportData;
    private String generatedAt;
}



