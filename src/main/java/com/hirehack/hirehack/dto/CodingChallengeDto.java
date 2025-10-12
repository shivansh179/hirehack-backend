package com.hirehack.hirehack.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;

@Data
public class CodingChallengeDto {
    @NotBlank(message = "Title is required")
    private String title;

    @NotBlank(message = "Difficulty is required")
    private String difficulty;

    @NotBlank(message = "Description is required")
    private String description;

    @NotNull(message = "Examples are required")
    private List<ExampleDto> examples;

    @NotNull(message = "Constraints are required")
    private List<String> constraints;

    @JsonProperty("required_complexity")
    @NotNull(message = "Required complexity is required")
    private ComplexityDto requiredComplexity;

    @JsonProperty("hidden_test_cases")
    private List<HiddenTestCaseDto> hiddenTestCases;

    // Legacy fields for backward compatibility (optional)
    private String problemStatement;
    private String functionSignature;
    private List<TestCaseDto> testCases;
    private String language;

    @Data
    public static class ExampleDto {
        private Integer id;
        
        @NotNull(message = "Input is required")
        private Map<String, Object> input;

        @NotBlank(message = "Output is required")
        private String output;

        private String explanation;
    }

    @Data
    public static class ComplexityDto {
        @NotBlank(message = "Time complexity is required")
        private String time;

        @NotBlank(message = "Space complexity is required")
        private String space;
    }

    @Data
    public static class HiddenTestCaseDto {
        @NotNull(message = "Input is required")
        private Map<String, Object> input;

        @NotBlank(message = "Output is required")
        private String output;
    }

    @Data
    public static class TestCaseDto {
        @NotBlank(message = "Input is required")
        private String input;

        @NotBlank(message = "Expected output is required")
        private String expectedOutput;

        @NotNull(message = "Is public is required")
        private Boolean isPublic;

        private String description;
    }
}



