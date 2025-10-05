package com.hirehack.hirehack.dto;

import lombok.Data;
import jakarta.validation.constraints.*;
import java.util.List;
import java.util.Map;

@Data
public class InterviewConfigurationDto {
    @NotBlank(message = "Role is required")
    private String role;

    @NotEmpty(message = "Focus areas are required")
    private List<FocusAreaDto> focusAreas;

    @NotNull(message = "Duration is required")
    @Min(value = 15, message = "Duration must be at least 15 minutes")
    @Max(value = 120, message = "Duration must not exceed 120 minutes")
    private Integer durationMinutes;

    @NotBlank(message = "Interviewer persona is required")
    private String interviewerPersona;

    private String company;

    @Data
    public static class FocusAreaDto {
        @NotBlank(message = "Area name is required")
        private String areaName;

        @NotNull(message = "Weight percentage is required")
        @Min(value = 0, message = "Weight percentage must be at least 0")
        @Max(value = 100, message = "Weight percentage must not exceed 100")
        private Integer weightPercentage;
    }
}



