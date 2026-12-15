package com.dbu.opportunityseeker.service.extraction;

import com.dbu.opportunityseeker.domain.enums.OpportunityMode;
import com.dbu.opportunityseeker.domain.enums.OpportunityType;
import com.dbu.opportunityseeker.domain.enums.RequirementType;
import com.dbu.opportunityseeker.domain.enums.SkillRequirementLevel;

import java.time.LocalDate;
import java.util.List;

/** Extraction output after backend validation (FR-09). Nullable means unknown, never invented. */
public record ValidatedExtraction(
        String title,
        String organizationName,
        OpportunityType opportunityType,
        String description,
        String eligibilitySummary,
        String educationLevel,
        String fieldOfStudy,
        Integer minYearsExperience,
        String experienceLevel,
        String location,
        OpportunityMode mode,
        LocalDate deadline,
        String applicationUrl,
        Integer weeklyHours,
        List<SkillSpec> skills,
        List<RequirementSpec> requirements,
        List<String> notes) {

    public record SkillSpec(String name, SkillRequirementLevel level) {
    }

    public record RequirementSpec(String text, RequirementType type, boolean mandatory) {
    }
}
