package com.hirehack.hirehack.strategy;

import com.hirehack.hirehack.entity.User;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class InterviewerPersonaContext {
    
    private final Map<String, InterviewerPersonaStrategy> personaStrategies;

    public InterviewerPersonaContext(List<InterviewerPersonaStrategy> strategyList) {
        this.personaStrategies = strategyList.stream()
                .collect(Collectors.toMap(
                        InterviewerPersonaStrategy::getPersonaName,
                        Function.identity()
                ));
    }

    public String generateSystemPrompt(String personaType, User user, String role, String company, String focusAreas) {
        InterviewerPersonaStrategy strategy = personaStrategies.get(personaType.toUpperCase());
        if (strategy == null) {
            strategy = personaStrategies.get("FRIENDLY"); // Default to friendly
        }
        return strategy.generateSystemPrompt(user, role, company, focusAreas);
    }

    public InterviewerPersonaStrategy getPersonaStrategy(String personaType) {
        return personaStrategies.get(personaType.toUpperCase());
    }

    public Map<String, InterviewerPersonaStrategy> getAllPersonas() {
        return personaStrategies;
    }
}



