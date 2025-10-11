package com.hirehack.hirehack.dto;

import lombok.Data;

@Data
public class InterviewResponseDto {
    private Long interviewId;
    private String initialQuestion;
    private Long currentQuestionId;
}