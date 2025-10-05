package com.hirehack.hirehack.dto;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Data
public class CodeSubmissionDto {
    @NotBlank(message = "Code is required")
    private String code;

    @NotBlank(message = "Language is required")
    private String language;

    @NotNull(message = "Question ID is required")
    private Long questionId;
}



