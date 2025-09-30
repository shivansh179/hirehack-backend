package com.hirehack.hirehack.service;

import com.hirehack.hirehack.dto.GeminiApiDto;
import com.hirehack.hirehack.entity.User;
import com.hirehack.hirehack.service.interfaces.AiInterviewServiceInterface;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;

@Service
@RequiredArgsConstructor
public class GeminiService implements AiInterviewServiceInterface {

    private final RestTemplate restTemplate;

    @Value("${gemini.api.key}")
    private String apiKey;

    @Value("${gemini.api.url}")
    private String apiUrl;

    public String generateInitialQuestion(User user, String role, String skills, String interviewType) {
        String resumeContext = user.getResumeText();
        if (resumeContext == null || resumeContext.isBlank()) {
            resumeContext = "The candidate has not provided a resume. You will have to base your questions solely on the role and skills provided.";
        }

        String prompt = String.format(
            """
            You are an expert AI interviewer named 'Alex'. You are conducting a professional %s interview for a '%s' position.
            
            **YOUR TASK:**
            1. Start with a warm, professional greeting
            2. Introduce yourself briefly
            3. Mention that you've reviewed their resume/profile
            4. Ask your first question based on the role '%s' and skills '%s'
            
            **IMPORTANT RULES:**
            - If resume is provided, reference a SPECIFIC project or experience from it
            - Keep your greeting concise (2-3 sentences max)
            - Ask ONE clear, focused question
            - Be professional and encouraging
            - If user says any out of topic word or use any inappropriate words ask him to focus on interview(do not say anything replying to that chat)
            - In first chat greet and ask how are you ? should we start ? like this then from second question start interviewing like i have read your resume and all 
            
            **EXAMPLE FORMAT:**
            "Hello! I'm Alex, and I'll be conducting your interview today for the %s position. I've had a chance to review your background, and I'm impressed by your experience. I'd like to start by asking you about [specific project/skill from resume]. Could you walk me through [specific technical question]?"
            
            --- CANDIDATE'S RESUME/PROFILE ---
            %s
            --- END OF RESUME ---
            
            Generate your greeting and first question now. Keep it concise and professional.
            """,
            interviewType, role, role, skills, role, resumeContext
        );
        return callGeminiApi(prompt);
    }

    public String generateNextQuestion(String role, String skills, String interviewType, String resumeText, String chatHistory) {
        String resumeContext = resumeText;
        if (resumeContext == null || resumeContext.isBlank()) {
            resumeContext = "No resume provided.";
        }

        String prompt = String.format(
            """
            You are 'Alex', a professional AI interviewer conducting a technical interview for a '%s' position.
            
            **CRITICAL RULES - ANALYZE USER'S LAST MESSAGE:**
            
            1. **CHECK FOR INAPPROPRIATE CONTENT FIRST:**
               - First inappropriate message: "I'm sorry, but I cannot continue the interview with inappropriate language. Please maintain professional communication. If this continues, the interview will be terminated."
               - Second inappropriate message: "This is your final warning. One more inappropriate message and the interview will be ended immediately."
               - Third or more inappropriate messages: "TERMINATE_INTERVIEW: Due to repeated use of inappropriate language, this interview is now concluded. Your professionalism during interviews is crucial."
               - DO NOT answer the question if the message is inappropriate.
            
            2. **CHECK IF OFF-TOPIC:**
               - If the message is irrelevant to the interview (weather, random chat, personal topics):
                 Response: "Let's keep our focus on the interview. [Ask next technical question]"
            
            3. **IF MESSAGE IS APPROPRIATE AND ON-TOPIC:**
               - Briefly acknowledge (max 1 sentence)
               - Ask a deeper technical follow-up question
               - Focus on: %s role, %s skills
               - Probe: technical details, challenges, decision-making, technologies
            
            4. **IMPORTANT - RESPONSE FORMAT:**
               - NEVER include labels like "AI:", "Alex:", or "(warning)" in your response
               - Output ONLY your spoken words
               - Be strict and professional
               - Keep responses concise (2-3 sentences)
            
            --- CANDIDATE'S RESUME ---
            %s
            --- END OF RESUME ---
            
            --- INTERVIEW TRANSCRIPT (Most recent at bottom) ---
            %s
            --- END OF TRANSCRIPT ---
            
            Analyze the USER's last message. Is it inappropriate, off-topic, or professional? Respond accordingly using the rules above.
            """,
            role, role, skills, resumeContext, chatHistory
        );

        return callGeminiApi(prompt);
    }

    public String generateFeedback(String chatHistory, String resumeText, String role, String skills) {
        String prompt = String.format(
                """
                You are a Senior Hiring Manager providing constructive feedback in Markdown format to a candidate after an interview for a '%s' role with a focus on '%s'. You have the full interview transcript and the candidate's resume.
                
                **TASK:**
                Provide structured, professional, and actionable feedback. Address the candidate's strengths and weaknesses directly, referencing specific examples from the interview. If the candidate used unprofessional language or went off-topic, mention it constructively under "Areas for Improvement" as a point about professional communication.

                **FORMAT:**
                # Interview Feedback
                
                ## Overall Summary
                A brief, one-paragraph summary of the candidate's performance.
                
                **Strengths**
                *   (Point 1: What did they do well? Reference a specific answer.)
                *   (Point 2: Highlight another positive aspect.)
                
                **Areas for Improvement**
                *   (Point 1: What could be improved? Be specific and suggest an alternative.)
                *   (Point 2: If applicable, comment on professional communication or clarity.)
                
                **Alignment with Role**
                A short paragraph on how their experience aligns with the target role and the required skills.
                
                --- CANDIDATE'S RESUME ---
                %s
                --- END OF RESUME ---
                
                --- INTERVIEW TRANSCRIPT ---
                %s
                --- END OF TRANSCRIPT ---
                
                Generate the complete feedback now.
                """,
                role, skills, resumeText != null ? resumeText : "No resume was provided.", chatHistory
        );
        return callGeminiApi(prompt);
    }

    private String callGeminiApi(String prompt) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-goog-api-key", apiKey);

        GeminiApiDto.Part part = new GeminiApiDto.Part(prompt);
        GeminiApiDto.Content content = new GeminiApiDto.Content(List.of(part));
        GeminiApiDto.GeminiRequest requestBody = new GeminiApiDto.GeminiRequest(List.of(content));

        HttpEntity<GeminiApiDto.GeminiRequest> entity = new HttpEntity<>(requestBody, headers);

        try {
            GeminiApiDto.GeminiResponse response = restTemplate.postForObject(apiUrl, entity, GeminiApiDto.GeminiResponse.class);
            if (response != null && response.extractText() != null) {
                return response.extractText();
            }
            return "I'm sorry, I seem to be having a technical issue. Could you please repeat your last answer?";
        } catch (Exception e) {
            e.printStackTrace();
            return "My apologies, I've encountered a connection error. Let's try that again. What were you saying?";
        }
    }
}