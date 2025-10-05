package com.hirehack.hirehack.controller;

import com.hirehack.hirehack.dto.*;
import com.hirehack.hirehack.entity.User;
import com.hirehack.hirehack.service.interfaces.AuthServiceInterface;
import com.hirehack.hirehack.service.interfaces.OtpServiceInterface;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST controller for authentication operations.
 * Handles user registration, login, OTP verification, and token refresh.
 * Uses dependency injection with interfaces for better testability and maintainability.
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Authentication", description = "Authentication and user management endpoints")
public class AuthController {

    private final AuthServiceInterface authService;
    private final OtpServiceInterface otpService;

    @Operation(summary = "Send OTP", description = "Send a one-time password to the specified phone number for authentication")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "OTP sent successfully",
                    content = @Content(mediaType = "application/json",
                            examples = @ExampleObject(value = "{\"message\": \"OTP sent successfully\"}"))),
            @ApiResponse(responseCode = "400", description = "Invalid phone number format"),
            @ApiResponse(responseCode = "500", description = "Failed to send OTP")
    })
    @PostMapping("/send-otp")
    public ResponseEntity<Map<String, String>> sendOtp(
            @Parameter(description = "Phone number to send OTP to", required = true)
            @Valid @RequestBody SendOtpRequestDto sendOtpRequest) {
        log.info("Sending OTP to phone number: {}", sendOtpRequest.getPhoneNumber());
        otpService.generateAndSendOtp(sendOtpRequest.getPhoneNumber());
        return ResponseEntity.ok(Map.of("message", "OTP sent successfully"));
    }

    @Operation(summary = "Verify OTP", description = "Verify the OTP code and authenticate user if exists, or return registration required")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "OTP verified successfully",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = OtpResponseDto.class))),
            @ApiResponse(responseCode = "400", description = "Invalid or expired OTP")
    })
    @PostMapping("/verify-otp")
    public ResponseEntity<OtpResponseDto> verifyOtp(
            @Parameter(description = "OTP verification request", required = true)
            @Valid @RequestBody VerifyOtpRequestDto verifyOtpRequest) {
        log.info("Verifying OTP for phone number: {}", verifyOtpRequest.getPhoneNumber());
        
        boolean isValidOtp = otpService.verifyOtp(verifyOtpRequest.getPhoneNumber(), verifyOtpRequest.getOtp());
        
        if (!isValidOtp) {
            return ResponseEntity.badRequest()
                    .body(new OtpResponseDto("Invalid or expired OTP", null, false, null, null, null, null, null, null));
        }
        
        boolean userExists = otpService.userExists(verifyOtpRequest.getPhoneNumber());
        
        if (userExists) {
            // User exists - automatically sign them in and return authentication details
            User user = otpService.getUserByPhoneNumber(verifyOtpRequest.getPhoneNumber());
            UserDto userDto = UserDto.builder()
                    .phoneNumber(user.getPhoneNumber())
                    .fullName(user.getFullName())
                    .profession(user.getProfession())
                    .yearsOfExperience(user.getYearsOfExperience())
                    .build();
            
            // Create login request and authenticate user
            LoginRequestDto loginRequest = LoginRequestDto.builder()
                    .phoneNumber(verifyOtpRequest.getPhoneNumber())
                    .build();
            
            AuthResponseDto authResponse = authService.login(loginRequest);
            
            // Clean up verified OTP after successful login
            otpService.cleanupVerifiedOtps(verifyOtpRequest.getPhoneNumber());
            
            return ResponseEntity.ok(new OtpResponseDto(
                    "OTP verified successfully. User signed in.",
                    "otp_verified",
                    true,
                    userDto,
                    authResponse.getToken(),
                    authResponse.getRefreshToken(),
                    authResponse.getType(),
                    authResponse.getUserId(),
                    authResponse.getRole()
            ));
        } else {
            // User doesn't exist - return registration required
            return ResponseEntity.ok(new OtpResponseDto(
                    "OTP verified successfully. Registration required.",
                    "otp_verified",
                    false,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null
            ));
        }
    }

    @Operation(summary = "Register User", description = "Register a new user after OTP verification")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "User registered successfully",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = AuthResponseDto.class))),
            @ApiResponse(responseCode = "400", description = "OTP not verified or invalid request")
    })
    @PostMapping("/register")
    public ResponseEntity<AuthResponseDto> register(
            @Parameter(description = "User registration details", required = true)
            @Valid @RequestBody RegisterRequestDto registerRequest) {
        log.info("Registering new user with phone number: {}", registerRequest.getPhoneNumber());
        
        // Verify OTP before allowing registration
        if (!otpService.isOtpVerified(registerRequest.getPhoneNumber())) {
            return ResponseEntity.badRequest()
                    .body(null); // Return error response
        }
        
        AuthResponseDto response = authService.register(registerRequest);
        
        // Clean up verified OTP after successful registration
        otpService.cleanupVerifiedOtps(registerRequest.getPhoneNumber());
        
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Refresh Token", description = "Refresh the JWT token using a valid refresh token")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Token refreshed successfully",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = AuthResponseDto.class))),
            @ApiResponse(responseCode = "400", description = "Invalid refresh token")
    })
    @PostMapping("/refresh")
    public ResponseEntity<AuthResponseDto> refreshToken(
            @Parameter(description = "Refresh token request", required = true)
            @RequestBody Map<String, String> request) {
        String refreshToken = request.get("refreshToken");
        if (refreshToken == null || refreshToken.trim().isEmpty()) {
            throw new IllegalArgumentException("Refresh token is required");
        }
        
        log.info("Refreshing token");
        AuthResponseDto response = authService.refreshToken(refreshToken);
        return ResponseEntity.ok(response);
    }
}
