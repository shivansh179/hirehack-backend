package com.hirehack.hirehack.controller;

import com.hirehack.hirehack.dto.SystemConfigurationDto;
import com.hirehack.hirehack.service.CacheService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/system")
@RequiredArgsConstructor
@Tag(name = "System Configuration", description = "System configuration and cache management endpoints")
public class SystemController {

    private final CacheService cacheService;

    @Operation(summary = "Get Available Roles", description = "Get list of available job roles for interview configuration")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Roles retrieved successfully")
    })
    @GetMapping("/roles")
    public ResponseEntity<List<String>> getAvailableRoles() {
        return ResponseEntity.ok(cacheService.getAvailableRoles());
    }

    @Operation(summary = "Get Focus Areas", description = "Get list of available technical focus areas for interviews")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Focus areas retrieved successfully")
    })
    @GetMapping("/focus-areas")
    public ResponseEntity<List<String>> getAvailableFocusAreas() {
        return ResponseEntity.ok(cacheService.getAvailableFocusAreas());
    }

    @Operation(summary = "Get Interviewer Personas", description = "Get list of available interviewer personas")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Personas retrieved successfully")
    })
    @GetMapping("/interviewer-personas")
    public ResponseEntity<List<String>> getAvailableInterviewerPersonas() {
        return ResponseEntity.ok(cacheService.getAvailableInterviewerPersonas());
    }

    @Operation(summary = "Get Companies", description = "Get list of available companies for company-specific interview tracks")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Companies retrieved successfully")
    })
    @GetMapping("/companies")
    public ResponseEntity<List<String>> getAvailableCompanies() {
        return ResponseEntity.ok(cacheService.getAvailableCompanies());
    }

    @Operation(summary = "Get System Configuration", description = "Get combined system configuration including focus areas, interviewer personas, and companies")
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "System configuration retrieved successfully")
    })
    @GetMapping("/interview-configuration")
    public ResponseEntity<SystemConfigurationDto> getSystemConfiguration() {
        return ResponseEntity.ok(cacheService.getSystemConfiguration());
    }

    @PostMapping("/cache/evict")
    public ResponseEntity<String> evictAllCaches() {
        cacheService.evictAllSystemCaches();
        return ResponseEntity.ok("All caches evicted successfully");
    }
}



