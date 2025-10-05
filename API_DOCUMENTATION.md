# AI Interview Practice Platform - API Documentation

## Overview
This is a comprehensive AI-powered interview practice platform built with Spring Boot. The system simulates realistic, role-specific technical interviews for IT professionals using Google's Gemini 2.5 Flash API and Judge0 for coding challenges.

## Base URL
```
http://localhost:8080/api/v1
```

## Authentication
All endpoints (except authentication) require JWT authentication. Include the JWT token in the Authorization header:
```
Authorization: Bearer <your-jwt-token>
```

## API Endpoints

### Authentication

#### Send OTP
```http
POST /auth/otp/send
Content-Type: application/json

{
  "phoneNumber": "+1234567890"
}
```

#### Verify OTP
```http
POST /auth/otp/verify
Content-Type: application/json

{
  "phoneNumber": "+1234567890",
  "otp": "123456"
}
```

### User Management

#### Get Current User Profile
```http
GET /users/me
Authorization: Bearer <token>
```

#### Update User Profile
```http
PUT /users/me
Authorization: Bearer <token>
Content-Type: application/json

{
  "fullName": "John Doe",
  "profession": "Software Engineer",
  "yearsOfExperience": 5,
  "resumeText": "Resume content here..."
}
```

### System Configuration

#### Get Available Roles
```http
GET /system/roles
```

#### Get Available Focus Areas
```http
GET /system/focus-areas
```

#### Get Available Interviewer Personas
```http
GET /system/interviewer-personas
```

#### Get Available Companies
```http
GET /system/companies
```

### Interview Management

#### Start Enhanced Interview
```http
POST /interviews/start-enhanced
Authorization: Bearer <token>
Content-Type: application/json

{
  "role": "Software Engineer",
  "focusAreas": [
    {
      "areaName": "Data Structures",
      "weightPercentage": 40
    },
    {
      "areaName": "Algorithms",
      "weightPercentage": 35
    },
    {
      "areaName": "System Design",
      "weightPercentage": 25
    }
  ],
  "durationMinutes": 60,
  "interviewerPersona": "FRIENDLY",
  "company": "Google"
}
```

#### Submit Answer
```http
POST /interviews/{interviewId}/answer
Authorization: Bearer <token>
Content-Type: application/json

{
  "answer": "Your answer to the interview question"
}
```

#### Submit Code (for coding challenges)
```http
POST /interviews/{interviewId}/submit-code
Authorization: Bearer <token>
Content-Type: application/json

{
  "code": "def solution(nums):\n    return sum(nums)",
  "language": "python",
  "questionId": 123
}
```

#### Get Interview Details
```http
GET /interviews/{interviewId}
Authorization: Bearer <token>
```

#### Get Interview History
```http
GET /interviews/history
Authorization: Bearer <token>
```

#### End Interview
```http
POST /interviews/{interviewId}/end
Authorization: Bearer <token>
```

#### Get Performance Report
```http
GET /interviews/{interviewId}/report
Authorization: Bearer <token>
```

### Admin Endpoints

#### Get Admin Statistics
```http
GET /admin/stats
Authorization: Bearer <admin-token>
```

## Interviewer Personas

### FRIENDLY
- Warm and encouraging interviewer
- Provides positive reinforcement
- Creates comfortable environment
- Offers gentle guidance

### STRICT
- Rigorous and demanding interviewer
- Asks challenging technical questions
- Expects precise, technical answers
- Challenges assumptions

### TECHNICAL
- Highly technical and detail-oriented
- Focuses on algorithms and system design
- Discusses performance and optimization
- Uses technical terminology

### BEHAVIORAL
- Focuses on soft skills and cultural fit
- Asks about past experiences using STAR method
- Explores leadership and teamwork
- Discusses decision-making processes

## Coding Challenges

The AI can introduce coding challenges during interviews using the trigger `[START_CODING_CHALLENGE]` followed by a JSON object containing:

```json
{
  "problemStatement": "Write a function to find the maximum element in an array",
  "functionSignature": "def find_max(nums):",
  "language": "python",
  "testCases": [
    {
      "input": "[1, 5, 3, 9, 2]",
      "expectedOutput": "9",
      "isPublic": true,
      "description": "Basic test case"
    }
  ]
}
```

## Performance Reports

Performance reports are generated asynchronously and include:

```json
{
  "overallScore": 85,
  "focusAreaScores": {
    "Data Structures": 90,
    "Algorithms": 80,
    "System Design": 75
  },
  "clarityScore": 88,
  "technicalDepth": 82,
  "communicationSkills": 85,
  "problemSolvingApproach": 87,
  "strengths": [
    "Strong algorithmic thinking",
    "Clear communication"
  ],
  "areasForImprovement": [
    "Could improve system design knowledge"
  ],
  "recommendations": [
    "Focus on distributed systems concepts"
  ],
  "summary": "Candidate demonstrated solid technical skills..."
}
```

## Error Responses

All errors follow a consistent format:

```json
{
  "status": 400,
  "error": "Validation Failed",
  "message": "Invalid input data",
  "timestamp": "2024-01-15T10:30:00Z",
  "details": {
    "fieldName": "Error message for specific field"
  }
}
```

## Configuration

### Environment Variables
- `GEMINI_API_KEY`: Your Google Gemini API key
- `JUDGE0_API_KEY`: Your Judge0 API key (optional, for coding challenges)
- `JWT_SECRET`: Secret key for JWT token generation
- `DATABASE_URL`: PostgreSQL database connection string

### Application Properties
```properties
# Gemini API Configuration
gemini.api.key=your-gemini-api-key
gemini.api.url=https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent

# Judge0 Configuration
judge0.api.url=https://judge0-ce.p.rapidapi.com
judge0.api.key=your-judge0-api-key
judge0.api.host=judge0-ce.p.rapidapi.com

# JWT Configuration
jwt.secret=your-jwt-secret
jwt.expiration=86400000
```

## Database Schema

### Users Table
- `id`: Primary key
- `phone_number`: Unique phone number for authentication
- `full_name`: User's full name
- `profession`: User's profession/role
- `years_of_experience`: Years of professional experience
- `resume_text`: Resume content in text format
- `role`: User role (USER/ADMIN)

### Interviews Table
- `id`: Primary key
- `user_id`: Foreign key to users table
- `role`: Role being interviewed for
- `interview_duration_minutes`: Duration in minutes
- `interviewer_persona`: Interviewer persona type
- `company`: Company name (optional)
- `status`: Interview status (IN_PROGRESS/COMPLETED/CANCELLED)
- `scheduled_end_at`: Scheduled end time

### Interview Focus Areas Table
- `id`: Primary key
- `interview_id`: Foreign key to interviews table
- `area_name`: Focus area name
- `weight_percentage`: Weight percentage (0-100)

### Chat Messages Table
- `id`: Primary key
- `interview_id`: Foreign key to interviews table
- `sender_type`: USER or AI
- `message_text`: Message content
- `turn_number`: Turn number in conversation
- `is_coding_challenge`: Boolean flag for coding challenges
- `coding_problem_data`: JSON data for coding challenges

### Coding Submissions Table
- `id`: UUID primary key
- `question_id`: Foreign key to chat_messages table
- `user_code`: Submitted code
- `language`: Programming language
- `judge0_results`: JSON results from Judge0
- `status`: Submission status

### Performance Reports Table
- `id`: UUID primary key
- `interview_id`: Foreign key to interviews table
- `report_data`: JSON structured report data
- `generated_at`: Report generation timestamp

## Features

### Core Features
- ✅ Phone number-based OTP authentication
- ✅ JWT token-based session management
- ✅ Multiple interviewer personas (Friendly, Strict, Technical, Behavioral)
- ✅ Dynamic system prompts based on configuration
- ✅ Non-repetition logic for questions
- ✅ Company-specific interview tracks
- ✅ Focus areas with configurable weights
- ✅ Real-time coding challenges with Judge0 integration
- ✅ Asynchronous performance report generation
- ✅ Comprehensive error handling
- ✅ Caching for system configuration
- ✅ Admin dashboard with statistics

### Technical Features
- ✅ Layered architecture (Controller → Service → Repository)
- ✅ Strategy pattern for interviewer personas
- ✅ Factory pattern for interview creation
- ✅ DTO pattern for data transfer
- ✅ Observer pattern for interview completion events
- ✅ Asynchronous processing for long-running tasks
- ✅ Comprehensive validation and error handling
- ✅ Database migrations with Flyway
- ✅ RESTful API design
- ✅ JWT-based authentication
- ✅ PostgreSQL database with proper indexing

## Getting Started

1. **Prerequisites**
   - Java 17+
   - PostgreSQL 12+
   - Google Gemini API key
   - Judge0 API key (optional)

2. **Setup Database**
   ```sql
   CREATE DATABASE hirehacks;
   ```

3. **Configure Application**
   - Update `application.properties` with your API keys
   - Configure database connection

4. **Run Application**
   ```bash
   ./gradlew bootRun
   ```

5. **Test API**
   - Use the provided endpoints to test the functionality
   - Start with authentication endpoints
   - Create a user profile
   - Start an interview

## Support

For issues or questions, please refer to the error responses and logs. The system provides comprehensive error handling with detailed messages to help with debugging.



