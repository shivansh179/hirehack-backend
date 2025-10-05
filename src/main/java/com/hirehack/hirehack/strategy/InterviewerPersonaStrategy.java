package com.hirehack.hirehack.strategy;

import com.hirehack.hirehack.entity.User;

public interface InterviewerPersonaStrategy {
    String generateSystemPrompt(User user, String role, String company, String focusAreas);
    String getPersonaName();
    String getPersonaDescription();
}



