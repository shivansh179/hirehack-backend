package com.hirehack.hirehack.service;

import com.hirehack.hirehack.dto.*;
import com.hirehack.hirehack.entity.User;
import com.hirehack.hirehack.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CacheService {

    private final UserRepository userRepository;

    @Cacheable(value = "userProfiles", key = "#userId")
    public User getUserProfile(Long userId) {
        log.debug("Fetching user profile from database for user: {}", userId);
        return userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with ID: " + userId));
    }

    @CacheEvict(value = "userProfiles", key = "#userId")
    public void evictUserProfile(Long userId) {
        log.debug("Evicting user profile cache for user: {}", userId);
    }

    @Cacheable(value = "availableRoles")
    public List<String> getAvailableRoles() {
        log.debug("Loading available roles from cache");
        return Arrays.asList(
            "Software Engineer",
            "Senior Software Engineer",
            "Lead Software Engineer",
            "Principal Software Engineer",
            "Software Architect",
            "Full Stack Developer",
            "Frontend Developer",
            "Backend Developer",
            "DevOps Engineer",
            "Data Engineer",
            "Machine Learning Engineer",
            "Data Scientist",
            "Product Manager",
            "Technical Product Manager",
            "Engineering Manager",
            "Tech Lead",
            "Solutions Architect",
            "System Administrator",
            "Database Administrator",
            "QA Engineer",
            "Test Automation Engineer",
            "Security Engineer",
            "Cloud Engineer",
            "Mobile Developer",
            "Game Developer"
        );
    }

    @Cacheable(value = "focusAreas")
    public List<String> getAvailableFocusAreas() {
        log.debug("Loading available focus areas from cache");
        return Arrays.asList(
            "Data Structures",
            "Algorithms",
            "System Design",
            "Database Design",
            "Object-Oriented Programming",
            "Functional Programming",
            "Design Patterns",
            "Software Architecture",
            "Microservices",
            "API Design",
            "RESTful Services",
            "GraphQL",
            "Cloud Computing",
            "AWS",
            "Azure",
            "Google Cloud",
            "Docker",
            "Kubernetes",
            "CI/CD",
            "DevOps",
            "Security",
            "Performance Optimization",
            "Scalability",
            "Testing",
            "Unit Testing",
            "Integration Testing",
            "Test-Driven Development",
            "Behavior-Driven Development",
            "Agile Methodologies",
            "Scrum",
            "Kanban",
            "Project Management",
            "Leadership",
            "Communication",
            "Problem Solving",
            "Critical Thinking",
            "Code Review",
            "Version Control",
            "Git",
            "Linux",
            "Shell Scripting",
            "Python",
            "Java",
            "JavaScript",
            "TypeScript",
            "React",
            "Angular",
            "Vue.js",
            "Node.js",
            "Spring Boot",
            "Django",
            "Flask",
            "Express.js",
            "SQL",
            "NoSQL",
            "MongoDB",
            "PostgreSQL",
            "Redis",
            "Elasticsearch",
            "Kafka",
            "RabbitMQ",
            "Machine Learning",
            "Deep Learning",
            "Natural Language Processing",
            "Computer Vision",
            "Data Analysis",
            "Statistics",
            "Mathematics"
        );
    }

    @Cacheable(value = "interviewerPersonas")
    public List<String> getAvailableInterviewerPersonas() {
        log.debug("Loading available interviewer personas from cache");
        return Arrays.asList(
            "FRIENDLY",
            "STRICT", 
            "TECHNICAL",
            "BEHAVIORAL"
        );
    }

    @Cacheable(value = "companies")
    public List<String> getAvailableCompanies() {
        log.debug("Loading available companies from cache");
        return Arrays.asList(
            "Google",
            "Microsoft",
            "Amazon",
            "Apple",
            "Meta (Facebook)",
            "Netflix",
            "Uber",
            "Airbnb",
            "Twitter",
            "LinkedIn",
            "Salesforce",
            "Oracle",
            "IBM",
            "Intel",
            "NVIDIA",
            "Adobe",
            "PayPal",
            "Stripe",
            "Square",
            "Shopify",
            "Slack",
            "Zoom",
            "Dropbox",
            "Spotify",
            "Pinterest",
            "Snapchat",
            "TikTok",
            "ByteDance",
            "Alibaba",
            "Tencent",
            "Baidu",
            "Tesla",
            "SpaceX",
            "OpenAI",
            "Anthropic",
            "Palantir",
            "Snowflake",
            "Databricks",
            "MongoDB",
            "Elastic",
            "Atlassian",
            "GitHub",
            "GitLab",
            "Docker",
            "HashiCorp",
            "Red Hat",
            "VMware",
            "Cisco",
            "Juniper Networks",
            "Fortinet",
            "CrowdStrike",
            "Okta",
            "Auth0",
            "Twilio",
            "SendGrid",
            "Mailchimp",
            "HubSpot",
            "Salesforce",
            "ServiceNow",
            "Workday",
            "SAP",
            "Splunk",
            "New Relic",
            "Datadog",
            "PagerDuty",
            "Zendesk",
            "Intercom",
            "Freshworks",
            "Asana",
            "Monday.com",
            "Notion",
            "Airtable",
            "Figma",
            "Sketch",
            "InVision",
            "Canva",
            "Adobe Creative Suite"
        );
    }

//    @Cacheable(value = "systemConfiguration")
    public SystemConfigurationDto getSystemConfiguration() {
        log.debug("Loading system configuration from cache");

        return SystemConfigurationDto.builder()
                .focusAreas(getAvailableFocusAreas())
                .personas(getAvailableInterviewerPersonas())
                .companies(getAvailableCompanies())
                .build();
    }

    @CacheEvict(value = {"availableRoles", "focusAreas", "interviewerPersonas", "companies", "systemConfiguration"}, allEntries = true)
    public void evictAllSystemCaches() {
        log.info("Evicting all system caches");
    }
}



