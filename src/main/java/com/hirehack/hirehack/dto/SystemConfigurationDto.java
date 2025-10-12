package com.hirehack.hirehack.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Data Transfer Object for combined system configuration response.
 * Contains focus areas, interviewer personas, and companies in a single response.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SystemConfigurationDto {
    private List<String> focusAreas;
    private List<String> personas;
    private List<String> companies;
}

