package com.dbu.opportunityseeker.web.dto;

import com.dbu.opportunityseeker.domain.enums.AccessStatus;
import com.dbu.opportunityseeker.domain.enums.DataOrigin;
import com.dbu.opportunityseeker.domain.enums.ExtractionStatus;
import com.dbu.opportunityseeker.domain.enums.OpportunityMode;
import com.dbu.opportunityseeker.domain.enums.OpportunityStatus;
import com.dbu.opportunityseeker.domain.enums.OpportunityType;
import com.dbu.opportunityseeker.domain.enums.RequirementType;
import com.dbu.opportunityseeker.domain.enums.SkillRequirementLevel;
import com.dbu.opportunityseeker.domain.enums.VerificationStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class OpportunityDtos {

    private OpportunityDtos() {
    }

    public record SourceView(
            String url,
            String sourceName,
            AccessStatus accessStatus,
            ExtractionStatus extractionStatus,
            String snippet,
            Instant retrievedAt,
            Instant lastCheckedAt) {
    }

    public record RequirementView(
            String text,
            RequirementType type,
            boolean mandatory,
            VerificationStatus verificationStatus) {
    }

    public record SkillView(String name, SkillRequirementLevel requirementLevel) {
    }

    public record OpportunitySummary(
            Long id,
            String title,
            String organizationName,
            OpportunityType opportunityType,
            String location,
            OpportunityMode mode,
            LocalDate deadline,
            OpportunityStatus status,
            String deadlineState,
            DataOrigin dataOrigin,
            String sourceUrl,
            String sourceHost,
            ExtractionStatus extractionStatus,
            Instant retrievedAt) {
    }

    public record OpportunityDetail(
            Long id,
            String title,
            String organizationName,
            OpportunityType opportunityType,
            String description,
            String location,
            OpportunityMode mode,
            LocalDate deadline,
            OpportunityStatus status,
            String deadlineState,
            String applicationUrl,
            String eligibilitySummary,
            String educationLevel,
            String fieldOfStudy,
            Integer minYearsExperience,
            String experienceLevel,
            Integer weeklyHours,
            DataOrigin dataOrigin,
            ExtractionStatus extractionStatus,
            Instant createdAt,
            Instant updatedAt,
            List<SkillView> skills,
            List<RequirementView> requirements,
            List<SourceView> sources,
            List<String> notices) {
    }
}
