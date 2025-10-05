package com.hirehack.hirehack.dto;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;

@Data
public class CodingChallengeDto {
    @NotBlank(message = "Problem statement is required")
    private String problemStatement;

    @NotBlank(message = "Function signature is required")
    private String functionSignature;

    @NotNull(message = "Test cases are required")
    private List<TestCaseDto> testCases;

    @NotBlank(message = "Language is required")
    private String language;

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



