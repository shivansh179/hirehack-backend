# HireHack AI Interview Platform - Individual cURL Commands

This document contains individual cURL commands to test the complete flow from user registration/login to interview completion.

## Prerequisites
- Application running on `http://localhost:8080`
- Phone number: `+1234567890`
- OTP code: `123456` (in real scenario, this would be sent via SMS)

## 1. Send OTP

```bash
curl -X POST http://localhost:8080/api/auth/send-otp \
  -H "Content-Type: application/json" \
  -d '{"phoneNumber": "+1234567890"}'
```

**Expected Response:**
```json
{"message": "OTP sent successfully"}
```

## 2. Verify OTP

```bash
curl -X POST http://localhost:8080/api/auth/verify-otp \
  -H "Content-Type: application/json" \
  -d '{"phoneNumber": "+1234567890", "otp": "123456"}'
```

**Expected Response (if user exists):**
```json
{
  "message": "OTP verified successfully. User signed in.",
  "status": "otp_verified",
  "userExists": true,
  "user": {
    "phoneNumber": "+1234567890",
    "fullName": "John Doe",
    "profession": "Software Engineer",
    "yearsOfExperience": 3
  },
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "type": "Bearer",
  "userId": 1,
  "role": "USER"
}
```

**Expected Response (if user doesn't exist):**
```json
{
  "message": "OTP verified successfully. Registration required.",
  "status": "otp_verified",
  "userExists": false,
  "user": null,
  "token": null,
  "refreshToken": null,
  "type": null,
  "userId": null,
  "role": null
}
```

## 3. Register New User (if user doesn't exist)

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{
    "phoneNumber": "+1234567890",
    "fullName": "Test User",
    "profession": "Software Engineer",
    "yearsOfExperience": 3
  }'
```

**Expected Response:**
```json
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "type": "Bearer",
  "userId": 1,
  "role": "USER"
}
```

## 4. Get System Configuration Data

### Get Available Roles
```bash
curl -X GET http://localhost:8080/api/v1/system/roles
```

### Get Available Focus Areas
```bash
curl -X GET http://localhost:8080/api/v1/system/focus-areas
```

### Get Available Interviewer Personas
```bash
curl -X GET http://localhost:8080/api/v1/system/interviewer-personas
```

### Get Available Companies
```bash
curl -X GET http://localhost:8080/api/v1/system/companies
```

## 5. Start Enhanced Interview

```bash
curl -X POST http://localhost:8080/api/interviews/start-enhanced \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_JWT_TOKEN" \
  -d '{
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
    "durationMinutes": 30,
    "interviewerPersona": "FRIENDLY",
    "company": "Google"
  }'
```

**Expected Response:**
```json
{
  "interviewId": 1,
  "message": "Interview started successfully",
  "firstQuestion": "Hello! I'm excited to interview you for the Software Engineer position at Google. Let's start with a brief introduction. Can you tell me about your background and experience in software development?",
  "status": "IN_PROGRESS"
}
```

## 6. Submit Answer

```bash
curl -X POST http://localhost:8080/api/interviews/1/answer \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_JWT_TOKEN" \
  -d '{"answer": "I have 3 years of experience in software development, primarily working with Java and Spring Boot. I have experience with microservices architecture and have worked on several projects involving data structures and algorithms."}'
```

**Expected Response:**
```json
{
  "reply": "Great! I can see you have solid experience with Java and Spring Boot. Now, let's dive into some technical questions. Can you explain the difference between a HashMap and a TreeMap in Java, and when would you use each one?"
}
```

## 7. Submit Code Solution (if coding challenge is presented)

```bash
curl -X POST http://localhost:8080/api/interviews/1/submit-code \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_JWT_TOKEN" \
  -d '{
    "questionId": 1,
    "code": "def two_sum(nums, target):\n    hash_map = {}\n    for i, num in enumerate(nums):\n        complement = target - num\n        if complement in hash_map:\n            return [hash_map[complement], i]\n        hash_map[num] = i\n    return []",
    "language": "python"
  }'
```

**Expected Response:**
```json
{
  "message": "Code submitted for evaluation"
}
```

## 8. Get Interview Details

```bash
curl -X GET http://localhost:8080/api/interviews/1 \
  -H "Authorization: Bearer YOUR_JWT_TOKEN"
```

**Expected Response:**
```json
{
  "id": 1,
  "user": {
    "id": 1,
    "phoneNumber": "+1234567890",
    "fullName": "Test User",
    "profession": "Software Engineer",
    "yearsOfExperience": 3
  },
  "interviewDurationMinutes": 30,
  "status": "IN_PROGRESS",
  "createdAt": "2025-01-03T10:30:00Z",
  "role": "Software Engineer",
  "skills": "Java, Spring Boot, Microservices",
  "interviewType": "TECHNICAL",
  "interviewerPersona": "FRIENDLY",
  "company": "Google"
}
```

## 9. End Interview

```bash
curl -X POST http://localhost:8080/api/interviews/1/end \
  -H "Authorization: Bearer YOUR_JWT_TOKEN"
```

**Expected Response:**
```json
{
  "message": "Interview ended successfully"
}
```

## 10. Get Performance Report

```bash
curl -X GET http://localhost:8080/api/interviews/1/report \
  -H "Authorization: Bearer YOUR_JWT_TOKEN"
```

**Expected Response:**
```json
{
  "id": "550e8400-e29b-41d4-a716-446655440000",
  "interviewId": 1,
  "reportData": {
    "overallScore": 8.5,
    "technicalSkills": 8.0,
    "communication": 9.0,
    "problemSolving": 8.5,
    "feedback": "Excellent performance with strong technical knowledge and clear communication.",
    "improvementAreas": ["System design depth", "Code optimization"],
    "recommendations": ["Practice more system design problems", "Focus on algorithm optimization"]
  },
  "generatedAt": "2025-01-03T11:00:00Z"
}
```

## 11. Get Interview History

```bash
curl -X GET http://localhost:8080/api/interviews/history \
  -H "Authorization: Bearer YOUR_JWT_TOKEN"
```

**Expected Response:**
```json
[
  {
    "id": 1,
    "status": "COMPLETED",
    "role": "Software Engineer",
    "company": "Google",
    "createdAt": "2025-01-03T10:30:00Z",
    "endedAt": "2025-01-03T11:00:00Z"
  }
]
```

## 12. Refresh Token

```bash
curl -X POST http://localhost:8080/api/auth/refresh \
  -H "Content-Type: application/json" \
  -d '{"refreshToken": "YOUR_REFRESH_TOKEN"}'
```

**Expected Response:**
```json
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "refreshToken": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "type": "Bearer",
  "userId": 1,
  "role": "USER"
}
```

## 13. Alternative: Start Basic Interview

```bash
curl -X POST http://localhost:8080/api/interviews/start \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_JWT_TOKEN" \
  -d '{
    "role": "Software Engineer",
    "skills": "Java, Spring Boot, Microservices",
    "interviewType": "TECHNICAL",
    "durationMinutes": 30
  }'
```

## 14. Submit Chat Message (Alternative to answer endpoint)

```bash
curl -X POST http://localhost:8080/api/interviews/1/chat \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer YOUR_JWT_TOKEN" \
  -d '{"message": "I would use a HashMap when I need O(1) average time complexity for get and put operations, and a TreeMap when I need the keys to be sorted."}'
```

## 15. Generate Feedback

```bash
curl -X POST http://localhost:8080/api/interviews/1/generate-feedback \
  -H "Authorization: Bearer YOUR_JWT_TOKEN"
```

**Expected Response:**
```json
{
  "feedback": "Overall, you demonstrated strong technical knowledge and clear communication. Your explanation of data structures was thorough and accurate. Areas for improvement include providing more specific examples and discussing edge cases."
}
```

## Notes

1. **Replace `YOUR_JWT_TOKEN`** with the actual JWT token received from authentication
2. **Replace `YOUR_REFRESH_TOKEN`** with the actual refresh token received from authentication
3. **Replace interview ID `1`** with the actual interview ID returned from starting an interview
4. **Phone number and OTP** are placeholders - in a real scenario, you would use actual values
5. **All protected endpoints** require the `Authorization: Bearer YOUR_JWT_TOKEN` header
6. **System endpoints** (`/api/v1/system/*`) don't require authentication
7. **Error responses** will include appropriate HTTP status codes and error messages

## Error Handling

If any request fails, check:
- JWT token is valid and not expired
- Interview ID exists and belongs to the authenticated user
- Required fields are provided in request body
- Content-Type header is set to `application/json` for POST requests
- Authorization header is properly formatted


