package com.dbu.opportunityseeker.integration.ai;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/**
 * Raw AI extraction contract (SRS 10.2). Every field may be null: a missing value stays unknown
 * and is never invented by the backend (FR-11).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ExtractedOpportunity(
        String title,
        String organizationName,
        String opportunityType,
        String description,
        List<String> requirements,
        List<String> mandatoryRequirements,
        List<String> skills,
        String educationLevel,
        String fieldOfStudy,
        Integer minYearsExperience,
        String experienceLevel,
        String location,
        String mode,
        String deadline,
        String applicationUrl,
        Integer weeklyHours,
        String eligibilitySummary) {
}
